import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    proxy: {

      // 原有项目 API（保持向后兼容）
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
      // 订单管理服务 - 明确指定路径重写
      '/api/orders': {
        target: 'http://localhost:8082',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
      // 新增微服务项目 API - 通过 Gateway 网关访问
      '/micro-api': {
        target: 'http://localhost:9000',
        changeOrigin: true,
        secure: false,
        // 将 /micro-api 重写为 /api
        rewrite: (path) => path.replace(/^\/micro-api/, '/api'),
      },
    },
  },
})
