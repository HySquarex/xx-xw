import request from './request'
import { normalizeId } from '@/utils/idHelper'

/** 发表文章 */
export function publishArticle(article) {
  return request.post('/article/publish', article)
}

/** 编辑文章 */
export function editArticle(article) {
  return request.put('/article/edit', article)
}

/** 删除文章 */
export function deleteArticle(id) {
  const normalizedId = normalizeId(id)
  return request.delete(`/article/${normalizedId}`)
}

/** 获取文章详情 */
export function getArticleById(id) {
  const normalizedId = normalizeId(id)
  return request.get(`/article/${normalizedId}`)
}

/** 搜索文章 */
export function searchArticles(keyword, page = 0, size = 10) {
  return request.get('/article/search', { params: { keyword, page, size } })
}

/** 按标签搜索文章 */
export function searchByTag(tag, page = 0, size = 10) {
  return request.get('/article/search/tag', { params: { tag, page, size } })
}

/** 点赞文章 */
export function likeArticle(id) {
  const normalizedId = normalizeId(id)
  return request.post(`/article/${normalizedId}/like`)
}

/** 取消点赞 */
export function unlikeArticle(id) {
  const normalizedId = normalizeId(id)
  return request.delete(`/article/${normalizedId}/like`)
}

/** 收藏文章 */
export function collectArticle(id) {
  const normalizedId = normalizeId(id)
  return request.post(`/article/${normalizedId}/collect`)
}
