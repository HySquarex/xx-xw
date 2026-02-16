import request from './request'
import { normalizeId } from '@/utils/idHelper'

/** 发表评论 */
export function postComment(comment) {
  return request.post('/comment/post', comment)
}

/** 删除评论 */
export function deleteComment(id) {
  const normalizedId = normalizeId(id)
  return request.delete(`/comment/${normalizedId}`)
}

/** 获取文章评论列表 */
export function getCommentsByArticleId(articleId, page = 0, size = 10) {
  return request.get(`/comment/article/${articleId}`, { params: { page, size } })
}

/** 获取顶级评论（带子评论） */
export function getTopLevelComments(articleId, page = 0, size = 10) {
  return request.get(`/comment/article/${articleId}/top`, { params: { page, size } })
}

/** 点赞评论 */
export function likeComment(id) {
  const normalizedId = normalizeId(id)
  return request.post(`/comment/${normalizedId}/like`)
}

/** 取消点赞评论 */
export function unlikeComment(id) {
  const normalizedId = normalizeId(id)
  return request.delete(`/comment/${normalizedId}/like`)
}
