const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

const CSV = [
  '姓名,部门,角色,手机号',
  '王五,技术中心 / IM 平台组,研发工程师,13800001111',
  '钱七,架构组,,13800002222',
  '孙八,产品与设计 / 产品组,设计师,13800003333',
  ',技术中心 / 架构组,测试,13800004444',
  '吴九,技术中心 / 架构组,测试,12345',
  '郑十,技术中心 / 架构组,测试,13899992201',
  '王十一,火星中心,测试,13800005555',
  '冯十二,技术中心 / 架构组,测试,13800002222',
].join('\n')

;(async () => {
  console.log('START-USER-IMPORT')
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
  const upload = async (text, name = '导入名单.csv') => {
    await page.locator('.imp__file').setInputFiles({ name, mimeType: 'text/csv', buffer: Buffer.from(text, 'utf8') })
    await wait(500)
  }
  const rowOf = (i) => page.locator('.table--imp tbody tr').nth(i)

  await page.goto(BASE + '/users', { waitUntil: 'networkidle' })
  await wait(600)

  /* 1. 打开导入抽屉，先下载模板 */
  await page.locator('.pg-head__act .btn--ghost').click()
  await wait(400)
  ok('导入抽屉打开', await page.locator('.dr__panel').isVisible(), await page.locator('.dr__head h3').innerText())
  ok('未选文件时是空态', (await page.locator('.empty--imp p').innerText()).includes('选一个 CSV 文件'))
  ok('空态时导入按钮禁用', await page.locator('.dr__foot .btn--primary').isDisabled())

  const dl = page.waitForEvent('download', { timeout: 8000 })
  await page.locator('.imp__bar .btn--ghost').click()
  const file = await dl
  ok('下载模板有文件', file.suggestedFilename() === '用户导入模板.csv', file.suggestedFilename())

  /* 2. 选一个混合文件，逐行校验 */
  await upload(CSV)
  ok('文件名显示出来', (await page.locator('.imp__name').innerText()).trim() === '导入名单.csv', await page.locator('.imp__name').innerText())
  ok('预览行数正确', (await page.locator('.table--imp tbody tr').count()) === 8, String(await page.locator('.table--imp tbody tr').count()))
  ok('统计正确', (await page.locator('.imp__sum').innerText()).trim() === '3 条可导入 · 5 条待修正', await page.locator('.imp__sum').innerText())
  ok('导入按钮只剩有效条数', (await page.locator('.dr__foot .btn--primary').innerText()).trim() === '导入 3 条', await page.locator('.dr__foot .btn--primary').innerText())
  ok('错误行标红', (await page.locator('.table--imp tbody tr.is-bad').count()) === 5, String(await page.locator('.table--imp tbody tr.is-bad').count()))

  const reasons = (await page.locator('.imp__err').allInnerTexts()).map((t) => t.trim())
  ok('缺姓名被标出', reasons.includes('缺姓名'), reasons.join(' / '))
  ok('手机号格式被标出', reasons.includes('手机号格式不对'), reasons.join(' / '))
  ok('与现有手机号重复被标出', reasons.includes('手机号已存在'), reasons.join(' / '))
  ok('部门不存在被标出', reasons.includes('部门不存在'), reasons.join(' / '))
  ok('文件内手机号重复被标出', reasons.includes('文件里手机号重复'), reasons.join(' / '))

  /* 3. 只写组名也认，空角色给默认值 */
  ok('只写组名能补全路径', (await rowOf(1).locator('td').nth(2).innerText()).trim() === '技术中心 / 架构组', await rowOf(1).locator('td').nth(2).innerText())
  ok('空角色默认普通成员', (await rowOf(1).locator('td').nth(3).innerText()).trim() === '普通成员', await rowOf(1).locator('td').nth(3).innerText())
  ok('有效行显示可导入', (await rowOf(0).locator('.status').innerText()).trim() === '可导入')
  await page.screenshot({ path: SHOTS + '/user-import.png' })

  /* 4. 导入 */
  await page.locator('.dr__foot .btn--primary').click()
  await wait(900)
  ok('导入后有提示', (await lastToast()).includes('已导入 3 个用户'), await lastToast())
  ok('导入后抽屉关闭', (await page.locator('.dr__panel').count()) === 0)
  const names = (await page.locator('.usr__name').allInnerTexts()).map((t) => t.trim())
  ok('新用户进了列表', names.slice(0, 3).join(' / ') === '孙八 / 钱七 / 王五', names.slice(0, 4).join(' / '))
  ok('部门列存的是全路径', (await page.locator('.usr__name', { hasText: '钱七' }).locator('xpath=ancestor::tr').locator('td').nth(2).innerText()).trim() === '技术中心 / 架构组')
  const wangwu = page.locator('tr', { has: page.locator('.usr__name', { hasText: '王五' }) })
  ok('新用户状态是待激活', (await wangwu.locator('.status').innerText()).trim() === '待激活', await wangwu.locator('.status').innerText())
  ok('新用户手机号不脱敏（刚录入）', (await wangwu.locator('td').nth(4).innerText()).trim() === '13800001111', await wangwu.locator('td').nth(4).innerText())

  /* 5. 全是错的就导不了 */
  await page.locator('.pg-head__act .btn--ghost').click()
  await wait(400)
  await upload('姓名,部门,角色,手机号\n,火星中心,测试,123\n')
  ok('全错时按钮禁用', await page.locator('.dr__foot .btn--primary').isDisabled())
  ok('全错时统计为 0', (await page.locator('.imp__sum').innerText()).trim() === '0 条可导入 · 1 条待修正', await page.locator('.imp__sum').innerText())
  ok('全错时没有可导入标记', (await page.locator('.imp__bar ~ .table--imp .status').count()) === 0)

  /* 6. 没有表头也按数据处理 */
  await upload('赵六,技术中心 / 架构组,测试,13800009999\n')
  ok('无表头文件照常解析', (await page.locator('.table--imp tbody tr').count()) === 1, String(await page.locator('.table--imp tbody tr').count()))
  ok('无表头文件行数可导入', (await page.locator('.dr__foot .btn--primary').innerText()).trim() === '导入 1 条', await page.locator('.dr__foot .btn--primary').innerText())

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
