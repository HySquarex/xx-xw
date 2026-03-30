import request from './request'

// 订单相关 API（使用统一的 `request` 实例，已在 `request.js` 中配置 baseURL 和响应处理）

/**
 * 分页查询订单列表
 * @param {Object} params 查询参数
 * @returns {Promise} 订单分页数据
 */
export function getOrderList(params) {
  return request({
    url: '/orders/list',
    method: 'get',
    params
  })
}

/**
 * 获取订单状态信息
 * @returns {Promise} 订单状态枚举数据
 */
export function getOrderStatusInfo() {
  return request({
    url: '/orders/status-info',
    method: 'get'
  })
}