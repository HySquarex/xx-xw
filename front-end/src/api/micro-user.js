import microRequest from './micro-request'

/**
 * 用户注册（微服务）
 * @param {Object} data 注册信息
 * @returns {Promise}
 */
export function userRegister(data) {
  return microRequest({
    url: '/user/register',
    method: 'post',
    data
  })
}

/**
 * 根据 ID 查询用户（微服务）
 * @param {number} id 用户 ID
 * @returns {Promise}
 */
export function getUserById(id) {
  return microRequest({
    url: `/user/${id}`,
    method: 'get'
  })
}

/**
 * 健康检查（微服务）
 * @returns {Promise}
 */
export function userHealth() {
  return microRequest({
    url: '/user/health',
    method: 'get'
  })
}
