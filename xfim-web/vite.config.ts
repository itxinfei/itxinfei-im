import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// 后端地址：本机 8080 常被别的项目占用时，用 VITE_BACKEND=http://localhost:8090 起 dev server
const backend = process.env.VITE_BACKEND || 'http://localhost:8080'
const wsBackend = backend.replace(/^http/, 'ws')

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
      // 后端地址见文件顶部的 backend，可用 VITE_BACKEND 覆盖
      '/api': {
        target: backend,
        changeOrigin: true,
      },
      '/ws': {
        target: wsBackend,
        ws: true,
      },
      // 登录/退出/用户信息是若依原生接口，不带 /api 前缀；GET 请求交还给前端自己渲染
      ...Object.fromEntries(
        ['/login', '/logout', '/getInfo', '/captchaImage'].map((p) => [
          p,
          {
            target: backend,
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
