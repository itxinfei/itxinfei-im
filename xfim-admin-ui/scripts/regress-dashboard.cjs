const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-DASH')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)

  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' })
  await page.waitForTimeout(700)

  const labelCount = () => page.locator('.labels span').count()
  const firstLabel = async () => (await page.locator('.labels span').first().innerText()).trim()

  ok('默认 7 天 7 个刻度', (await labelCount()) === 7, (await labelCount()) + ' 个')
  ok('默认首刻度 11-16', (await firstLabel()) === '11-16', await firstLabel())

  await page.locator('.seg button').filter({ hasText: '近 30 天' }).first().click()
  await page.waitForTimeout(400)
  ok('30 天切成 11 个刻度', (await labelCount()) === 11, (await labelCount()) + ' 个')
  ok('30 天首刻度 10-24', (await firstLabel()) === '10-24', await firstLabel())
  await page.screenshot({ path: SHOTS + '/dash-1-30d.png' })

  await page.locator('.seg button').filter({ hasText: '本季度' }).first().click()
  await page.waitForTimeout(400)
  ok('季度切成 9 个刻度', (await labelCount()) === 9, (await labelCount()) + ' 个')
  const q = await firstLabel()
  ok('季度首刻度是 9 月上旬', q.includes('9 月上旬'), q)
  await page.screenshot({ path: SHOTS + '/dash-2-quarter.png' })

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  console.log('DONE')
  await browser.close()
})().catch((e) => { console.log('ERR', e && e.message); process.exit(1) })
