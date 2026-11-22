const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-DING-BULK')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)
  const lastToast = async () => (await page.locator('.ts__item').last().locator('.ts__text').innerText()).trim().replace(/\s+/g, ' ')
  const rows = () => page.locator('.table tbody tr')
  const headerCheck = () => page.locator('.table thead .w-check input')
  const nudgeText = async () => Number((await page.locator('.kv li', { hasText: '已催办' }).locator('b').innerText()).replace(/\D/g, ''))

  await page.goto(BASE + '/ding', { waitUntil: 'networkidle' })
  await wait(700)

  ok('默认不出现批量条', (await page.locator('.bulk').count()) === 0)

  /** 记下第一条「还能催」的 DING，批量后核对它的催办次数 */
  const urgableIdx = await page.evaluate(() => {
    const trs = [...document.querySelectorAll('.table tbody tr')]
    return trs.findIndex((tr) => tr.querySelector('.status.is-pending, .status.is-timeout') !== null)
  })
  ok('首页能找到可催的 DING', urgableIdx >= 0, `第 ${urgableIdx + 1} 行`)

  await rows().nth(urgableIdx).locator('td').nth(1).click()
  await wait(500)
  ok('详情抽屉已打开', (await page.locator('.det').count()) === 1)
  const nudgeBefore = await nudgeText()
  const ruleText = (await page.locator('.rule').innerText()).trim().replace(/\s+/g, ' ')
  ok('抽屉里写明升级规则', /P0|P1|P2/.test(ruleText) && ruleText.includes('分钟'), ruleText.slice(0, 40))
  await page.screenshot({ path: `${SHOTS}/ding-rule.png` })
  await page.keyboard.press('Escape')
  await wait(400)

  /* 全选当前页 */
  await headerCheck().click()
  await wait(300)
  const bulkText = (await page.locator('.bulk__n').innerText()).replace(/\s+/g, ' ')
  ok('全选后批量条出现且计数正确', bulkText === '已选 10 条', bulkText)
  const btnText = (await page.locator('.bulk .btn--primary').innerText()).replace(/\s+/g, ' ')
  const urgable = Number((btnText.match(/催办 (\d+) 条/) || [])[1] || 0)
  ok('按钮直接给出可催条数', urgable > 0 && urgable <= 10, `${btnText}（可催 ${urgable}）`)
  const hasTip = (await page.locator('.bulk__tip').count()) === 1
  ok('有不可催条目时给出说明', urgable === 10 ? !hasTip : hasTip, `urgable=${urgable} tip=${hasTip}`)

  /* 取消一条勾选，但不要取消要核对的这条 */
  const dropIdx = urgableIdx === 0 ? 1 : 0
  await rows().nth(dropIdx).locator('.w-check input').click()
  await wait(250)
  const half = await headerCheck().evaluate((el) => el.indeterminate)
  ok('取消一条后表头变半选', half === true, String(half))
  const afterText = (await page.locator('.bulk__n').innerText()).replace(/\s+/g, ' ')
  ok('计数随之减一', afterText === '已选 9 条', afterText)

  await page.screenshot({ path: `${SHOTS}/ding-bulk.png` })
  await page.locator('.bulk .btn--primary').click()
  await wait(900)
  const toastText = await lastToast()
  const m = toastText.match(/已催办 (\d+) 条 DING(?:，跳过 (\d+) 条已确认或已撤回的)?/)
  const done = Number(m?.[1] || 0)
  const skipped = Number(m?.[2] || 0)
  ok('批量催办报真实条数', !!m, toastText)
  ok('催办 + 跳过 = 选中数', done + skipped === 9, `${done} + ${skipped} = ${done + skipped}`)
  ok('批量条已收起', (await page.locator('.bulk').count()) === 0)

  /* 这条被催过后，抽屉里次数应 +1 */
  await rows().nth(urgableIdx).locator('td').nth(1).click()
  await wait(500)
  const nudgeAfter = await nudgeText()
  const delta = Number(nudgeAfter) - Number(nudgeBefore)
  ok('被催过的条目次数真实加一', delta === 1, `${nudgeBefore} → ${nudgeAfter}`)
  await page.keyboard.press('Escape')
  await wait(400)

  /* 已确认的 DING 不应被催 */
  await page.locator('.tabs button', { hasText: '已确认' }).click()
  await wait(500)
  await headerCheck().click()
  await wait(250)
  const confirmedBtn = (await page.locator('.bulk .btn--primary').innerText()).replace(/\s+/g, ' ')
  const cUrgable = Number((confirmedBtn.match(/催办 (\d+) 条/) || [])[1] || 0)
  ok('已确认页可催条数为 0', cUrgable === 0, confirmedBtn)
  ok('没有可催条目时按钮禁用', await page.locator('.bulk .btn--primary').isDisabled())

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
  console.log('DONE')
})().catch((e) => {
  console.error('DING BULK FAILED', e)
  process.exit(1)
})
