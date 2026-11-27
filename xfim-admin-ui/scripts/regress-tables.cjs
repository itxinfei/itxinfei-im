const { chromium } = require('playwright')
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')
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

// path, 是否分页, 截图名, 首排序列是否为数字
const PAGES = [
  ['/conversations', true, 'tbl-conversations', 'num'],
  ['/ding', true, 'tbl-ding', null],
  ['/files', true, 'tbl-files', 'mb'],
  ['/groups', true, 'tbl-groups', 'num'],
  ['/logs', true, 'tbl-logs', null],
  ['/mail', true, 'tbl-mail', null],
  ['/online', true, 'tbl-online', null],
  ['/roles', true, 'tbl-roles', 'num'],
  ['/users', false, 'tbl-users', null],
  ['/org', false, 'tbl-org', null],
]
const num = (s) => parseFloat(String(s).replace(/[^\d.]/g, ''))
const mb = (s) => {
  const n = parseFloat(String(s))
  if (/gb/i.test(s)) return n * 1024
  if (/kb/i.test(s)) return n / 1024
  return n
}
const strip = (s) => s.replace(/[↕↑↓]/g, '').trim()

;(async () => {
  const b = await chromium.launch({ channel: 'chrome' })
  const page = await b.newPage({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  const errs = []
  page.on('console', (m) => m.type() === 'error' && errs.push(m.text()))
  page.on('pageerror', (e) => errs.push(String(e)))

  for (const [path, paged, shot, numeric] of PAGES) {
    const tag = path.slice(1)
    await page.goto(BASE + path, { waitUntil: 'networkidle' })
    await page.waitForSelector('table tbody tr', { timeout: 5000 })
    await page.waitForTimeout(180)

    // .clip 是给普通元素做单行省略的，落到 td 上若仍是 block，会把同行单元格竖叠、行高翻倍。
    const clip = page.locator('table tbody td.clip').first()
    if (await clip.count()) {
      const cell = await clip.evaluate((el) => ({
        display: getComputedStyle(el).display,
        rowHeight: Math.round(el.parentElement.getBoundingClientRect().height),
      }))
      ok(tag + ' .clip 单元格保持 table-cell', cell.display === 'table-cell', cell.display)
      ok(tag + ' 表格行高未被 .clip 撑开', cell.rowHeight <= 80, 'row=' + cell.rowHeight)
    }

    ok(tag + ' 有排序表头', (await page.locator('th.th--sort').count()) >= 1)
    if (!(await page.locator('th.th--sort').count())) continue

    const th = page.locator('th.th--sort').first()
    const label = strip(await th.innerText())
    const idx = await page
      .locator('thead th')
      .evaluateAll((els, l) => els.findIndex((e) => e.textContent.replace(/[↕↑↓]/g, '').trim() === l) + 1, label)
    ok(tag + ' 定位列「' + label + '」', idx > 0, 'idx=' + idx)

    const txt = async () => (await page.locator(`table tbody tr td:nth-child(${idx})`).allInnerTexts()).map((s) => s.trim())
    await th.click()
    await page.waitForTimeout(220)
    const desc = await txt()
    await th.click()
    await page.waitForTimeout(220)
    const asc = await txt()
    ok(tag + ' 两次点击方向相反', desc.join('|') !== asc.join('|'), desc.join('|').slice(0, 40))

    if (numeric) {
      const pick = numeric === 'mb' ? mb : num
      const d = desc.map(pick)
      const a = asc.map(pick)
      ok(tag + ' 降序单调递减', d.every((v, i) => i === 0 || d[i - 1] >= v), d.join(','))
      ok(tag + ' 升序单调递增', a.every((v, i) => i === 0 || a[i - 1] <= v), a.join(','))
    }

    if (paged) {
      ok(tag + ' 有每页条数下拉', (await page.locator('.pg-size').count()) === 1)
      const totalTxt = await page.locator('.pager .muted').first().innerText()
      const total = parseInt(totalTxt.replace(/[^\d]/g, ''), 10)
      const rows = await page.locator('table tbody tr').count()
      ok(tag + ' 默认每页 10 条（不足则全显）', rows === Math.min(10, total), 'rows=' + rows + ' total=' + total)
      const opt = await page.locator('.pg-size option').allInnerTexts()
      ok(tag + ' 档位 10/20/50', opt.length === 3, opt.join(','))
      await page.locator('.pg-size').selectOption('20')
      await page.waitForTimeout(260)
      const rows20 = await page.locator('table tbody tr').count()
      ok(tag + ' 切 20 条/页行数变多或持平', rows20 === Math.min(20, total), 'rows=' + rows20)
    }

    await page.screenshot({ path: `${SHOTS}/${shot}.png` })
  }

  ok('控制台无报错', errs.length === 0, errs.slice(0, 5).join(' | '))
  await b.close()
  console.log('\n合计 ' + (pass + fail) + ' 项：通过 ' + pass + '，失败 ' + fail)
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.log('ERR ' + e.message)
  process.exit(2)
})
