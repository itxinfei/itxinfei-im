/**
 * 打包产物端到端回归：先 build，再对 dist 跑同一套 e2e 用例。
 * 用法：node scripts/e2e-dist.mjs [playwright 额外参数]
 */
import { spawn } from 'node:child_process'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')

function run(cmd, args, env = {}) {
  return new Promise((resolve, reject) => {
    const p = spawn(cmd, args, {
      cwd: root,
      stdio: 'inherit',
      shell: process.platform === 'win32',
      env: { ...process.env, ...env },
    })
    p.on('exit', (code) => (code === 0 ? resolve(code ?? 0) : reject(new Error(`${cmd} 退出码 ${code}`))))
    p.on('error', reject)
  })
}

try {
  console.log('① 构建 dist/build/h5 …')
  await run('npm', ['run', 'build:h5'])
  console.log('② 对 dist 跑 e2e …')
  await run('npx', ['playwright', 'test', ...process.argv.slice(2)], {
    ITXINFEI_IM_BASE: 'http://127.0.0.1:5176',
  })
} catch (e) {
  console.error(String(e.message ?? e))
  process.exit(1)
}
