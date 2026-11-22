const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-SHOT2')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)

  const cases = [
    ['/roles', 'roles', '.table tbody tr', 5],
    ['/online', 'online', '.table tbody tr', 4],
    ['/logs', 'logs', '.table tbody tr', 4],
    ['/org', 'org', '.table tbody tr', 6],
  ]

  for (const [path, name, sel, min] of cases) {
    await page.goto(BASE + path, { waitUntil: 'networkidle' })
    const got = await page.waitForSelector(sel, { timeout: 12000 }).then(() => true).catch(() => false)
    ok(`${name} 有内容`, got, got ? 'ok' : 'empty')
    const rows = await page.locator(sel).count()
    ok(`${name} 行数 >= ${min}`, rows >= min, rows + ' 行')
    await page.screenshot({ path: `${SHOTS}/async-${name}.png` })
  }

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  console.log('DONE')
  await browser.close()
})().catch((e) => { console.log('ERR', e && e.message); process.exit(1) })
