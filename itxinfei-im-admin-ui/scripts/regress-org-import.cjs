const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

/** 8 行混合：2 行正常、1 行带负责人、1 行挂新建部门、4 行各类错误 */
const CSV = [
  '部门名称,上级部门,负责人',
  '智能硬件部,技术中心,郭启',
  '硬件测试组,技术中心 / 智能硬件部,',
  ',技术中心,', // 缺名称
  '这个部门名字实在太长了超过二十个字符限制了吧,技术中心,', // 超长
  '架构组,不存在中心,', // 上级不存在
  '架构组,技术中心,', // 同级重名
  '新产品组,技术中心,张三', // 负责人不在通讯录
  '运营支持组,运营中心,',
].join('\n')

;(async () => {
  console.log('START-ORG-IMPORT')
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
  const rows = () => page.locator('.table--imp tbody tr')

  await page.goto(BASE + '/org', { waitUntil: 'networkidle' })
  await wait(900)

  const deptBefore = Number((await page.locator('.stats .mini__val').first().innerText()).replace(/\D/g, ''))
  ok('部门总数基线', deptBefore > 0, String(deptBefore))

  /* 1. 打开抽屉 */
  await page.locator('.pg-head__act .btn', { hasText: '批量导入' }).click()
  await wait(600)
  ok('导入抽屉打开', await page.locator('.dr__panel').isVisible())
  ok('抽屉标题是批量导入部门', (await page.locator('.dr__head h3').innerText()).trim() === '批量导入部门')
  ok('空态时导入按钮禁用', await page.locator('.dr__foot .btn--primary').isDisabled())
  ok('空态提示存在', (await page.locator('.empty--imp p').innerText()).includes('逐行先校验'))

  /* 2. 选文件：8 行全部列出并逐行判定 */
  await page.locator('.imp__file').setInputFiles({ name: '部门清单.csv', mimeType: 'text/csv', buffer: Buffer.from(CSV, 'utf8') })
  await wait(700)
  ok('预览 8 行', (await rows().count()) === 8, String(await rows().count()))
  ok('汇总写明 3 可导入 5 待修正', (await page.locator('.imp__sum').innerText()).replace(/\s/g, '') === '3条可导入·5条待修正', await page.locator('.imp__sum').innerText())

  const erTexts = (await page.locator('.imp__err').allInnerTexts()).map((s) => s.trim())
  ok('缺名称被标', erTexts.includes('缺部门名称'), erTexts.join(' / '))
  ok('超长被标', erTexts.includes('名称超过 20 字'))
  ok('上级不存在被标', erTexts.includes('上级部门不存在'))
  ok('同级重名被标', erTexts.includes('同级已有同名部门'))
  ok('负责人不在通讯录被标', erTexts.includes('负责人不在通讯录'))
  ok('标红行是 5 行', (await page.locator('.table--imp tbody tr.is-bad').count()) === 5, String(await page.locator('.table--imp tbody tr.is-bad').count()))

  /* 3. 第二行能挂到本文件第一行新建的部门上（校验阶段就解析出来） */
  const row2Parent = (await rows().nth(1).locator('td').nth(2).innerText()).trim()
  ok('挂新建部门的行上级显示全路径', row2Parent.includes('智能硬件部'), row2Parent)

  /* 4. 模板能下载 */
  const dl = page.waitForEvent('download', { timeout: 8000 })
  await page.locator('.imp__bar .btn', { hasText: '下载模板' }).click()
  const file = await dl
  ok('模板文件名对', file.suggestedFilename() === '部门导入模板.csv', file.suggestedFilename())

  await page.screenshot({ path: SHOTS + '/org-import.png' })

  /* 5. 导入 */
  await page.locator('.dr__foot .btn--primary').click()
  await wait(400)
  ok('导入中按钮转文案', (await page.locator('.dr__foot .btn--primary').innerText()).includes('导入中'), await page.locator('.dr__foot .btn--primary').innerText())
  await wait(1000)
  ok('导入提示条数对', (await lastToast()).includes('已导入 3 个部门'), await lastToast())
  ok('导入完抽屉关闭', (await page.locator('.dr__panel').count()) === 0)

  /* 6. 树里真的多了 3 个，且父子关系正确 */
  await page.locator('.tree__search input').fill('智能硬件部')
  await wait(500)
  const hitRows = (await page.locator('.tnodes .trow').allInnerTexts()).map((s) => s.replace(/\s+/g, ' ').trim())
  ok('搜到智能硬件部', hitRows.some((s) => s.includes('智能硬件部')), hitRows.join(' | '))
  await page.locator('.tree__search input').fill('')
  await wait(400)

  ok('部门总数 20 → 23', Number((await page.locator('.stats .mini__val').first().innerText()).replace(/\D/g, '')) === 20 + 3, await page.locator('.stats .mini__val').first().innerText())

  /* 7. 新部门能被选中并看到空态成员 */
  await page.locator('.tnodes .trow', { hasText: '运营支持组' }).first().click()
  await wait(700)
  ok('新部门详情标题正确', (await page.locator('.dhead h2').innerText()).trim() === '运营支持组', await page.locator('.dhead h2').innerText())
  ok('新部门成员是空态', (await page.locator('.main .empty p').first().innerText()).includes('还没有成员'), await page.locator('.main .empty p').first().innerText())
  await page.screenshot({ path: SHOTS + '/org-imported.png' })

  await page.locator('.pg-head__act .btn', { hasText: '批量导入' }).click()
  await wait(500)
  await page.locator('.imp__file').setInputFiles({ name: '部门清单.csv', mimeType: 'text/csv', buffer: Buffer.from(CSV, 'utf8') })
  await wait(600)
  ok('再导一次：三个已建部门都判重名', (await page.locator('.table--imp tbody tr.is-bad').count()) === 8, String(await page.locator('.table--imp tbody tr.is-bad').count()))
  await page.keyboard.press('Escape')
  await wait(400)

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
