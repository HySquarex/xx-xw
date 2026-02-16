/**
 * ID 处理工具函数
 * 解决 JavaScript Number 类型精度丢失问题
 */

/**
 * 将 ID 转换为字符串，确保大整数精度不丢失
 * 支持处理：普通数字、字符串、BigInt、BigNumber 对象
 * @param {*} id - 原始 ID（可能是数字、字符串、BigInt 或 null）
 * @returns {string|null} - 字符串形式的 ID 或 null
 */
export function normalizeId(id) {
  if (id == null) return null
  
  // 处理 BigInt 类型
  if (typeof id === 'bigint') {
    return id.toString()
  }
  
  // 处理普通对象（来自 json-bigint）
  if (typeof id === 'object' && id.toString) {
    return id.toString()
  }
  
  return String(id)
}

/**
 * 从路由参数中安全地获取 ID
 * @param {Object} route - Vue Router 的 route 对象
 * @returns {string|null} - 字符串形式的 ID 或 null
 */
export function getIdFromRoute(route) {
  const id = route.params?.id
  return normalizeId(id)
}

/**
 * 检查 ID 是否有效
 * @param {*} id - 要检查的 ID
 * @returns {boolean} - 是否为有效的 ID
 */
export function isValidId(id) {
  if (id == null) return false
  const strId = normalizeId(id)
  return strId && strId.length > 0 && strId !== 'null' && strId !== 'undefined' && strId !== '0'
}

/**
 * 在 URL 中安全地使用 ID
 * @param {*} id - 原始 ID
 * @returns {string} - 可用于 URL 的 ID 字符串
 */
export function safeUrlId(id) {
  const normalized = normalizeId(id)
  if (!normalized || !isValidId(normalized)) {
    throw new Error('Invalid ID for URL')
  }
  return normalized
}