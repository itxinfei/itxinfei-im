/**
 * 上传人跟着登录身份走：用 U0002（李雯）登录，传一单，确认记录的是她本人，
 * 个人空间路径也落在她的 U0002 下，而不是写死的某个名字。
 *
 * 注意：mock 的库在内存里，page.goto 会重载页面把库重置掉，
 * 所以登录之后一律用站内跳转，不能再 goto。
 */
const { chromium } = require('playwright')
const fs = require('fs')
const path = require('path')

fs.mkdirSync(path.join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || path.join(__dirname, 'shots')

const bytes = (kb) => Buffer.alloc(kb * 1024, 0x41)

;(async () => {
  console.log('START-UPLOADER')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => {
    if (m.type() === 'error') errs.push(m.text())
  })
  page.on('pageerror', (e) => errs.push(String(e)))
  let pass = 0
  let fail = 0
  const ok = (n, cond, v) => {
    if (cond) pass++
    else fail++
    console.log(`${cond ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  }
  const wait = (ms) => page.waitForTimeout(ms)
  const lastToast = async () => (await page.locator('.ts__item .ts__text').last().innerText()).trim()

  /* 1. 用李雯的工号登录 */
  await page.goto(BASE + '/login', { waitUntil: 'networkidle' })
  await wait(400)
  const acc = page.locator('input[placeholder="请输入账号 / 工号"]')
  const pwd = page.locator('input[placeholder="请输入密码"]')
  await acc.fill('U0002')
  await pwd.fill('itxinfei-im@2026')
  await page.locator('button.submit').click()
  await wait(900)
  ok('登录后进了工作台', page.url().includes('/dashboard'), page.url())

  /* 2. 站内跳到云盘（goto 会重置 mock 库） */
  await page.locator('.nav__item', { hasText: '云盘与文件' }).click()
  await wait(900)
  ok('云盘页已打开', page.url().includes('/files'), page.url())

  /* 3. 传到个人空间 */
  await page.locator('.pg-head__act .btn', { hasText: '上传文件' }).click()
  await wait(500)
  await page.locator('.up__input').setInputFiles({ name: '我的周报-1123.md', mimeType: 'text/markdown', buffer: bytes(30) })
  await wait(300)
  await page.locator('.dr__foot .btn--primary').click()
  await wait(1400)
  ok('上传有提示', (await lastToast()).includes('已上传「我的周报-1123.md」'), await lastToast())

  /* 4. 首行上传人应当是李雯，不是写死的名字 */
  const firstBy = (await page.locator('.table tbody tr').first().locator('td').nth(3).innerText()).trim()
  ok('上传人跟着登录身份走（李雯）', firstBy === '李雯', firstBy)
  ok('上传人不是写死的那位', firstBy !== '张启明', firstBy)

  const firstWhere = (await page.locator('.table tbody tr').first().locator('td').nth(2).innerText()).trim()
  ok('归属是个人空间', firstWhere === '个人空间', firstWhere)

  /* 5. 详情里的存储路径落在 U0002 下 */
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await wait(600)
  const kv = (await page.locator('.kv li').allInnerTexts()).map((s) => s.replace(/\s+/g, ' ').trim())
  const kvPath = kv.find((s) => s.startsWith('存储路径')) || ''
  ok('存储路径在 U0002 下', kvPath.includes('/user/U0002/files/'), kvPath)
  const kvBy = kv.find((s) => s.startsWith('上传人')) || ''
  ok('详情上传人也是李雯', kvBy.includes('李雯'), kvBy)

  await page.screenshot({ path: SHOTS + '/file-uploader.png' })

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
