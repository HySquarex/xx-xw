/**
 * 查找页面元素。
 * @param {string} selector CSS 选择器
 * @returns {Element|null} 页面元素
 */
const $ = (selector) => document.querySelector(selector);
const state = { user: null, csrf: null, view: 'discover', page: 1, size: 12, search: false,
  editingId: null, editingStatus: 'DRAFT', note: null, replyTo: null, commentPage: 1, words: [] };

/**
 * 转义文本，避免把用户输入解释为 HTML。
 * @param {unknown} value 待展示内容
 * @returns {string} 安全文本
 */
function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char]));
}

/**
 * 仅允许不带属性的高亮标记，其余内容保持转义。
 * @param {string} text 带 mark 标记的片段
 * @returns {string} 安全高亮 HTML
 */
function highlight(text) {
  return escapeHtml(text).replaceAll('&lt;mark&gt;', '<mark>').replaceAll('&lt;/mark&gt;', '</mark>');
}

/**
 * 显示操作反馈。
 * @param {string} message 提示
 * @param {boolean} error 是否为错误
 */
function notice(message, error = false) {
  $('#notice').hidden = false;
  $('#notice').textContent = message;
  $('#notice').classList.toggle('error', error);
}

/**
 * 刷新会话防伪令牌，登录和退出后必须重新获取。
 * @returns {Promise<void>} 加载结果
 */
async function refreshCsrf() {
  const response = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  const result = await response.json();
  if (!response.ok) {
    throw new Error(result.message || '无法获取请求令牌');
  }
  state.csrf = result.data;
}

/**
 * 调用同源业务接口。
 * @param {string} path 接口路径
 * @param {object} options 请求参数
 * @returns {Promise<any>} 响应数据
 */
async function api(path, { method = 'GET', body, form = false } = {}) {
  const headers = {};
  if (method !== 'GET') {
    headers[state.csrf.headerName] = state.csrf.token;
  }
  if (body !== undefined) {
    headers['Content-Type'] = form ? 'application/x-www-form-urlencoded' : 'application/json';
  }
  const response = await fetch(path, { method, credentials: 'same-origin', headers,
    body: body === undefined ? undefined : (form ? new URLSearchParams(body).toString() : JSON.stringify(body)) });
  const result = await response.json();
  if (!response.ok) {
    const error = new Error(result.message);
    error.status = response.status;
    error.details = result.data;
    throw error;
  }
  return result.data;
}

/**
 * 为页面操作统一显示错误，并保留编辑内容。
 * @param {Function} action 异步操作
 * @returns {Promise<void>} 操作结果
 */
async function perform(action) {
  try {
    await action();
  } catch (error) {
    let message = error.message;
    if (Array.isArray(error.details)) {
      message += '\n' + error.details.map((hit) => typeof hit === 'string' ? hit : `${hit.field}：${hit.original}（位置 ${hit.start}–${hit.end}）`).join('\n');
      const hit = error.details.find((item) => item.field === 'title' || item.field === 'content');
      if (hit && state.view === 'editor') {
        const input = $(`#note-${hit.field}`);
        input.focus();
        input.setSelectionRange(hit.start, hit.end);
      }
    }
    if ($('#login-dialog').open) {
      $('#login-error').textContent = message;
    }
    if ($('#detail-dialog').open) {
      $('#reply-hint').textContent = message;
    }
    notice(message, true);
  }
}

/**
 * 更新当前登录资料及角色入口。
 * @returns {Promise<void>} 更新结果
 */
async function refreshUser() {
  try {
    state.user = await api('/api/auth/me');
  } catch (error) {
    if (error.status !== 401) {
      throw error;
    }
    state.user = null;
  }
  $('#account').textContent = state.user ? `${state.user.nickname} · 退出 ↗` : '登录，开始记录 ↗';
  document.querySelectorAll('.admin-only').forEach((item) => { item.hidden = state.user?.role !== 'ADMIN'; });
}

/**
 * 打开需要登录后的页面。
 * @param {string} view 页面名称
 * @returns {Promise<void>} 页面结果
 */
async function navigate(view) {
  if (view !== 'discover' && !state.user) {
    $('#login-dialog').showModal();
    return;
  }
  showView(view);
  if (view === 'admin') {
    await loadWords();
  } else if (view === 'editor') {
    resetEditor();
  } else {
    await loadFeed();
  }
}

/**
 * 切换页面可见区域。
 * @param {string} view 页面名称
 */
function showView(view) {
  state.view = view;
  state.page = 1;
  state.search = false;
  $('#notice').hidden = true;
  $('#feed-view').hidden = !['discover', 'mine'].includes(view);
  $('#editor-view').hidden = view !== 'editor';
  $('#admin-view').hidden = view !== 'admin';
  document.querySelectorAll('[data-view]').forEach((item) => { item.classList.toggle('active', item.dataset.view === view); });
}

/**
 * 读取最新列表、我的笔记或真正的 ES 搜索结果。
 * @returns {Promise<void>} 列表加载结果
 */
async function loadFeed() {
  let page;
  if (state.search) {
    page = await api('/api/search/notes', { method: 'POST', body: { keyword: $('#keyword').value, page: state.page, size: state.size } });
  } else {
    const path = state.view === 'mine' ? '/api/me/notes' : '/api/notes';
    page = await api(`${path}?page=${state.page}&size=${state.size}`);
  }
  renderFeed(page);
}

/**
 * 渲染分页结果。
 * @param {object} page 接口分页数据
 */
function renderFeed(page) {
  $('#feed-title').textContent = state.search ? '搜索结果' : (state.view === 'mine' ? '我的笔记' : '最新笔记');
  $('#feed-count').textContent = `${page.totalRelation === 'gte' ? '至少 ' : ''}${page.total} 篇记录`;
  $('#note-grid').innerHTML = page.items.map((note, index) => {
    const id = note.id ?? note.noteId;
    const title = note.titleHighlights?.[0] ? highlight(note.titleHighlights[0]) : escapeHtml(note.title);
    const summary = note.contentHighlights?.[0] ? highlight(note.contentHighlights[0]) : escapeHtml(note.summary ?? note.content);
    const cover = note.coverUrl ? `<img src="${escapeHtml(note.coverUrl)}" alt="" loading="lazy" referrerpolicy="no-referrer">` : escapeHtml(note.category ?? '日常');
    return `<button class="note-card" data-note="${escapeHtml(id)}"><div class="cover variant-${index % 3}">${cover}</div><div class="card-body"><h3>${title}</h3><div class="card-summary">${summary}</div><div class="tags">${note.tags.map((tag) => `<span class="tag"># ${escapeHtml(tag)}</span>`).join('')}</div><div class="card-meta"><span>◉ ${escapeHtml(note.authorName)}</span><span>${note.status === 'DRAFT' ? '草稿' : '♡ ' + (note.commentCount ?? '')}</span></div></div></button>`;
  }).join('') || '<div class="empty">这里还没有笔记。写下你的第一篇吧。</div>';
  $('#previous').disabled = state.page === 1;
  $('#next').disabled = state.page * state.size >= Number(page.total);
  $('#page-info').textContent = `第 ${state.page} 页`;
}

/**
 * 重置笔记编辑器。
 */
function resetEditor() {
  state.editingId = null;
  state.editingStatus = 'DRAFT';
  $('#note-form').reset();
  $('#editor-state').textContent = '草稿仅自己可见，发布前会检查内容。';
  $('#note-form button[value="save"]').textContent = '保存草稿';
}

/**
 * 保存编辑内容，并按操作决定是否发布。
 * @param {string} action 保存或发布
 * @returns {Promise<void>} 保存结果
 */
async function saveNote(action) {
  const form = new FormData($('#note-form'));
  const input = { title: form.get('title'), content: form.get('content'), category: form.get('category'),
    tags: form.get('tags').split(/[,，]/).map((tag) => tag.trim()).filter(Boolean), coverUrl: form.get('coverUrl') };
  const buttons = [...$('#note-form').querySelectorAll('button')];
  buttons.forEach((button) => { button.disabled = true; });
  try {
    const path = state.editingId ? `/api/notes/${state.editingId}` : '/api/notes';
    let note = await api(path, { method: state.editingId ? 'PUT' : 'POST', body: input });
    state.editingId = note.id;
    state.editingStatus = note.status;
    if (action === 'publish') {
      note = await api(`/api/notes/${note.id}/publish`, { method: 'POST' });
      state.editingStatus = note.status;
    }
    $('#editor-state').textContent = `${note.status === 'PUBLISHED' ? '已发布' : '草稿已保存'} · 笔记 ${note.id}`;
    $('#note-form button[value="save"]').textContent = note.status === 'PUBLISHED' ? '保存修改' : '保存草稿';
    notice(note.status === 'PUBLISHED' ? '笔记已发布，可以在最新笔记中查看。' : '草稿已保存，仅自己可见。');
  } finally {
    buttons.forEach((button) => { button.disabled = false; });
  }
}

/**
 * 打开笔记详情和第一页评论。
 * @param {string} id 笔记 ID
 * @returns {Promise<void>} 加载结果
 */
async function openNote(id) {
  state.note = await api(`/api/notes/${id}`);
  state.replyTo = null;
  state.commentPage = 1;
  const note = state.note;
  $('#note-detail').innerHTML = `<span class="eyebrow">${escapeHtml(note.category)} / ${escapeHtml(note.status)}</span><h2 class="detail-title">${escapeHtml(note.title)}</h2><p class="muted">${escapeHtml(note.authorName)} · ${new Date(note.createdAt).toLocaleDateString()}</p>${note.coverUrl ? `<img class="detail-image" src="${escapeHtml(note.coverUrl)}" alt="笔记封面" referrerpolicy="no-referrer">` : ''}<div class="tags">${note.tags.map((tag) => `<span class="tag"># ${escapeHtml(tag)}</span>`).join('')}</div><div class="detail-content">${escapeHtml(note.content)}</div>${state.user?.id === note.authorId ? '<div class="actions"><button class="secondary" id="edit-note">编辑笔记</button><button class="secondary danger" id="delete-note">删除笔记</button></div>' : ''}`;
  $('#comment-section').hidden = note.status !== 'PUBLISHED';
  $('#comment-form').reset();
  $('#reply-hint').textContent = state.user ? '' : '登录后即可发表评论。';
  if (note.status === 'PUBLISHED') {
    await loadComments();
  }
  $('#detail-dialog').showModal();
}

/**
 * 安全渲染评论与操作入口。
 * @param {object} comment 评论
 * @param {boolean} reply 是否为回复
 * @returns {string} 评论 HTML
 */
function commentHtml(comment, reply = false) {
  return `<div class="comment ${reply ? 'reply' : ''}"><strong>${escapeHtml(comment.authorName)}</strong> <small>${new Date(comment.createdAt).toLocaleString()}</small><p>${escapeHtml(comment.content)}</p>${comment.deleted ? '' : `<button data-reply="${escapeHtml(comment.id)}">回复</button>`}${!reply ? `<button data-replies="${escapeHtml(comment.id)}" data-page="1">查看回复</button>` : ''}${!comment.deleted && state.user?.id === comment.authorId ? `<button class="danger" data-delete-comment="${escapeHtml(comment.id)}">删除</button>` : ''}<div id="replies-${escapeHtml(comment.id)}"></div></div>`;
}

/**
 * 分页读取顶层评论。
 * @returns {Promise<void>} 读取结果
 */
async function loadComments() {
  const page = await api(`/api/notes/${state.note.id}/comments?page=${state.commentPage}&size=10`);
  if (state.commentPage === 1) {
    $('#comment-list').innerHTML = '';
  }
  $('#comment-list').insertAdjacentHTML('beforeend', page.items.map((comment) => commentHtml(comment)).join(''));
  $('#more-comments').hidden = state.commentPage * 10 >= page.total;
}

/**
 * 读取词库、内存加载状态和同步任务。
 * @returns {Promise<void>} 读取结果
 */
async function loadWords() {
  state.words = await api('/api/admin/sensitive-words');
  const runtime = await api('/api/admin/sensitive-words/runtime');
  $('#word-runtime').textContent = `已加载 ${runtime.count} 条启用规则 · 最近生效 ${new Date(runtime.loadedAt).toLocaleString()}`;
  renderWords();
  const tasks = await api('/api/admin/search-sync/tasks');
  $('#task-list').innerHTML = tasks.map((task) => `<tr><td>${escapeHtml(task.id)}</td><td>${escapeHtml(task.note_id)}</td><td>${escapeHtml(task.status)}</td><td>${escapeHtml(task.attempts)}</td></tr>`).join('') || '<tr><td colspan="4">暂无任务</td></tr>';
}

/**
 * 按管理筛选条件展示词库。
 */
function renderWords() {
  const filter = $('#word-filter').value.trim();
  $('#word-list').innerHTML = state.words.filter((word) => word.word.includes(filter) || word.category.includes(filter)).map((word) => `<tr><td>${escapeHtml(word.word)}</td><td>${word.kind === 'BLOCK' ? '阻断词' : '白名单'} / ${escapeHtml(word.category)}</td><td>${word.enabled ? '已启用' : '已停用'}</td><td><button data-edit-word="${word.id}">编辑</button><button data-toggle-word="${word.id}">${word.enabled ? '停用' : '启用'}</button><button class="danger" data-delete-word="${word.id}">删除</button></td></tr>`).join('');
}

document.querySelectorAll('[data-view]').forEach((button) => {
  button.addEventListener('click', () => perform(() => navigate(button.dataset.view)));
});
document.querySelectorAll('[data-close]').forEach((button) => {
  button.addEventListener('click', () => $(`#${button.dataset.close}`).close());
});
$('#account').addEventListener('click', () => perform(async () => {
  if (!state.user) {
    $('#login-error').textContent = '';
    $('#login-dialog').showModal();
    return;
  }
  await api('/api/auth/logout', { method: 'POST' });
  await refreshCsrf();
  await refreshUser();
  $('#detail-dialog').close();
  resetEditor();
  await navigate('discover');
}));
$('#login-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(async () => {
    await api('/api/auth/login', { method: 'POST', body: Object.fromEntries(new FormData(event.target)), form: true });
    $('#login-dialog').close();
    $('#login-form').reset();
    await refreshCsrf();
    await refreshUser();
    notice('登录成功，开始记录吧。');
  });
});
$('#search-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(async () => {
    const page = await api('/api/search/notes', { method: 'POST', body: { keyword: $('#keyword').value, page: 1, size: state.size } });
    showView('discover');
    state.search = true;
    const url = new URL(location.href);
    url.searchParams.set('keyword', $('#keyword').value);
    history.replaceState(null, '', url);
    renderFeed(page);
  });
});
$('#previous').addEventListener('click', () => perform(async () => { state.page -= 1; await loadFeed(); }));
$('#next').addEventListener('click', () => perform(async () => { state.page += 1; await loadFeed(); }));
$('#note-grid').addEventListener('click', (event) => {
  const card = event.target.closest('[data-note]');
  if (card) {
    perform(() => openNote(card.dataset.note));
  }
});
$('#new-draft').addEventListener('click', resetEditor);
$('#note-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(() => saveNote(event.submitter.value));
});
$('#note-detail').addEventListener('click', (event) => perform(async () => {
  if (event.target.id === 'edit-note') {
    const note = state.note;
    $('#detail-dialog').close();
    await navigate('editor');
    state.editingId = note.id;
    state.editingStatus = note.status;
    for (const field of ['title', 'content', 'category', 'coverUrl']) {
      $(`#note-${field === 'coverUrl' ? 'cover' : field}`).value = note[field] ?? '';
    }
    $('#note-tags').value = note.tags.join(', ');
    $('#editor-state').textContent = note.status === 'PUBLISHED' ? '编辑已发布笔记，保存时将重新检查内容。' : '正在编辑草稿。';
    $('#note-form button[value="save"]').textContent = note.status === 'PUBLISHED' ? '保存修改' : '保存草稿';
  } else if (event.target.id === 'delete-note' && confirm('确定删除这篇笔记吗？')) {
    await api(`/api/notes/${state.note.id}`, { method: 'DELETE' });
    $('#detail-dialog').close();
    await loadFeed();
    notice('笔记已删除。');
  }
}));
$('#cancel-reply').addEventListener('click', () => { state.replyTo = null; $('#reply-hint').textContent = ''; });
$('#comment-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(async () => {
    if (!state.user) {
      $('#login-dialog').showModal();
      return;
    }
    await api(`/api/notes/${state.note.id}/comments`, { method: 'POST', body: { content: $('#comment-text').value, replyToCommentId: state.replyTo } });
    const id = state.note.id;
    $('#detail-dialog').close();
    await openNote(id);
  });
});
$('#more-comments').addEventListener('click', () => perform(async () => { state.commentPage += 1; await loadComments(); }));
$('#comment-list').addEventListener('click', (event) => perform(async () => {
  const button = event.target.closest('button');
  if (!button) {
    return;
  }
  if (button.dataset.reply) {
    state.replyTo = button.dataset.reply;
    $('#reply-hint').textContent = `正在回复评论 ${state.replyTo}`;
    $('#comment-text').focus();
  } else if (button.dataset.replies) {
    const page = Number(button.dataset.page);
    const result = await api(`/api/comments/${button.dataset.replies}/replies?page=${page}&size=10`);
    const container = $(`#replies-${button.dataset.replies}`);
    if (page === 1) {
      container.innerHTML = '';
    }
    container.insertAdjacentHTML('beforeend', result.items.map((comment) => commentHtml(comment, true)).join(''));
    button.dataset.page = String(page + 1);
    button.textContent = page * 10 < result.total ? '加载更多回复' : '回复已全部加载';
    button.disabled = page * 10 >= result.total;
  } else if (button.dataset.deleteComment && confirm('确定删除这条评论吗？')) {
    await api(`/api/comments/${button.dataset.deleteComment}`, { method: 'DELETE' });
    state.commentPage = 1;
    await loadComments();
  }
}));
$('#word-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(async () => {
    const data = new FormData(event.target);
    const id = data.get('id');
    const body = { word: data.get('word'), kind: data.get('kind'), category: data.get('category'), enabled: data.has('enabled') };
    await api(`/api/admin/sensitive-words${id ? '/' + id : ''}`, { method: id ? 'PUT' : 'POST', body });
    resetWord();
    await loadWords();
    notice('词库已更新并生效。');
  });
});
/**
 * 清除编辑状态，重置隐藏 ID。
 */
function resetWord() {
  $('#word-form').reset();
  $('#word-form').elements.namedItem('id').value = '';
}
$('#reset-word').addEventListener('click', resetWord);
$('#reload-words').addEventListener('click', () => perform(async () => {
  await api('/api/admin/sensitive-words/reload', { method: 'POST' });
  await loadWords();
  notice('词库已重新加载。');
}));
$('#word-filter').addEventListener('input', renderWords);
$('#word-list').addEventListener('click', (event) => perform(async () => {
  const button = event.target.closest('button');
  if (!button) {
    return;
  }
  const id = button.dataset.editWord ?? button.dataset.toggleWord ?? button.dataset.deleteWord;
  const word = state.words.find((item) => item.id === id);
  if (button.dataset.editWord) {
    for (const field of ['id', 'word', 'kind', 'category']) {
      $('#word-form').elements.namedItem(field).value = word[field];
    }
    $('#word-form').elements.namedItem('enabled').checked = word.enabled;
    $('#word').focus();
  } else if (button.dataset.toggleWord) {
    const { id: ignored, ...body } = word;
    await api(`/api/admin/sensitive-words/${id}`, { method: 'PUT', body: { ...body, enabled: !word.enabled } });
    await loadWords();
  } else if (button.dataset.deleteWord && confirm('确定删除这条词库规则吗？')) {
    await api(`/api/admin/sensitive-words/${id}`, { method: 'DELETE' });
    await loadWords();
  }
}));
$('#check-form').addEventListener('submit', (event) => {
  event.preventDefault();
  perform(async () => {
    const hits = await api('/api/admin/sensitive-words/check', { method: 'POST', body: { text: $('#check-text').value } });
    $('#check-result').textContent = hits.length ? hits.map((hit) => `${hit.original} · 位置 ${hit.start}–${hit.end}`).join('；') : '未命中当前启用的阻断词。';
  });
});

await perform(async () => {
  await refreshCsrf();
  await refreshUser();
  $('#keyword').value = new URL(location.href).searchParams.get('keyword') ?? '';
  await loadFeed();
});
