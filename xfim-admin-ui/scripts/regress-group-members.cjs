const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-GROUP-MEMBERS')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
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
  const memRows = () => page.locator('.mlist li')
  const subtitle = async () => (await page.locator('.dr__panel').last().locator('.dr__hd p').innerText()).trim()

  await page.goto(BASE + '/groups', { waitUntil: 'networkidle' })
  await wait(700)

  /* 1. 从群详情进成员管理 */
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await wait(500)
  await page.locator('.dr__panel .btn--ghost', { hasText: '成员管理' }).click()
  await wait(700)
  ok('成员抽屉打开', (await page.locator('.dr__panel').count()) === 2, String(await page.locator('.dr__panel').count()))
  ok('副标题带群名与人数', (await subtitle()).includes('268 人'), await subtitle())
  ok('成员来自接口（12 行）', (await memRows().count()) === 12, String(await memRows().count()))
  ok('第一行是群主', (await memRows().first().locator('.tag').innerText()).trim() === '群主')
  ok('第二行是管理员', (await memRows().nth(1).locator('.tag').innerText()).trim() === '管理员', await memRows().nth(1).locator('.tag').innerText())
  ok('群主的移出按钮禁用', await memRows().first().locator('.linkbtn').isDisabled())

  /* 2. 移出一个成员：行数、副标题、列表页成员数一起变 */
  const kicked = (await memRows().nth(1).locator('b').innerText()).trim()
  await memRows().nth(1).locator('.linkbtn').click()
  await wait(700)
  ok('移出有提示', (await lastToast()).includes(`已把「${kicked}」移出群`), await lastToast())
  ok('移出后行数 -1', (await memRows().count()) === 11, String(await memRows().count()))
  ok('副标题人数 -1', (await subtitle()).includes('267 人'), await subtitle())
  const listCount = (await page.locator('.table tbody tr').first().locator('td').nth(3).innerText()).trim()
  ok('列表页人数同步', listCount === '267', listCount)

  /* 3. 从通讯录加人 */
  await page.locator('.mm__add').click()
  await wait(700)
  ok('候选区展开', await page.locator('.mpick').isVisible())
  const candNames = (await page.locator('.mpick__list li b').allInnerTexts()).map((t) => t.trim())
  ok('候选只剩不在群里的', candNames.join(' / ') === '李雯 / 王琳 / 林深', candNames.join(' / '))
  ok('候选行数不超过预览上限 6', candNames.length <= 6, String(candNames.length))
  ok('不足 6 位时不出现展开提示', (await page.locator('.mpick__more').count()) === 0, String(await page.locator('.mpick__more').count()))

  const joinBtn = page.locator('.mpick__act .btn--primary')
  const pickN = page.locator('.mpick__n')
  ok('没勾人时加入按钮禁用', await joinBtn.isDisabled())
  ok('没勾人时计数是 0', (await pickN.innerText()).includes('已选 0 位'), await pickN.innerText())

  await page.locator('.mpick__list li', { hasText: '李雯' }).locator('.xcheck').click()
  await wait(300)
  ok('勾一个后计数 1', (await pickN.innerText()).includes('已选 1 位'), await pickN.innerText())
  ok('按钮文案带数量', (await joinBtn.innerText()).includes('加入 1 位'), await joinBtn.innerText())
  ok('勾中的行高亮', (await page.locator('.mpick__list li.is-on').count()) === 1, String(await page.locator('.mpick__list li.is-on').count()))

  await page.locator('.mpick__act .linkbtn').click()
  await wait(300)
  ok('全选后计数 3', (await pickN.innerText()).includes('已选 3 位'), await pickN.innerText())
  await page.locator('.mpick__act .linkbtn').click()
  await wait(300)
  ok('再点一次取消全选', (await pickN.innerText()).includes('已选 0 位'), await pickN.innerText())

  await page.locator('.mpick__list li', { hasText: '李雯' }).locator('.xcheck').click()
  await page.locator('.mpick__list li', { hasText: '林深' }).locator('.xcheck').click()
  await wait(300)
  ok('勾两个后计数 2', (await pickN.innerText()).includes('已选 2 位'), await pickN.innerText())
  await page.screenshot({ path: SHOTS + '/group-add.png' })

  await joinBtn.click()
  await wait(800)
  ok('批量加入有提示', (await lastToast()).includes('已把 2 位成员加进群'), await lastToast())
  ok('批量加入后行数 +2', (await memRows().count()) === 13, String(await memRows().count()))
  ok('批量加入后人数 269', (await subtitle()).includes('269 人'), await subtitle())
  ok('候选人少两个（只剩王琳）', (await page.locator('.mpick__list li').count()) === 1, String(await page.locator('.mpick__list li').count()))
  ok('加入后勾选已清空', (await page.locator('.mpick__list li.is-on').count()) === 0, String(await page.locator('.mpick__list li.is-on').count()))

  /* 4. 再把刚加的人移出去，数据回到原样 */
  const row = page.locator('.mlist li', { hasText: '林深' })
  await row.locator('.linkbtn').click()
  await wait(700)
  ok('移出新加的人成功', (await memRows().count()) === 12, String(await memRows().count()))
  ok('人数回到 268', (await subtitle()).includes('268 人'), await subtitle())

  /* 5. 成员页签名筛选照常可用 */
  if (await page.locator('.mpick').isVisible()) await page.locator('.mpick__head .linkbtn').click()
  await wait(300)
  await page.locator('.chips .chip', { hasText: '群主' }).click()
  await wait(400)
  ok('按角色筛只剩群主', (await memRows().count()) === 1, String(await memRows().count()))
  await page.locator('.chips .chip', { hasText: '管理员' }).click()
  await wait(400)
  ok('管理员已被移出所以筛不到', (await memRows().count()) === 0, String(await memRows().count()))
  await page.locator('.chips .chip', { hasText: '全部' }).click()
  await wait(400)
  ok('切回全部恢复 12 行', (await memRows().count()) === 12, String(await memRows().count()))

  await wait(2800)
  await page.screenshot({ path: SHOTS + '/group-members.png' })

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
