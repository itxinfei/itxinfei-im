/**
 * 样式护栏：跑各端 stylelint，跟 design/style-baseline.json 里的存量比。
 * 存量不动，只拦"不许涨"——今天新写的裸色、!important、:deep 会被当场打回。
 *
 * 用法（在仓库根）：
 *   node design/guard-style.mjs            # 对比基线，涨了就非 0 退出
 *   node design/guard-style.mjs --update    # 存量清掉了，重写基线
 */
import { spawnSync } from 'node:child_process'
import { readFileSync, writeFileSync, existsSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = dirname(dirname(fileURLToPath(import.meta.url)))
const baselinePath = join(root, 'design', 'style-baseline.json')
const projects = ['itxinfei-im-admin-ui', 'itxinfei-im-web', 'itxinfei-im-uniapp']
const glob = 'src/**/*.{vue,scss,css,ts}'

function lint(project) {
  const bin = join(root, project, 'node_modules', '.bin', process.platform === 'win32' ? 'stylelint.cmd' : 'stylelint')
  if (!existsSync(bin)) return { error: 'stylelint 未安装' }
  const r = spawnSync(bin, [glob, '--formatter', 'json'], {
    cwd: join(root, project),
    encoding: 'utf8',
    shell: process.platform === 'win32',
    maxBuffer: 32 * 1024 * 1024,
  })
  // Windows 下 .cmd 包装会把报告写到 stderr，两边一起取，再从中截出 JSON 数组
  const out = `${r.stdout || ''}\n${r.stderr || ''}`.replace(/^\uFEFF/, '')
  const start = out.indexOf('[')
  if (start === -1) return { error: '没有拿到 stylelint 报告，检查包是否装好' }
  try {
    const files = JSON.parse(out.slice(start))
    const count = files.reduce((n, f) => n + f.warnings.length, 0)
    const detail = files
      .filter((f) => f.warnings.length)
      .map((f) => `${f.source.replace(root, '').replace(/^[\\/]/, '')}(${f.warnings.length})`)
    return { count, detail }
  } catch {
    return { error: 'stylelint 报告解析失败' }
  }
}

const update = process.argv.includes('--update')
const baseline = existsSync(baselinePath) ? JSON.parse(readFileSync(baselinePath, 'utf8')) : {}
const next = { ...baseline }
let failed = false

for (const p of projects) {
  const res = lint(p)
  if (res.error) {
    console.log(`✗ ${p.padEnd(15)} ${res.error}`)
    failed = true
    continue
  }
  const allowed = baseline[p] ?? 0
  if (res.count > allowed) {
    console.log(`✗ ${p.padEnd(15)} 违规 ${res.count}，基线 ${allowed} —— 涨了 ${res.count - allowed}`)
    ;(res.detail || []).forEach((d) => console.log(`    ${d}`))
    failed = true
  } else {
    const tail = res.count < allowed ? `，比基线少 ${allowed - res.count}（可 --update 收紧）` : ''
    console.log(`✓ ${p.padEnd(15)} 违规 ${res.count} / 基线 ${allowed}${tail}`)
    if (res.count !== allowed) next[p] = res.count
  }
}

if (update) {
  writeFileSync(baselinePath, JSON.stringify(next, null, 2) + '\n', 'utf8')
  console.log(`\n基线已写入 ${baselinePath}`)
}

process.exit(failed ? 1 : 0)
