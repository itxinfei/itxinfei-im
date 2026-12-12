/**
 * 一条命令跑完全部回归：npm run e2e
 *
 * 每个 regress-*.cjs 自己起浏览、自己断言、自己退出，这里只负责按顺序点火、收尾和汇总。
 * 前置条件是 dev server 已经起来（默认 127.0.0.1:5180），没起来直接报错，不去猜。
 */
const { spawnSync } = require('child_process')
const fs = require('fs')
const path = require('path')

const BASE = process.env.E2E_BASE || 'http://127.0.0.1:5180'
const DIR = __dirname

/** playwright 装在同仓库的 uniapp 工程里，缺 NODE_PATH 时自动补上 */
if (!process.env.NODE_PATH) {
  const cand = path.resolve(DIR, '../../itxinfei-im-uniapp/node_modules')
  if (fs.existsSync(cand)) process.env.NODE_PATH = cand
}

async function devAlive() {
  try {
    const ctrl = new AbortController()
    const timer = setTimeout(() => ctrl.abort(), 5000)
    const res = await fetch(`${BASE}/org`, { signal: ctrl.signal })
    clearTimeout(timer)
    return res.ok
  } catch {
    return false
  }
}

function summarize(name, out) {
  const lines = out.split(/\r?\n/)
  const fail = lines.filter((l) => l.includes('FAIL')).length
  const passed = lines.filter((l) => l.trim().startsWith('PASS')).length
  const sum = lines.find((l) => /合计\s*\d+\s*项/.test(l))
  if (sum) {
    const m = sum.match(/合计\s*(\d+)\s*项：通过\s*(\d+)，失败\s*(\d+)/)
    if (m) return { name, total: Number(m[1]), pass: Number(m[2]), fail: Number(m[3]) || fail, note: '' }
  }
  const p = lines.find((l) => /\d+\/\d+ passed/.test(l))
  if (p) {
    const m = p.match(/(\d+)\/(\d+) passed/)
    return { name, total: Number(m[2]), pass: Number(m[1]), fail: fail, note: '' }
  }
  return { name, total: passed + fail, pass: passed, fail, note: 'no summary' }
}

;(async () => {
  if (!(await devAlive())) {
    console.error(`dev server 没起来：${BASE} 访问不到。先 npm run dev，再跑 npm run e2e。`)
    process.exit(2)
  }

  const scripts = fs
    .readdirSync(DIR)
    .filter((f) => /^regress-.*\.cjs$/.test(f))
    .sort()

  const rows = []
  for (const f of scripts) {
    const name = f.replace(/^regress-/, '').replace(/\.cjs$/, '')
    process.stdout.write(`▶ ${f} ... `)
    const r = spawnSync(process.execPath, [path.join(DIR, f)], {
      env: process.env,
      encoding: 'utf8',
      timeout: 300000,
    })
    const out = `${r.stdout || ''}${r.stderr || ''}`
    const row = summarize(name, out)
    // 脚本自己退出码非 0，即便没解析到失败行也算失败
    if (r.status !== 0 && row.fail === 0) {
      row.fail = 1
      row.note = `exit ${r.status}`
    }
    rows.push(row)
    console.log(`${row.fail ? 'X' : 'OK'} ${row.pass}/${row.total}${row.note ? ' (' + row.note + ')' : ''}`)
    if (r.status === null) {
      console.error(`  注意：${f} 超时或被信号打断`)
    }
  }

  const total = rows.reduce((s, r) => s + r.total, 0)
  const pass = rows.reduce((s, r) => s + r.pass, 0)
  const fail = rows.reduce((s, r) => s + r.fail, 0)
  console.log('')
  console.log(`${scripts.length} 个脚本，${total} 项断言：通过 ${pass}，失败 ${fail}`)
  if (fail) {
    console.log('失败的：' + rows.filter((r) => r.fail).map((r) => r.name).join(', '))
  }
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
