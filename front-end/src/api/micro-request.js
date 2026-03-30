import axios from 'axios'
import JSONbig from 'json-bigint'

// 微服务专用的 request 实例（通过 Gateway 网关访问）
const microRequest = axios.create({
  baseURL: '/micro-api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
  // 使用 json-bigint 的 parse 方法来处理响应，保留大整数精度
  transformResponse: [(data) => {
    if (typeof data === 'string') {
      try {
        return JSONbig.parse(data)
      } catch (e) {
        return data
      }
    }
    return data
  }],
})

// 后端 R 成功码为 0，兼容 200
const SUCCESS_CODES = [0, 200]

microRequest.interceptors.response.use(
  (res) => {
    const data = res.data
    const code = data?.code
    if (code !== undefined && !SUCCESS_CODES.includes(code)) {
      return Promise.reject(new Error(data.msg || '请求失败'))
    }
    return data?.data !== undefined ? data.data : data
  },
  (err) => Promise.reject(err.response?.data?.msg || err.message || '网络错误')
)

export default microRequest
