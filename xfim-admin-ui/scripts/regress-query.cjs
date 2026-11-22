const { chromium } = require('playwright')
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
let pass = 0
let fail = 0
function ok(name, cond, extra = '') {
  if (cond) {
    pass++
    console.log('ok   ' + name)
  } else {
    fail++
    console.log('FAIL ' + name + ' ' + extra)
  }
}
const q = (page, k) => {
  const u = new URL(page.url())
  return u.searchParams.get(k)
}

;(async () => {
  const b = await chromium.launch({ channel: 'chrome' })
  const page = await b.newPage({ viewport: { width: 1440, height: 900 } })
  const errs = []
  page.on('console', (m) => m.type() === 'error' && errs.push(m.text()))
  page.on('pageerror', (e) => errs.push(String(e)))

  // 1 带参进入：控件回填 + 列表已过滤
  await page.goto(BASE + '/messages?q=私卡&type=text', { waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  ok('搜索框回填 q', (await page.locator('.search input').inputValue()) === '私卡')
  ok('类型页签选中文本', (await page.locator('.tabs button.is-on').innerText()).includes('文本'))
  const rows = await page.locator('table tbody tr').count()
  ok('列表只剩 1 条命中', rows === 1, 'rows=' + rows)

  // 2 输入关键词 -> URL 出现 q
  await page.locator('.search input').fill('预算')
  await page.waitForTimeout(320)
  ok('输入后 URL 带 q', q(page, 'q') === '预算', page.url())

  // 3 刷新后筛选还在
  await page.reload({ waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  ok('刷新后关键词保留', (await page.locator('.search input').inputValue()) === '预算')
  ok('刷新后类型保留', q(page, 'type') === 'text', page.url())

  // 4 点状态 chip -> URL 带 status
  await page.locator('.chips button', { hasText: '命中风险' }).click()
  await page.waitForTimeout(320)
  ok('状态写入 URL', q(page, 'status') === 'risk', page.url())

  // 5 重置（全部）后 URL 参数清除
  await page.locator('.tabs button').first().click() // 全部
  await page.locator('.chips button').first().click() // 全部状态
  await page.locator('.search input').fill('')
  await page.waitForTimeout(360)
  ok('重置后 q 消失', q(page, 'q') === null, page.url())
  ok('重置后 type 消失', q(page, 'type') === null, page.url())
  ok('重置后 status 消失', q(page, 'status') === null, page.url())

  // 6 外部带参跳转：从会话管理跳到消息审计
  await page.goto(BASE + '/conversations', { waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  await page.locator('.toolbar .search input').fill('预算')
  await page.waitForTimeout(320)
  ok('会话页关键词入 URL', q(page, 'q') === '预算', page.url())
  await page.goto(BASE + '/messages?q=' + encodeURIComponent('预算'), { waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  ok('跨页带参仍生效', (await page.locator('.search input').inputValue()) === '预算')

  // 7 角色页 scope 筛选
  await page.goto(BASE + '/roles', { waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  await page.locator('.toolbar .search input').fill('')
  await page.getByRole('button', { name: '本部门', exact: true }).click()
  await page.waitForTimeout(320)
  ok('角色页范围写入 URL', q(page, 'scope') === 'dept', page.url())

  // 8 刷新角色页筛选保留
  await page.reload({ waitUntil: 'networkidle' })
  await page.waitForSelector('table tbody tr')
  const on = await page.locator('.chips button.is-on, .toolbar button.is-on').allInnerTexts()
  ok('角色页刷新后范围选中', on.join(',').includes('本部门'), on.join(','))

  // 9 地址栏手改 -> 控件跟随
  await page.goto(BASE + '/users?dept=D2&status=off', { waitUntil: 'networkidle' })
  await page.waitForTimeout(300)
  const url = page.url()
  ok('用户页带 dept/status 进入', url.includes('dept=D2') && url.includes('status=off'), url)

  ok('控制台无报错', errs.length === 0, errs.slice(0, 4).join(' | '))
  await b.close()
  console.log('\n合计 ' + (pass + fail) + ' 项：通过 ' + pass + '，失败 ' + fail)
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.log('ERR ' + e.message)
  process.exit(2)
})
