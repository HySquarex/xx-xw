import request from './request'

/** 内容敏感词检测（含是否包含、匹配列表、过滤后文本） */
export function checkContent(text) {
  return request.post('/sensitive-word/content-check', null, { params: { text } })
}

/** 获取敏感词统计信息 */
export function getStatistics() {
  return request.get('/sensitive-word/statistics')
}

/** 分页查询敏感词列表 */
export function getSensitiveWordList(params = {}) {
  const { keyword, type, status, page = 0, size = 10 } = params
  return request.get('/sensitive-word/list', {
    params: { keyword, type, status, page, size },
  })
}

/** 获取敏感词详情 */
export function getSensitiveWordDetail(id) {
  return request.get(`/sensitive-word/detail/${id}`)
}

/** 添加敏感词 */
export function addSensitiveWord(sensitiveWord) {
  return request.post('/sensitive-word/add', sensitiveWord)
}

/** 更新敏感词 */
export function updateSensitiveWord(sensitiveWord) {
  return request.put('/sensitive-word/update', sensitiveWord)
}

/** 删除敏感词 */
export function deleteSensitiveWord(id) {
  return request.delete(`/sensitive-word/delete/${id}`)
}

/** 批量导入敏感词 */
export function batchImportSensitiveWords(words) {
  return request.post('/sensitive-word/batch-import', words)
}

/** 重新加载敏感词缓存 */
export function reloadCache() {
  return request.post('/sensitive-word/reload-cache')
}
