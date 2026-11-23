const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

/** 造一个指定大小的二进制文件，内容无所谓，大小真实 */
const bytes = (kb) => Buffer.alloc(kb * 1024, 0x41)

;(async () => {
  console.log('START-FILE-UPLOAD')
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
  const rows = () => page.locator('.table tbody tr')
  const docTab = () => page.locator('.tabs button', { hasText: '文档' })

  await page.goto(BASE + '/files', { waitUntil: 'networkidle' })
  await wait(900)

  const docCount0 = Number((await docTab().innerText()).replace(/\D/g, ''))
  ok('文档类型计数初始值', Number.isFinite(docCount0), String(docCount0))

  /* 1. 打开上传抽屉 */
  await page.locator('.pg-head__act .btn', { hasText: '上传文件' }).click()
  await wait(600)
  ok('上传抽屉打开', await page.locator('.dr__panel').isVisible())
  ok('抽屉标题是上传文件', (await page.locator('.dr__panel .dr__head h3').innerText()).trim() === '上传文件')
  ok('投放区写着 200 MB 上限', (await page.locator('.updrop span').innerText()).includes('200 MB'))
  ok('没选文件时按钮禁用', await page.locator('.dr__foot .btn--primary').isDisabled())

  /* 2. 选一个 2.5 MB 的 docx */
  await page.locator('.up__input').setInputFiles({ name: '年度汇报 V2.docx', mimeType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', buffer: bytes(2560) })
  await wait(400)
  ok('选完文件显示文件名', (await page.locator('.upfile__t b').innerText()).trim() === '年度汇报 V2.docx', await page.locator('.upfile__t b').innerText())
  const meta = (await page.locator('.upfile__t span').innerText()).trim()
  ok('大小按真实字节算', meta.includes('2.5 MB'), meta)
  ok('类型按扩展名归类', meta.includes('文档'), meta)
  ok('选完文件后按钮可用', await page.locator('.dr__foot .btn--primary').isEnabled())

  /* 3. 重选会替换文件 */
  await page.locator('.up__input').setInputFiles({ name: '会议纪要.md', mimeType: 'text/markdown', buffer: bytes(30) })
  await wait(300)
  ok('重选替换成新文件', (await page.locator('.upfile__t b').innerText()).trim() === '会议纪要.md')

  /* 4. 存到群组空间但不选群，要拦住 */
  await page.locator('.up__fm .sel .field').first().selectOption('group')
  await wait(300)
  ok('选群组空间后出现群下拉', (await page.locator('.up__fm').count()) === 2, String(await page.locator('.up__fm').count()))
  await page.locator('.dr__foot .btn--primary').click()
  await wait(400)
  ok('没选群就上传会被拦', (await lastToast()).includes('先选一个群'), await lastToast())
  ok('拦住后抽屉还开着', await page.locator('.dr__panel').isVisible())

  /* 5. 选群、上传 */
  const groupName = (await page.locator('.up__fm').nth(1).locator('.sel .field option').nth(1).innerText()).trim()
  await page.locator('.up__fm').nth(1).locator('.sel .field').selectOption({ index: 1 })
  await wait(200)
  await page.locator('.dr__foot .btn--primary').click()
  await wait(300)
  ok('上传中按钮变文案', (await page.locator('.dr__foot .btn--primary').innerText()).includes('上传中'), await page.locator('.dr__foot .btn--primary').innerText())
  await wait(1200)
  ok('上传成功有提示', (await lastToast()).includes('已上传「会议纪要.md」'), await lastToast())
  ok('上传完抽屉关闭', (await page.locator('.dr__panel').count()) === 0)
  ok('列表首行是刚上传的文件', (await rows().first().locator('.fname').innerText()).includes('会议纪要.md'), await rows().first().locator('.fname').innerText())
  const firstWhere = (await rows().first().locator('td').nth(2).innerText()).trim()
  ok('所属位置是选中的群', firstWhere === `群 · ${groupName}`, firstWhere)
  const firstSize = (await rows().first().locator('td').nth(4).innerText()).trim()
  ok('列表里大小是 30 KB', firstSize === '30 KB', firstSize)
  ok('文件 ID 是当天编号', /^F-\d{8}-\d{3}$/.test((await rows().first().locator('td').first().innerText()).trim()), await rows().first().locator('td').first().innerText())

  /* 6. 上传后类型计数跟着变（md 算文档） */
  const docCount1 = Number((await docTab().innerText()).replace(/\D/g, ''))
  ok('文档类型计数 +1', docCount1 === docCount0 + 1, `${docCount0} → ${docCount1}`)

  /* 7. 个人空间 + 图片 */
  await page.locator('.pg-head__act .btn', { hasText: '上传文件' }).click()
  await wait(500)
  await page.locator('.up__input').setInputFiles({ name: '现场照片 01.png', mimeType: 'image/png', buffer: bytes(1800) })
  await wait(300)
  await page.locator('.dr__foot .btn--primary').click()
  await wait(1200)
  ok('第二单上传成功', (await lastToast()).includes('已上传「现场照片 01.png」'), await lastToast())
  ok('个人空间写对了', (await rows().first().locator('td').nth(2).innerText()).trim() === '个人空间', await rows().first().locator('td').nth(2).innerText())
  ok('图片归到图片类型', (await rows().first().locator('.fname').innerText()).length > 0 && (await rows().first().locator('.fic').getAttribute('class')).includes('is-img'), await rows().first().locator('.fic').getAttribute('class'))

  /* 8. 空文件不接受 */
  await page.locator('.pg-head__act .btn', { hasText: '上传文件' }).click()
  await wait(500)
  await page.locator('.up__input').setInputFiles({ name: '空的.txt', mimeType: 'text/plain', buffer: Buffer.alloc(0) })
  await wait(300)
  await page.locator('.dr__foot .btn--primary').click()
  await wait(600)
  ok('空文件被拦', (await lastToast()).includes('空文件'), await lastToast())
  await page.locator('.dr__foot .btn--ghost').click()
  await wait(400)

  /* 9. 详情抽屉里能看到新文件的真实信息 */
  await rows().first().locator('.linkbtn', { hasText: '详情' }).click()
  await wait(700)
  const kv = (await page.locator('.kv li').allInnerTexts()).map((s) => s.replace(/\s+/g, ' ').trim())
  const kvOwn = kv.find((s) => s.startsWith('所属'))
  ok('详情里所属是个人空间', kvOwn === '所属 个人空间', kvOwn)
  const kvPath = kv.find((s) => s.startsWith('存储路径'))
  ok('详情里有真实存储路径', kvPath === '存储路径 /user/U0001/files/', kvPath)
  await page.keyboard.press('Escape')
  await wait(400)

  await page.screenshot({ path: SHOTS + '/file-upload.png' })

  ok('无 console error', errs.length === 0, errs[0] || '')
  console.log(`合计 ${pass + fail} 项：通过 ${pass}，失败 ${fail}`)
  await browser.close()
  process.exit(fail ? 1 : 0)
})().catch((e) => {
  console.error('ERROR', e)
  process.exit(1)
})
