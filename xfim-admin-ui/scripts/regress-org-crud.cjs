const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-ORG-CRUD')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)
  const rowNames = async () =>
    (await page.locator('.tnodes .trow__n').allInnerTexts()).map((t) => t.trim())
  const stat = async (i) => (await page.locator('.stats .mini').nth(i).locator('.mini__val').innerText()).trim()
  const goto = async (path) => {
    await page.goto(BASE + path, { waitUntil: 'networkidle' })
    await wait(500)
  }

  await goto('/org')

  /* 1. 指标按树算，不再是写死的 42 */
  ok('部门总数按树统计', (await stat(0)) === '20', await stat(0))
  ok('树头部门数一致', (await page.locator('.tree__head span').innerText()).trim() === '20 个部门', await page.locator('.tree__head span').innerText())

  /* 2. 新建部门：空名称被拦 */
  await page.locator('.pg-head__act .btn--primary').click()
  await wait(300)
  ok('新建部门抽屉打开', await page.locator('.dr__panel').isVisible(), await page.locator('.dr__head h3').innerText())
  await page.locator('.dr__foot .btn--primary').click()
  await wait(300)
  const emptyErr = (await page.locator('.fm__err').innerText()).trim()
  ok('空名称被拦', emptyErr === '请填写部门名称', emptyErr)
  ok('失败时抽屉不关', await page.locator('.dr__panel').isVisible())

  /* 3. 创建成功 */
  await page.locator('.dr__body input').first().fill('回归测试组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(700)
  ok('创建后抽屉关闭', (await page.locator('.dr__panel').count()) === 0)
  const names1 = await rowNames()
  ok('树里出现新部门', names1.includes('回归测试组'), names1.join(' / '))
  ok('指标 +1', (await stat(0)) === '21', await stat(0))
  ok('创建后自动选中', (await page.locator('.dhead h2').innerText()).trim() === '回归测试组', await page.locator('.dhead h2').innerText())

  /* 4. 同级重名被拒 */
  await page.locator('.pg-head__act .btn--primary').click()
  await wait(300)
  await page.locator('.dr__body input').first().fill('回归测试组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(600)
  const dupErr = (await page.locator('.fm__err').innerText()).trim()
  ok('同级重名被拒', dupErr.includes('已有同名部门'), dupErr)
  await page.locator('.dr__foot .btn--ghost', { hasText: '取消' }).click()
  await wait(300)

  /* 5. 改名：树、标题、面包屑同步 */
  await page.locator('.tnodes .trow', { hasText: '回归测试组' }).first().click()
  await wait(300)
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  ok('部门设置抽屉打开', (await page.locator('.dr__head h3').innerText()).trim() === '部门设置')
  await page.locator('.dr__body input').first().fill('回归测试二组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(700)
  const names2 = await rowNames()
  ok('改名后树同步', names2.includes('回归测试二组') && !names2.includes('回归测试组'), names2.join(' / '))
  ok('改名后标题同步', (await page.locator('.dhead h2').innerText()).trim() === '回归测试二组', await page.locator('.dhead h2').innerText())

  /* 6. 空部门可以删掉 */
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  await page.locator('.dr__foot .del').click()
  await wait(300)
  const delDesc = (await page.locator('.dlg__box p').innerText()).trim()
  ok('删除确认文案对得住', delDesc.includes('回归测试二组'), delDesc)
  await page.locator('.dlg__act .btn--danger').click()
  await wait(700)
  ok('删除后树里消失', !(await rowNames()).includes('回归测试二组'))
  ok('指标回到 20', (await stat(0)) === '20', await stat(0))

  /* 7. 有下级的部门删不掉 */
  await page.locator('.tnodes .trow', { hasText: '技术中心' }).first().click()
  await wait(300)
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  await page.locator('.dr__foot .del').click()
  await wait(300)
  await page.locator('.dlg__act .btn--danger').click()
  await wait(600)
  const delToast = (await page.locator('.ts__item .ts__text').last().innerText()).trim()
  ok('有下级时删除被拒', delToast.includes('下级部门'), delToast)
  ok('被拒不关设置抽屉', await page.locator('.dr__panel').isVisible())
  await page.locator('.dr__foot .btn--ghost', { hasText: '取消' }).click()
  await wait(300)

  /* 8. 改名同步到用户管理页的部门筛选 */
  await page.locator('.tnodes .trow', { hasText: 'IM 平台组' }).first().click()
  await wait(300)
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  await page.locator('.dr__body input').first().fill('IM 平台一组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(700)
  const renameToast = (await page.locator('.ts__item .ts__text').last().innerText()).trim()
  ok('改名保存有提示', renameToast.includes('IM 平台一组'), renameToast)
  const renamedInTree = (await rowNames()).includes('IM 平台一组')
  ok('改名后组织树同步', renamedInTree, (await rowNames()).join(' / '))
  /** mock 的数据只在内存里，必须走站内跳转，刷新页面会回到初始数据 */
  await page.locator('.nav__item[href="/users"]').click()
  await wait(900)
  await page.locator('.dept__list li', { has: page.locator('.dept__name', { hasText: 'IM 平台一组' }) }).first().click()
  await wait(500)
  const movedRows = await page.locator('.table tbody .usr__name').count()
  ok('改名后用户页筛得到人', movedRows === 2, `${movedRows} 位`)
  const movedDept = (await page.locator('.table tbody tr').first().innerText()).includes('IM 平台一组')
  ok('用户身上部门文本也改了', movedDept)

  /* 改回原名，别把演示数据改花（同样只能站内跳，刷新会重置 mock） */
  await page.locator('.nav__item[href="/org"]').click()
  await wait(900)
  await page.locator('.tnodes .trow', { hasText: 'IM 平台一组' }).first().click()
  await wait(300)
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  await page.locator('.dr__body input').first().fill('IM 平台组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(700)
  ok('改回原名', (await rowNames()).includes('IM 平台组'), (await rowNames()).join(' / '))

  /* 9. 新建子部门挂在当前部门下 */
  await page.locator('.dhead__act .btn--primary').click()
  await wait(300)
  await page.locator('.dr__body input').first().fill('回归子组')
  await page.locator('.dr__body input').nth(1).fill('测试甲')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(700)
  const subNames = await rowNames()
  ok('子部门挂到当前选中的部门下', subNames.includes('回归子组'), subNames.join(' / '))
  ok('新部门负责人写进去了', (await page.locator('.dhead h2').innerText()).trim() === '回归子组' && (await page.locator('.dmeta').innerText()).includes('测试甲'), await page.locator('.dmeta').innerText())
  await page.screenshot({ path: `${SHOTS}/org-crud.png` })

  /* 清理：删掉刚建的子组 */
  await page.locator('.dhead__act .btn').first().click()
  await wait(300)
  await page.locator('.dr__foot .del').click()
  await wait(300)
  await page.locator('.dlg__act .btn--danger').click()
  await wait(700)

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
  console.log('DONE')
})().catch((e) => {
  console.error('ORG CRUD FAILED', e)
  process.exit(1)
})
