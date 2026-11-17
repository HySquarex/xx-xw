package com.study.esnotes.note;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.common.PageResult;
import com.study.esnotes.mapper.NoteMapper;
import com.study.esnotes.pojo.entity.NoteEntity;
import com.study.esnotes.service.SyncTaskService;
import com.study.esnotes.sensitive.SensitiveService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {
    private static final Logger log = LoggerFactory.getLogger(NoteService.class);
    private final NoteMapper mapper;
    private final SensitiveService sensitive;
    private final SyncTaskService tasks;

    /**
     * 创建笔记服务。
     *
     * @param mapper 笔记数据访问
     * @param sensitive 敏感词检查
     * @param tasks 同步任务服务
     */
    public NoteService(NoteMapper mapper, SensitiveService sensitive, SyncTaskService tasks) {
        this.mapper = mapper;
        this.sensitive = sensitive;
        this.tasks = tasks;
    }

    /**
     * 保存只对作者可见的草稿。
     *
     * @param actor 当前作者
     * @param input 笔记内容
     * @return 保存的草稿
     */
    @Transactional
    public Note create(CurrentUser actor, NoteInput input) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        NoteEntity entity = new NoteEntity();
        entity.setAuthorId(actor.id());
        entity.setTitle(input.title());
        entity.setContent(input.content());
        entity.setCategory(input.category());
        entity.setTags(input.tags());
        entity.setCoverUrl(input.coverUrl());
        entity.setStatus("DRAFT");
        entity.setCommentCount(0);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        mapper.insert(entity);
        long id = entity.getId();
        log.info("草稿已保存 noteId={} authorId={}", id, actor.id());
        return find(id, false);
    }

    /**
     * 更新自己的笔记，已发布内容通过检测后才覆盖。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     * @param input 新内容
     * @return 更新后的笔记
     */
    @Transactional
    public Note update(long id, CurrentUser actor, NoteInput input) {
        Note existing = owned(id, actor);
        if (existing.status().equals("PUBLISHED")) {
            requirePublishable(input.title(), input.content(), input.category(), input.tags());
        }
        NoteEntity entity = new NoteEntity();
        entity.setId(id);
        entity.setTitle(input.title());
        entity.setContent(input.content());
        entity.setCategory(input.category());
        entity.setTags(input.tags());
        entity.setCoverUrl(input.coverUrl());
        entity.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        mapper.updateById(entity);
        if (existing.status().equals("PUBLISHED")) {
            tasks.enqueue(id);
        }
        log.info("笔记已更新 noteId={} status={}", id, existing.status());
        return find(id, false);
    }

    /**
     * 检测并发布草稿，已发布笔记不重复产生发布任务。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     * @return 已发布笔记
     */
    @Transactional
    public Note publish(long id, CurrentUser actor) {
        Note note = owned(id, actor);
        if (note.status().equals("PUBLISHED")) {
            return note;
        }
        requirePublishable(note.title(), note.content(), note.category(), note.tags());
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        mapper.update(Wrappers.<NoteEntity>lambdaUpdate().eq(NoteEntity::getId, id)
                .set(NoteEntity::getStatus, "PUBLISHED").set(NoteEntity::getPublishedAt, now)
                .set(NoteEntity::getUpdatedAt, now));
        tasks.enqueue(id);
        log.info("笔记已发布并记录待同步任务 noteId={}", id);
        return find(id, false);
    }

    /**
     * 逻辑删除自己的笔记并记录索引清理任务。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     */
    @Transactional
    public void delete(long id, CurrentUser actor) {
        owned(id, actor);
        mapper.update(Wrappers.<NoteEntity>lambdaUpdate().eq(NoteEntity::getId, id)
                .set(NoteEntity::getStatus, "DELETED")
                .set(NoteEntity::getUpdatedAt, LocalDateTime.now(ZoneOffset.UTC)));
        tasks.enqueue(id);
        log.info("笔记已删除 noteId={}", id);
    }

    /**
     * 查询公开笔记或当前作者自己的草稿。
     *
     * @param id 笔记 ID
     * @param actor 当前用户，访客为空
     * @return 可见笔记
     */
    public Note visible(long id, CurrentUser actor) {
        Note note = find(id, false);
        if (!note.status().equals("PUBLISHED") && (actor == null || actor.id() != note.authorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null);
        }
        return note;
    }

    /**
     * 分页查询最新笔记或自己的笔记。
     *
     * @param authorId 作者 ID，公开列表为空
     * @param page 从一开始的页码
     * @param size 每页数量
     * @return 分页结果；此入口是数据库列表，不提供全文搜索
     */
    public PageResult<Note> list(Long authorId, int page, int size) {
        Page<NoteEntity> result = mapper.selectVisiblePage(new Page<>(page, size), authorId);
        return new PageResult<>(result.getRecords().stream().map(this::map).toList(), result.getTotal(), page, size);
    }

    /**
     * 为同步任务分页读取更新过的笔记，包含全部状态。
     *
     * @param updatedAt 更新时间下界
     * @param page 从一开始的页码
     * @param size 每页数量
     * @return 按更新时间和 ID 排序的笔记
     */
    public List<Note> updatedSince(LocalDateTime updatedAt, int page, int size) {
        log.info("查询同步笔记 updatedAt={} page={} size={}", updatedAt, page, size);
        Page<NoteEntity> result = mapper.selectUpdatedPage(new Page<>(page, size, false), updatedAt);
        List<Note> records = result.getRecords().stream().map(this::map).toList();
        log.info("同步笔记查询完成 count={}", records.size());
        return records;
    }

    /**
     * 为评论事务锁定并确认已发布笔记。
     *
     * @param id 笔记 ID
     * @return 已发布的笔记
     */
    public Note requirePublishedForUpdate(long id) {
        Note note = find(id, true);
        if (!note.status().equals("PUBLISHED")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null);
        }
        return note;
    }

    /**
     * 在持有笔记锁的事务中更新评论计数及索引任务。
     *
     * @param id 笔记 ID
     * @param delta 评论数量变化
     */
    public void changeCommentCount(long id, int delta) {
        mapper.update(Wrappers.<NoteEntity>lambdaUpdate().eq(NoteEntity::getId, id)
                .setSql("comment_count = comment_count + {0}", delta)
                .set(NoteEntity::getUpdatedAt, LocalDateTime.now(ZoneOffset.UTC)));
        tasks.enqueue(id);
    }

    /**
     * 锁定并检查笔记归属。
     *
     * @param id 笔记 ID
     * @param actor 当前用户
     * @return 归属于用户的笔记
     */
    private Note owned(long id, CurrentUser actor) {
        Note note = find(id, true);
        if (note.authorId() != actor.id()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只能操作自己的笔记", null);
        }
        return note;
    }

    /**
     * 从主数据库读取有效笔记。
     *
     * @param id 笔记 ID
     * @param lock 是否持有行锁
     * @return 笔记数据
     */
    private Note find(long id, boolean lock) {
        NoteEntity entity = mapper.selectDetail(id, lock);
        if (entity == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null);
        }
        return map(entity);
    }

    /**
     * 将持久化实体转换为接口笔记对象。
     *
     * @param entity 笔记实体，包含作者昵称和已解析标签
     * @return 笔记对象
     */
    private Note map(NoteEntity entity) {
        return new Note(entity.getId(), entity.getAuthorId(), entity.getAuthorName(), entity.getTitle(),
                entity.getContent(), entity.getCategory(), entity.getTags(), entity.getCoverUrl(), entity.getStatus(),
                entity.getCommentCount(), entity.getPublishedAt(), entity.getCreatedAt(), entity.getUpdatedAt());
    }

    /**
     * 检查发布后可见的文字字段。
     *
     * @param title 标题
     * @param content 正文
     * @param category 分类
     * @param tags 标签
     */
    private void requirePublishable(String title, String content, String category, List<String> tags) {
        sensitive.requireClean("title", title);
        sensitive.requireClean("content", content);
        sensitive.requireClean("category", category);
        for (String tag : tags) {
            sensitive.requireClean("tags", tag);
        }
    }
}
