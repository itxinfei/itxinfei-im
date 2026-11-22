const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-SEARCH')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)
  const cmdInput = () => page.locator('.cmd__in input')
  const items = () => page.locator('.cmd__list li')
  const tags = () => page.locator('.cmd__tag')

  const openCmd = async (text) => {
    await page.keyboard.press('Control+K')
    await wait(300)
    await cmdInput().fill(text)
    await wait(600)
  }

  /* ---------- 快捷键聚焦 ---------- */
  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' })
  await wait(500)
  await page.keyboard.press('Control+K')
  await wait(300)
  const focused = await page.evaluate(() => document.activeElement?.closest('.cmd__in') !== null)
  ok('Ctrl+K 聚焦搜索框', focused)

  /* ---------- 搜用户 ---------- */
  await cmdInput().fill('张启明')
  await wait(600)
  const userTag = await tags().allInnerTexts()
  ok('用户结果带标签', userTag.includes('用户'), userTag.join('/'))
  const hint = (await page.locator('.cmd__hint span').first().innerText()).trim()
  ok('计数说的是结果不是页面', /^\d+ 个结果$/.test(hint), hint)
  const firstName = (await items().first().locator('b').innerText()).trim()
  ok('首条命中张启明', firstName === '张启明', firstName)
  await page.screenshot({ path: `${SHOTS}/cmd-entity.png` })

  await items().first().click()
  await wait(700)
  const userUrl = decodeURIComponent(page.url())
  ok('跳用户管理并带 q', userUrl.includes('/users?q=张启明'), userUrl)
  const userKw = await page.locator('.search input').inputValue()
  ok('搜索框回填关键词', userKw === '张启明', userKw)
  const userRows = await page.locator('.table tbody tr').count()
  ok('用户列表按关键词收敛', userRows === 1, `${userRows} 行（mock 里只有一位张启明）`)

  /* ---------- 搜文件 ---------- */
  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' })
  await wait(400)
  await openCmd('预算表')
  const fileTag = await tags().allInnerTexts()
  ok('文件结果带标签', fileTag.includes('文件'), fileTag.join('/'))
  await items().first().click()
  await wait(700)
  const fileUrl = decodeURIComponent(page.url())
  ok('跳云盘并带 q', fileUrl.includes('/files?q=') && fileUrl.includes('预算表'), fileUrl)
  const fileRows = await page.locator('.table tbody tr').count()
  ok('文件列表按关键词收敛', fileRows === 1, `${fileRows} 行`)

  /* ---------- 菜单页仍可搜 ---------- */
  await page.goto(BASE + '/dashboard', { waitUntil: 'networkidle' })
  await wait(400)
  await openCmd('日志')
  const firstLabel = (await items().first().locator('b').innerText()).trim()
  ok('菜单命中排在第一位', firstLabel === '操作日志', firstLabel)
  await page.keyboard.press('Enter')
  await wait(700)
  ok('回车进入操作日志', page.url().endsWith('/logs'), page.url())

  /* ---------- 无结果 ---------- */
  await openCmd('zzzz没有这个词')
  const empty = await page.locator('.cmd__empty').count()
  ok('无结果给出空态', empty === 1, `${empty} 个空态`)
  const emptyTip = empty ? (await page.locator('.cmd__empty p').innerText()).trim() : ''
  ok('空态文案是举例不是教程', emptyTip.includes('张启明') && emptyTip.includes('设计稿'), emptyTip)

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
  console.log('DONE')
})().catch((e) => {
  console.error('SEARCH FAILED', e)
  process.exit(1)
})
