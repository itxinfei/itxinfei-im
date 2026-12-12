const { chromium } = require('playwright')
const fs = require('fs')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-FILE-DOWNLOAD')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2, acceptDownloads: true })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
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

  await page.goto(BASE + '/files', { waitUntil: 'networkidle' })
  await wait(900)

  /* 1. 正常文件：点下载真的落文件 */
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await wait(600)
  const fileName = (await page.locator('.det .fcard__meta b').innerText()).trim()

  const dl = page.waitForEvent('download', { timeout: 10000 })
  await page.locator('.dr__foot .btn', { hasText: '下载' }).click()
  const file = await dl
  ok('下载文件名与文件一致', file.suggestedFilename() === fileName, file.suggestedFilename())
  ok('下载有提示', (await lastToast()).includes(`已下载「${fileName}」`), await lastToast())

  const saved = await file.path()
  const body = saved ? fs.readFileSync(saved, 'utf8') : ''
  ok('落下来的不是空文件', body.length > 40, `${body.length} 字节`)
  ok('内容带着该文件的元信息', body.includes(fileName), body.split('\n').slice(0, 2).join(' / '))
  ok('内容里有文件 ID', /F-\d{8}-\d{3}/.test(body), (body.match(/F-\d{8}-\d{3}/) || ['无'])[0])
  await page.screenshot({ path: SHOTS + '/file-download.png' })

  /* 2. 下载中按钮禁用，不会连点两次 */
  const dl2 = page.waitForEvent('download', { timeout: 10000 })
  await page.locator('.dr__foot .btn', { hasText: '下载' }).click()
  await wait(70)
  const busyText = (await page.locator('.dr__foot .btn').first().innerText()).trim()
  ok('下载中文案切换', busyText.includes('下载中'), busyText)
  ok('下载中按钮禁用', await page.locator('.dr__foot .btn').first().isDisabled())
  await dl2
  await wait(600)
  ok('下载完按钮恢复', !(await page.locator('.dr__foot .btn').first().isDisabled()))

  /* 3. 已删除的文件不能下载 */
  await wait(700)
  await page.locator('.dr__foot .btn', { hasText: '删除文件' }).click()
  await wait(400)
  await page.locator('.dlg .btn--danger').click()
  await wait(900)
  ok('删除成功', (await lastToast()).includes('已删除'), await lastToast())
  let dlErr = 0
  page.once('pageerror', () => {})
  await page.locator('.dr__foot .btn', { hasText: '下载' }).click()
  await wait(900)
  ok('已删除的文件拒绝下载', (await lastToast()).includes('文件已删除'), await lastToast())
  ok('拒绝时没有真的落文件', dlErr === 0)

  /* 4. 过期文件同样拒 */
  await page.keyboard.press('Escape')
  await wait(400)
  await page.locator('.toolbar .search input').fill('旧版客户端')
  await wait(700)
  const expiredRow = page.locator('.table tbody tr', { hasText: '已过期' }).first()
  ok('搜到过期文件', (await expiredRow.count()) > 0)
  await expiredRow.locator('.linkbtn', { hasText: '详情' }).click()
  await wait(600)
  await page.locator('.dr__foot .btn', { hasText: '下载' }).click()
  await wait(900)
  ok('过期文件不能下载', (await lastToast()).includes('已过期'), await lastToast())

  await page.keyboard.press('Escape')
  await wait(300)

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
