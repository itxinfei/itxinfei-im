const { chromium } = require('playwright')
const path = require('path')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-MSG2')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, p, v) => console.log(`${p ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)

  await page.goto(BASE + '/messages', { waitUntil: 'networkidle' })
  await page.waitForTimeout(700)
  ok('统计卡已删除', (await page.locator('.stats').count()) === 0)
  ok('操作列无省略按钮', (await page.locator('.table tbody .acts .linkbtn').count()) === (await page.locator('.table tbody tr').count()))
  ok('页头整块已删除', (await page.locator('.pg-head').count()) === 0 && (await page.locator('h1').count()) === 0)
  const tbY = (await page.locator('.toolbar').boundingBox()).y
  ok('筛选条顶部留白 24', Math.round(tbY - 64) === 24, Math.round(tbY - 64) + 'px')
  await page.screenshot({ path: path.join(SHOTS, 'msg-5-slim.png') })
  await page.locator('.table tbody tr').first().click()
  await page.waitForTimeout(500)
  ok('抽屉仍可打开', await page.locator('.dr__panel').isVisible())
  await page.screenshot({ path: path.join(SHOTS, 'msg-6-drawer.png') })
  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
})().catch((e) => { console.log('ERR', e && e.message); process.exit(1) })
