import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  // 让 Vite 能够处理 .vue 单文件组件。
  plugins: [vue()],
})
