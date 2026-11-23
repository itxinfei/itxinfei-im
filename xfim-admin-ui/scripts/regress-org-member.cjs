const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

;(async () => {
  console.log('START-ORG-MEMBER')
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
  const memCount = async () => page.locator('.table tbody .mem__txt').count()
  const memName = async (i) =>
    (await page.locator('.table tbody tr').nth(i).locator('.mem__txt b').innerText()).replace('主管', '').trim()
  const memPosts = async () =>
    (await page.locator('.table tbody td:nth-child(2)').allInnerTexts()).map((t) => t.trim())
  const head = async () => (await page.locator('.dmeta b').innerText()).trim()
  const treeRow = async (name) => {
    await page.locator('.tnodes .trow', { hasText: name }).first().click()
    await wait(500)
  }
  const openMem = async (i) => {
    await page.locator('.table tbody tr').nth(i).click()
    await wait(400)
  }
  const esc = async () => {
    await page.keyboard.press('Escape')
    await wait(350)
  }
  const lastToast = async () => {
    const t = await page.locator('.ts__item .ts__text').last().innerText()
    return t.trim()
  }
  const goto = async (path) => {
    await page.goto(BASE + path, { waitUntil: 'networkidle' })
    await wait(600)
  }

  await goto('/org')

  /* 1. 成员表来自接口，不再由页面自己造 */
  let n = await memCount()
  ok('技术中心成员数来自接口', n === 12, String(n))
  let posts = await memPosts()
  ok('第一行是部门负责人', posts[0] === '部门负责人', posts[0])
  ok('负责人与部门头一致', (await memName(0)) === (await head()), `${await memName(0)} / ${await head()}`)

  /* 2. 负责人抽屉里岗位锁定 */
  await openMem(0)
  ok('成员抽屉打开', await page.locator('.dr__panel').isVisible(), await page.locator('.dr__head h3').innerText())
  const selVal = await page.locator('.post-row select').inputValue()
  ok('负责人岗位被读出来', selVal === '部门负责人', selVal)
  ok('负责人保存按钮禁用', await page.locator('.post-row .btn--primary').isDisabled())
  await esc()

  /* 3. 改岗位：走接口，表格立刻变 */
  const n1 = await memName(1)
  await openMem(1)
  await page.locator('.post-row select').selectOption('技术专家')
  await wait(200)
  await page.locator('.post-row .btn--primary').click()
  await wait(700)
  ok('改岗位有提示', (await lastToast()).includes(`${n1} 的岗位已更新为「技术专家」`), await lastToast())
  posts = await memPosts()
  ok('表格岗位同步', posts[1] === '技术专家', posts[1])
  await esc()

  /* 4. 换部门再回来，改动还在（说明不是每次重新造数据） */
  await treeRow('架构组')
  n = await memCount()
  ok('换部门后成员重算', n >= 5 && n !== 12, String(n))
  await treeRow('技术中心')
  n = await memCount()
  posts = await memPosts()
  ok('回技术中心成员数复原', n === 12, String(n))
  ok('岗位改动保留', posts[1] === '技术专家', posts[1])

  /* 5. 站内跳走再回来，改动仍在（mock 存在内存，不是页面本地） */
  await page.locator('.nav__item[href="/users"]').click()
  await wait(600)
  await page.locator('.nav__item[href="/org"]').click()
  await wait(700)
  posts = await memPosts()
  ok('跨页面返回后岗位仍保留', posts[1] === '技术专家', posts[1])

  /* 6. 负责人不能直接改岗位 */
  await openMem(0)
  await page.locator('.post-row select').selectOption('工程师')
  await wait(200)
  ok('选新岗位后保存按钮可用', !(await page.locator('.post-row .btn--primary').isDisabled()))
  await page.locator('.post-row .btn--primary').click()
  await wait(700)
  ok('负责人改岗位被拒', (await lastToast()).includes('部门负责人不能直接改岗位'), await lastToast())
  await esc()
  posts = await memPosts()
  ok('被拒后岗位没变', posts[0] === '部门负责人', posts[0])

  /* 7. 设为主管：树头和成员岗位一起变 */
  const prevHead = await head()
  const n2 = await memName(2)
  await openMem(2)
  await page.locator('.dr__foot .btn--primary').click()
  await wait(800)
  ok('设主管有提示', (await lastToast()).includes(`${n2} 已设为「技术中心」负责人`), await lastToast())
  ok('部门负责人换人', (await head()) === n2, `${prevHead} → ${await head()}`)
  await esc()
  posts = await memPosts()
  ok('新负责人的岗位变了', posts[2] === '部门负责人', posts[2])
  ok('部门里只有一个部门负责人', posts.filter((p) => p === '部门负责人').length === 1, posts.join(' / '))
  ok('原负责人不再是负责人', posts[0] !== '部门负责人', posts[0])

  /* 8. 换到别的部门，人数与成员都按部门算 */
  await treeRow('移动端组')
  n = await memCount()
  ok('移动端组成员数按编制算', n === 7, String(n))
  await treeRow('技术中心')

  /* 9. 空部门成员是空态，不造假人 */
  await page.locator('.dhead__act .btn--primary').click()
  await wait(350)
  await page.locator('.dr__body input').first().fill('成员空态组')
  await page.locator('.dr__foot .btn--primary').click()
  await wait(800)
  ok('新部门成员数为 0', (await memCount()) === 0, String(await memCount()))
  const empty = (await page.locator('.table tbody .empty p').innerText()).trim()
  ok('新部门显示空态', empty === '该部门还没有成员，等待成员调入', empty)
  ok('成员页签计数为 0', (await page.locator('.tabs__n').first().innerText()).trim() === '0', await page.locator('.tabs__n').first().innerText())

  await page.screenshot({ path: SHOTS + '/org-member.png' })

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
