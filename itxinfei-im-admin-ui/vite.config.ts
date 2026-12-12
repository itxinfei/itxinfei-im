import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

/**
 * 后端 itxinfei-im-admin 跑在 8080。
 * 注意前缀不能统一剥掉：IM 管理端接口自带 /api 前缀（/api/admin/*、/api/im/*），
 * 若依原生接口则没有（/system/*、/monitor/*、/login）。
 * 所以这里只做转发、不改写路径，前端按后端的真实路径写。
 */
const BACKEND = 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  server: {
    port: 5180,
    host: '127.0.0.1',
    open: false,
    proxy: {
      '/api': { target: BACKEND, changeOrigin: true },
      '/system': { target: BACKEND, changeOrigin: true },
      '/monitor': { target: BACKEND, changeOrigin: true },
      /* 前端自己也有 /login 页面路由：只放行接口调用（POST / JSON），HTML 请求还给 SPA */
      '/login': {
        target: BACKEND,
        changeOrigin: true,
        bypass: (req) =>
          req.method === 'GET' && String(req.headers.accept || '').includes('text/html')
            ? '/index.html'
            : undefined,
      },
      '/logout': { target: BACKEND, changeOrigin: true },
      '/getInfo': { target: BACKEND, changeOrigin: true },
      '/captchaImage': { target: BACKEND, changeOrigin: true },
    },
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 900,
  },
})
