/**
 * 系统配置页回归：分组导航、脏标记、校验拦截、保存下发、放弃更改。
 * 依赖 mock（VITE_USE_MOCK 默认 true）。
 */
const { chromium } = require('playwright')

const BASE = process.env.BASE || 'http://127.0.0.1:5180'

;(async () => {
  console.log('START-CONFIG')
  const browser = await chromium.launch({ channel: 'chrome' })
  const page = await browser.newPage({ viewport: { width: 1440, height: 960 } })
  const errs = []
  page.on('console', (m) => {
    if (m.type() === 'error') errs.push(m.text())
  })
  page.on('pageerror', (e) => errs.push(String(e)))
  const ok = (n, pass, v) => console.log(`${pass ? 'PASS' : 'FAIL'} ${n}${v !== undefined ? ' — ' + v : ''}`)

  await page.goto(BASE + '/config', { waitUntil: 'networkidle' })
  await page.waitForTimeout(600)

  ok('页头标题为系统配置', (await page.locator('.pg-head h1').innerText()).trim() === '系统配置')
  ok('七个配置分组齐全', (await page.locator('.cfg__nav .nav').count()) === 7, await page.locator('.cfg__nav .nav').count())
  ok('默认落在安全策略', (await page.locator('.panel h2').first().innerText()).trim() === '安全策略')
  ok('初始无未保存改动', (await page.locator('.savebar').count()) === 0)

  // 改密码复杂度 -> 出现脏标记与底部保存条
  await page.locator('.panel .tabs button').filter({ hasText: '简单' }).first().click()
  await page.waitForTimeout(150)
  ok('改动后出现保存条', (await page.locator('.savebar').isVisible()) === true)
  ok('导航出现脏点', (await page.locator('.nav__dot').count()) === 1, await page.locator('.nav__dot').count())
  ok('页头按钮显示 1 个分组', (await page.locator('.pg-head__act .btn--primary').innerText()).includes('（1）'))

  // 放弃更改走二次确认
  await page.locator('.pg-head__act .btn--ghost').click()
  await page.waitForTimeout(250)
  ok('弹出放弃确认', (await page.locator('.dlg').isVisible()) === true)
  await page.locator('.dlg__act button').filter({ hasText: '放弃更改' }).click()
  await page.waitForTimeout(250)
  ok('确认后保存条消失', (await page.locator('.savebar').count()) === 0)

  // 公告：发布但清空标题 -> 校验拦截
  await page.locator('.cfg__nav .nav').filter({ hasText: '系统公告' }).click()
  await page.waitForTimeout(200)
  await page.locator('.panel:visible button[role=switch]').last().click()
  await page.locator('input[placeholder^="例如"]').fill('')
  await page.waitForTimeout(200)
  ok('校验条文案正确', (await page.locator('.errbar b').innerText()).includes('1 项需要修正'))
  ok('缺标题时保存禁用', (await page.locator('.pg-head__act .btn--primary').isDisabled()) === true)

  // 补齐后保存
  await page.locator('input[placeholder^="例如"]').fill('系统配置回归公告')
  await page.waitForTimeout(150)
  ok('补齐后保存可用', (await page.locator('.pg-head__act .btn--primary').isDisabled()) === false)
  await page.locator('.pg-head__act .btn--primary').click()
  await page.waitForTimeout(700)
  ok('保存成功提示出现', (await page.getByText('配置已保存并下发全部端').count()) > 0)
  ok('保存后保存条消失', (await page.locator('.savebar').count()) === 0)

  const ver = (await page.locator('.meta__item b').first().innerText()).trim()
  ok('保存后版本号递增到 v2.8', ver === 'v2.8', ver)

  // 切到文件页确认独立表单渲染
  await page.locator('.cfg__nav .nav').filter({ hasText: '文件与存储' }).click()
  await page.waitForTimeout(200)
  ok('文件页单文件上限存在', (await page.locator('.panel:visible input[type=number]').count()) >= 3)

  ok('无控制台报错', errs.length === 0, errs.slice(0, 2).join(' | '))
  console.log('DONE')
  await browser.close()
})().catch((e) => {
  console.log('ERR', e && e.message)
  process.exit(1)
})
