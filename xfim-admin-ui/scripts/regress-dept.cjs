const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-DEPT')
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)
  const wait = (ms) => page.waitForTimeout(ms)
  const lastToast = async () => (await page.locator('.ts__item').last().locator('.ts__text').innerText()).trim()
  const rowCount = () => page.locator('.table tbody tr').count()
  const deptNode = (name) => page.locator('.dept__list li', { has: page.locator('.dept__name', { hasText: name }) }).first()
  const deptNum = async (name) => Number((await deptNode(name).locator('.dept__n').innerText()).trim())
  const footer = async () => (await page.locator('.pager').innerText()).trim().replace(/\s+/g, ' ')

  await page.goto(BASE + '/users', { waitUntil: 'networkidle' })
  await wait(700)

  const all = await rowCount()
  ok('默认展示全部用户', all === 10, `${all} 行`)
  ok('根节点人数等于用户总数', (await deptNum('心飞科技')) === all, `${await deptNum('心飞科技')}`)

  /* 技术中心含四个组 */
  await deptNode('技术中心').click()
  await wait(400)
  const techRows = await rowCount()
  ok('点技术中心筛出 4 人', techRows === 4, `${techRows} 行`)
  ok('树上的数字同步为 4', (await deptNum('技术中心')) === 4, `${await deptNum('技术中心')}`)
  ok('筛选条件写进 URL', page.url().includes('dept=D11'), page.url())
  ok('底部总数同步', (await footer()).includes('共 4 位'), await footer())
  await page.screenshot({ path: `${SHOTS}/dept-filter.png` })

  /* 子部门只筛自己 */
  await deptNode('架构组').click()
  await wait(400)
  const archRows = await rowCount()
  ok('点架构组只剩 1 人', archRows === 1, `${archRows} 行`)
  const name = (await page.locator('.table tbody tr').first().locator('.usr__name').innerText()).trim()
  ok('这个人是张启明', name === '张启明', name)

  /* 树与组织架构页同源：只有组织架构数据里才有「交付中心」 */
  const hasDelivery = (await deptNode('交付中心').count()) === 1
  ok('部门树来自组织架构接口', hasDelivery && (await deptNode('交付中心').locator('.dept__n').innerText()).trim() === '0', `交付中心 ${hasDelivery}`)

  /* 中心级筛选：产品与设计 2 人（李雯 + 赵敏），点子组产品组仍是这 2 人 */
  await deptNode('产品与设计').click()
  await wait(400)
  const prodRows = await rowCount()
  ok('中心节点能筛到下级的人', prodRows === 2, `${prodRows} 行`)
  ok('中心人数等于子组之和', (await deptNum('产品与设计')) === 2, `${await deptNum('产品与设计')}`)
  await deptNode('产品组').click()
  await wait(400)
  const prodGroupRows = await rowCount()
  ok('产品组节点也是 2 人', prodGroupRows === 2, `${prodGroupRows} 行`)

  /* 部门归属跟着树走：林深从「外部/合作方」落到「职能中心 / 法务合规」 */
  await deptNode('法务合规').click()
  await wait(400)
  const extRows = await rowCount()
  ok('法务合规筛到林深', extRows === 1, `${extRows} 行`)

  /* 组合筛选：技术中心 + 停用 = 0 */
  await deptNode('技术中心').click()
  await wait(300)
  await page.locator('.tabs button', { hasText: '停用' }).click()
  await wait(400)
  const onlyUser = await page.locator('.table tbody .usr__name').count()
  ok('技术中心里没有停用的人', onlyUser === 0 && (await page.locator('.empty').count()) === 1, `${onlyUser} 位用户`)
  ok('空态提示的是当前筛选', (await page.locator('.empty p').innerText()).trim() === '该筛选条件下没有用户')
  ok('URL 同时带上两个条件', page.url().includes('dept=D11') && page.url().includes('status=disabled'), page.url())

  /* 刷新后筛选不丢 */
  await page.goto(BASE + '/users?dept=D11', { waitUntil: 'networkidle' })
  await wait(600)
  ok('带 dept 参数进来直接筛好', (await rowCount()) === 4, `${await rowCount()} 行`)
  const activeTree = (await page.locator('.dept__list li.is-on .dept__name').innerText()).trim()
  ok('树上高亮的是技术中心', activeTree === '技术中心', activeTree)

  /* 刷新部门 -> 真实重算 */
  await page.locator('.dept__head .ibtn').click()
  await wait(700)
  const t = await lastToast()
  ok('刷新部门回到真实总数', t.includes('共 10 位'), t)

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  await browser.close()
  console.log('DONE')
})().catch((e) => {
  console.error('DEPT FAILED', e)
  process.exit(1)
})
