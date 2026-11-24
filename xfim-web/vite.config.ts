import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  // 相对路径：Electron 用 file:// 打开 dist/index.html 时资源才能加载
  base: './',
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    strictPort: false,
    proxy: {
      // 后端 Spring Boot 默认 8080，前端统一走 /api
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
      },
      // 登录/退出/用户信息是若依原生接口，不带 /api 前缀；GET 请求交还给前端自己渲染
      ...Object.fromEntries(
        ['/login', '/logout', '/getInfo', '/captchaImage'].map((p) => [
          p,
          {
            target: 'http://localhost:8080',
            changeOrigin: true,
            bypass(req: { method?: string; headers: Record<string, string | undefined> }) {
              const accept = req.headers?.accept ?? ''
              if (req.method === 'GET' && accept.includes('text/html')) return '/index.html'
              return undefined
            },
          },
        ]),
      ),
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 1200,
  },
})
