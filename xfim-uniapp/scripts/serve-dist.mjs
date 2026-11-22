/**
 * 静态服务 dist/build/h5，供端到端测试验证"打包产物"而不是 dev 源码。
 * 用法：node scripts/serve-dist.mjs [port]
 * 注意：不要用 file:// 直开 dist，module script 会被 CORS 拦成白屏。
 */
import { createServer } from 'node:http'
import { createReadStream, existsSync, statSync } from 'node:fs'
import { extname, join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const base = join(here, '..', 'dist', 'build', 'h5')
const port = Number(process.argv[2] ?? 5176)

const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.json': 'application/json',
  '.woff2': 'font/woff2',
}

if (!existsSync(base)) {
  console.error('dist 不存在，请先跑 npm run build:h5')
  process.exit(1)
}

createServer((req, res) => {
  let p = decodeURIComponent((req.url ?? '/').split('?')[0])
  if (p === '/') p = '/index.html'
  const file = join(base, p)
  if (!existsSync(file) || statSync(file).isDirectory()) {
    res.writeHead(404)
    return res.end('404')
  }
  res.writeHead(200, { 'Content-Type': TYPES[extname(file)] ?? 'application/octet-stream' })
  createReadStream(file).pipe(res)
}).listen(port, '127.0.0.1', () => console.log(`serving ${base} on ${port}`))
