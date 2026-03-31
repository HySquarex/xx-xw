import microRequest from './micro-request'

/**
 * 创建订单（微服务）
 * @param {Object} data 订单信息
 * @returns {Promise}
 */
export function createOrder(data) {
  return microRequest({
    url: '/order/create',
    method: 'post',
    data
  })
}

/**
 * 根据 ID 查询订单（微服务）
 * @param {number} id 订单 ID
 * @returns {Promise}
 */
export function getOrderById(id) {
  return microRequest({
    url: `/order/${id}`,
    method: 'get'
  })
}

/**
 * 健康检查（微服务）
 * @returns {Promise}
 */
export function orderHealth() {
  return microRequest({
    url: '/order/health',
    method: 'get'
  })
}

/**
 * TCC 模式购买商品（微服务）
 * @param {Object} data 购买信息
 * @returns {Promise}
 */
export function tccPurchase(data) {
  return microRequest({
    url: '/order/purchase',
    method: 'post',
    data
  })
}
