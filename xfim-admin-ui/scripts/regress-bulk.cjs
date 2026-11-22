const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-BULK')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)
  const lastToast = async () => (await page.locator('.ts__item').last().locator('.ts__text').innerText()).trim().replace(/\s+/g, ' ')

  /* ================= 消息审计：批量标记风险 ================= */
  await page.goto(BASE + '/messages', { waitUntil: 'networkidle' })
  await wait(700)
  const rows = page.locator('.table tbody tr')
  const headerCheck = page.locator('.table thead .w-check input')
  const riskBefore = await page.locator('.table tbody .status.is-risk').count()

  ok('默认不出现批量条', (await page.locator('.bulk').count()) === 0)

  await headerCheck.click()
  await wait(280)
  ok('全选后出现批量条', (await page.locator('.bulk').count()) === 1)
  const bulkText = (await page.locator('.bulk__n').innerText()).replace(/\s+/g, ' ')
  ok('计的是当前页 10 条', bulkText === '已选 10 条', bulkText)
  const checkedCount = await page.locator('.table tbody .w-check input:checked').count()
  ok('行内实际勾中 10 个', checkedCount === 10, `${checkedCount} 个`)

  await rows.nth(0).locator('.w-check input').click()
  await wait(240)
  const halfText = (await page.locator('.bulk__n').innerText()).replace(/\s+/g, ' ')
  ok('取消一行后计 9 条', halfText === '已选 9 条', halfText)
  const half = await headerCheck.evaluate((el) => el.indeterminate)
  ok('表头复选框变半选', half === true, String(half))

  await page.screenshot({ path: `${SHOTS}/bulk-message.png` })
  await page.locator('.bulk .btn--primary').click()
  await wait(700)
  const toastText = await lastToast()
  ok('批量标记给出条数', /已标记 \d+ 条风险/.test(toastText), toastText)
  ok('批量条已收起', (await page.locator('.bulk').count()) === 0)
  const riskAfter = await page.locator('.table tbody .status.is-risk').count()
  ok('表格里风险行真的变多', riskAfter > riskBefore, `${riskBefore} → ${riskAfter}`)

  /* 选中里混有已标记的，应提示跳过而不是报错 */
  const riskRowIdx = await page.evaluate(() => {
    const trs = [...document.querySelectorAll('.table tbody tr')]
    return trs.findIndex((tr) => tr.querySelector('.status.is-risk') !== null)
  })
  const normalRowIdx = await page.evaluate(() => {
    const trs = [...document.querySelectorAll('.table tbody tr')]
    return trs.findIndex((tr) => tr.querySelector('.status.is-risk') === null)
  })
  ok('能找到一条风险行和一条普通行', riskRowIdx >= 0 && normalRowIdx >= 0, `${riskRowIdx}/${normalRowIdx}`)
  await rows.nth(riskRowIdx).locator('.w-check input').click()
  await rows.nth(normalRowIdx).locator('.w-check input').click()
  await wait(240)
  await page.locator('.bulk .btn--primary').click()
  await wait(700)
  const mixedToast = await lastToast()
  ok('跳过已标记并报数', /已标记 1 条风险，另有 1 条之前已标记/.test(mixedToast), mixedToast)

  /* ================= 用户管理：批量停用 ================= */
  await page.goto(BASE + '/users', { waitUntil: 'networkidle' })
  await wait(700)
  const uRows = page.locator('.table tbody tr')
  const activeBefore = await page.locator('.table tbody .status.is-active').count()

  await uRows.nth(0).locator('.w-check input').click()
  await uRows.nth(1).locator('.w-check input').click()
  await wait(240)
  const uBulk = (await page.locator('.bulk__n').innerText()).replace(/\s+/g, ' ')
  ok('用户页批量条计 2 位', uBulk === '已选 2 位', uBulk)

  await page.screenshot({ path: `${SHOTS}/bulk-user.png` })
  await page.locator('.bulk .is-danger').click()
  await wait(700)
  const uToast = await lastToast()
  ok('批量停用提示条数', /已停用 \d+ 位用户/.test(uToast), uToast)
  const activeAfter = await page.locator('.table tbody .status.is-active').count()
  ok('启用行数真的减少', activeAfter < activeBefore, `${activeBefore} → ${activeAfter}`)
  ok('用户页批量条已收起', (await page.locator('.bulk').count()) === 0)

  /* 再选两个已停用的，提示不需要重复操作 */
  const disabledIdx = await page.evaluate(() => {
    const trs = [...document.querySelectorAll('.table tbody tr')]
    return trs.map((tr, i) => (tr.querySelector('.status.is-disabled') ? i : -1)).filter((i) => i >= 0).slice(0, 2)
  })
  ok('找到 2 位停用用户', disabledIdx.length === 2, disabledIdx.join(','))
  for (const i of disabledIdx) await uRows.nth(i).locator('.w-check input').click()
  await wait(240)
  await page.locator('.bulk .is-danger').click()
  await wait(500)
  const dupToast = await lastToast()
  ok('已是停用状态时不重复调接口', dupToast.includes('都已是「停用」状态'), dupToast)

  await page.locator('.bulk .btn--ghost').last().click()
  await wait(240)
  ok('取消选择清空批量条', (await page.locator('.bulk').count()) === 0)

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
  console.log('DONE')
})().catch((e) => {
  console.error('BULK FAILED', e)
  process.exit(1)
})
