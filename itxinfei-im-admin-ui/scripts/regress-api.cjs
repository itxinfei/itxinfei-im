const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-API')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)

  /* ---------- 登录走接口层 ---------- */
  await page.goto(BASE + '/login', { waitUntil: 'networkidle' })
  await wait(500)
  await page.locator('input').first().fill('')
  await page.locator('input').nth(1).fill('')
  await page.locator('.submit').click()
  await wait(400)
  const errEmpty = (await page.locator('.err').innerText()).trim()
  ok('空账号被拦', errEmpty.includes('不能为空'), errEmpty)

  await page.locator('input').first().fill('admin')
  await page.locator('input').nth(1).fill('12345')
  await page.locator('.submit').click()
  await wait(600)
  const errShort = (await page.locator('.err').innerText()).trim()
  ok('短密码由接口层拒绝', errShort.includes('至少 6 位'), errShort)

  await page.locator('input').nth(1).fill('itxinfei-im@2026')
  await page.locator('.submit').click()
  await page.waitForURL('**/dashboard', { timeout: 8000 }).catch(() => {})
  ok('登录成功跳概览', page.url().endsWith('/dashboard'), page.url())
  const token = await page.evaluate(() => localStorage.getItem('itxinfei-im-admin.token'))
  ok('token 已写入 localStorage', !!token && token.startsWith('mock-'), token ? token.slice(0, 12) + '...' : 'null')

  /* ---------- 消息审计走接口层 ---------- */
  await page.goto(BASE + '/messages', { waitUntil: 'networkidle' })
  await page.waitForSelector('.table tbody tr .linkbtn', { timeout: 8000 })
  const rows = await page.locator('.table tbody tr').count()
  ok('接口取到首页 10 条', rows === 10, rows + ' 行')
  const pager = (await page.locator('.pager').innerText()).replace(/\s+/g, ' ')
  ok('分页总数来自数据', pager.includes('共 12 条'), pager.slice(0, 22))

  await page.locator('.table tbody tr').first().click()
  await wait(600)
  ok('抽屉打开', await page.locator('.dr__panel').isVisible())
  const before = (await page.locator('.dr__panel .status').first().innerText()).trim()
  await page.locator('.dr__foot .btn--ghost.is-danger').click()
  await wait(700)
  const after = (await page.locator('.dr__panel .status').first().innerText()).trim()
  ok('标记风险走接口后改状态', after.includes('风险'), before + ' -> ' + after)
  ok('标记后按钮禁用', await page.locator('.dr__foot .btn--ghost.is-danger').isDisabled())
  await page.screenshot({ path: SHOTS + '/api-1-msg-drawer.png' })

  /* ---------- 刷新回到初始数据（mock 不写库） ---------- */
  await page.goto(BASE + '/messages', { waitUntil: 'networkidle' })
  await page.waitForSelector('.table tbody tr .linkbtn', { timeout: 8000 })
  const riskRows = await page.locator('.table tbody .status.is-risk').count()
  ok('刷新后回到初始数据', riskRows === 2, riskRows + ' 条风险（初始 2 条）')

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  console.log('DONE')
  await browser.close()
})().catch((e) => { console.log('ERR', e && e.message); process.exit(1) })
