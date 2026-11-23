console.log('START-ACTS')
const { chromium } = require('playwright')

require('fs').mkdirSync(require('path').join(__dirname, 'shots'), { recursive: true })
const BASE = process.env.BASE || 'http://127.0.0.1:5180'
const SHOTS = process.env.SHOTS || require('path').join(__dirname, 'shots')

let pass = 0
const rows = []
function ok(name, cond, extra = '') {
  if (cond) {
    pass++
    rows.push(`PASS ${name}${extra ? ' — ' + extra : ''}`)
  } else rows.push(`FAIL ${name}${extra ? ' — ' + extra : ''}`)
  console.log(rows[rows.length - 1])
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

;(async () => {
  const browser = await chromium.launch({ channel: 'chrome' })
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 })
  await ctx.grantPermissions(['clipboard-read', 'clipboard-write'], { origin: BASE })
  const page = await ctx.newPage()
  const errs = []
  page.on('console', (m) => { if (m.type() === 'error') errs.push(m.text()) })
  page.on('download', async (d) => { await d.delete().catch(() => {}) })

  const lastDr = () => page.locator('.dr').last()
  const lastToast = async () => (await page.locator('.ts__item').last().innerText()).trim()

  /* ================= Groups：发布公告 ================= */
  await page.goto(BASE + '/groups', { waitUntil: 'networkidle' })
  await sleep(400)
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  const annBtnBefore = (await page.locator('.dr__body .linkbtn', { hasText: '全部' }).innerText()).trim()
  await page.locator('.dr__foot .btn--primary').click()
  await sleep(400)
  ok('发布公告抽屉打开', await page.locator('.pub').isVisible())
  await page.screenshot({ path: SHOTS + '/act-1-pub.png' })

  const swOn = await page.locator('.pub .sw').getAttribute('class')
  ok('DING 开关默认开', swOn.includes('is-on'), swOn)
  await page.locator('.pub .sw').click()
  ok('开关可关', !(await page.locator('.pub .sw').getAttribute('class')).includes('is-on'))

  await lastDr().locator('.dr__foot .btn--primary').click()
  await sleep(300)
  ok('空标题被拦', (await page.locator('.pub__err').innerText()).includes('标题至少 2 个字'))
  await page.locator('input.pub__in').fill('本周排期确认')
  await page.locator('.pub__ta').fill('太短')
  await lastDr().locator('.dr__foot .btn--primary').click()
  await sleep(300)
  ok('正文过短被拦', (await page.locator('.pub__err').innerText()).includes('还差'), await page.locator('.pub__err').innerText())

  await page.locator('.pub__ta').fill('请各组本周五前把 Q4 目标拆到人，逾期默认按上周排期执行。')
  await lastDr().locator('.dr__foot .btn--primary').click()
  await sleep(500)
  const pubToast = await lastToast()
  ok('发布成功提示', pubToast.includes('公告已发布'), pubToast)
  ok('发布后抽屉关闭', !(await page.locator('.pub').isVisible()))
  const annBtnAfter = (await page.locator('.dr__body .linkbtn', { hasText: '全部' }).innerText()).trim()
  const n1 = Number(annBtnBefore.replace(/\D/g, ''))
  const n2 = Number(annBtnAfter.replace(/\D/g, ''))
  ok('公告条数 +1', n2 === n1 + 1, `${annBtnBefore} → ${annBtnAfter}`)
  const firstAn = (await page.locator('.dr__body .an li').first().locator('b').innerText()).trim()
  ok('新公告排在最前', firstAn === '本周排期确认', firstAn)
  const firstRead = (await page.locator('.dr__body .an li').first().locator('.tag').innerText()).trim()
  ok('新公告已读 0', firstRead.startsWith('0/'), firstRead)

  /* ================= Groups：成员管理 ================= */
  await page.locator('.dr__foot .btn', { hasText: '成员管理' }).click()
  await sleep(450)
  const memRows0 = await lastDr().locator('.mlist li').count()
  ok('成员抽屉列出成员', memRows0 >= 6, `rows=${memRows0}`)
  await page.screenshot({ path: SHOTS + '/act-2-members.png' })

  const headRow = lastDr().locator('.mlist li').first()
  const headRole = (await headRow.locator('.tag').innerText()).trim()
  ok('首行是群主', headRole === '群主', headRole)
  ok('群主的移出按钮禁用', await headRow.locator('.linkbtn').isDisabled())

  const mem2 = (await lastDr().locator('.mlist li').nth(1).locator('b').first().innerText()).trim()
  await lastDr().locator('.mm .search input').fill(mem2)
  await sleep(250)
  const searchRows = await lastDr().locator('.mlist li').count()
  const searchHit = searchRows === 1 ? (await lastDr().locator('.mlist li b').first().innerText()).trim() : ''
  ok('成员搜索命中', searchHit === mem2 && mem2.length > 0, `rows=${searchRows} hit=${searchHit}`)
  await lastDr().locator('.mm .search input').fill('')

  await lastDr().locator('.chip', { hasText: '管理员' }).click()
  await sleep(250)
  ok('角色筛选管理员 1 人', (await lastDr().locator('.mlist li').count()) === 1)
  await lastDr().locator('.chip', { hasText: '全部' }).click()
  await sleep(200)

  const kvMembers = async () =>
    (await page.locator('.dr__body .kv li', { hasText: '成员数' }).first().locator('b').innerText()).trim()
  const mBefore = Number(await kvMembers())
  await lastDr().locator('.mlist li').nth(1).locator('.linkbtn', { hasText: '移出' }).click()
  await sleep(400)
  const rmToast = await lastToast()
  ok('移出成员有提示', rmToast.includes('移出群'), rmToast)
  ok('成员行数 -1', (await lastDr().locator('.mlist li').count()) === memRows0 - 1)
  ok('详情成员数 -1', Number(await kvMembers()) === mBefore - 1, `${mBefore} → ${await kvMembers()}`)

  await lastDr().locator('.mm__add').click()
  await sleep(400)
  ok('添加成员展开候选区', await lastDr().locator('.mpick').isVisible())
  await lastDr().locator('.mpick__list li').first().locator('.xcheck').click()
  await sleep(200)
  await lastDr().locator('.mpick__act .btn--primary').click()
  await sleep(400)
  const addToast = await lastToast()
  ok('添加成员有提示', addToast.includes('加进群'), addToast)
  ok('成员行数 +1', (await lastDr().locator('.mlist li').count()) === memRows0)
  ok('详情成员数回到原值', Number(await kvMembers()) === mBefore, `${mBefore} → ${await kvMembers()}`)

  /* ================= Ding：催办 / 撤回 / 复制 ================= */
  await page.goto(BASE + '/ding', { waitUntil: 'networkidle' })
  await sleep(400)
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  const nudge0 = (await page.locator('.dr__body .kv li', { hasText: '已催办' }).locator('b').innerText()).trim()
  ok('初始催办 0 次', nudge0 === '0 次', nudge0)

  await page.locator('.dr__foot .btn--primary').click()
  await sleep(350)
  const urgeToast = await lastToast()
  ok('催办有反馈', urgeToast.includes('第 1 次催办'), urgeToast)
  const nudge1 = (await page.locator('.dr__body .kv li', { hasText: '已催办' }).locator('b').innerText()).trim()
  ok('催办次数 +1', nudge1 === '1 次', nudge1)

  await page.locator('.dr__foot .btn--ghost.is-danger').click()
  await sleep(350)
  const dlgTitle = (await page.locator('.dlg__box h3').first().innerText()).trim()
  ok('撤回弹确认', dlgTitle.includes('撤回'), dlgTitle)
  await page.screenshot({ path: SHOTS + '/act-3-ding-revoke.png' })
  await page.locator('.dlg__act .btn--danger').click()
  await sleep(400)
  const st = (await page.locator('.dr__body .det__tags .status').innerText()).trim()
  ok('状态变已撤回', st === '已撤回', st)
  ok('撤回按钮已禁用', await page.locator('.dr__foot .btn--ghost.is-danger').isDisabled())
  ok('再次催办已禁用', await page.locator('.dr__foot .btn--primary').isDisabled())
  await page.screenshot({ path: SHOTS + '/act-4-ding-revoked.png' })

  await page.locator('.dr__foot .btn', { hasText: '复制 DING 内容' }).click()
  await sleep(350)
  const copyToast = await lastToast()
  ok('复制有反馈', copyToast.includes('复制') || copyToast.includes('剪贴板'), copyToast)
  const clip = await page.evaluate(() => navigator.clipboard.readText())
  ok('剪贴板拿到 DING 正文', clip.includes('生产库主从延迟告警') && clip.includes('P0'), clip.slice(0, 40))

  /* ================= Conversations：导出 / 进入管理 ================= */
  await page.goto(BASE + '/conversations', { waitUntil: 'networkidle' })
  await sleep(400)
  const convName = (await page.locator('.table tbody tr').first().locator('.conv__name').innerText()).trim()
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  await page.locator('.dr__foot .btn', { hasText: '导出记录' }).click()
  await sleep(350)
  const expToast = await lastToast()
  ok('会话导出有反馈', expToast.includes('已导出'), expToast)
  await page.locator('.dr__foot .btn--primary', { hasText: '进入管理' }).click()
  await page.waitForURL('**/messages?q=*', { timeout: 5000 }).catch(() => {})
  await sleep(500)
  const url = page.url()
  ok('进入管理跳到消息审计', url.includes('/messages?q='), url)
  const msgKw = await page.locator('.search input').first().inputValue()
  ok('搜索框带上会话名', msgKw === convName, `${msgKw} vs ${convName}`)
  const msgRows = await page.locator('.table tbody tr').count()
  ok('只显示该会话消息', msgRows > 0 && msgRows <= 4, `rows=${msgRows}`)
  await page.screenshot({ path: SHOTS + '/act-5-conv-jump.png' })

  /* ================= Messages：导出该条 ================= */
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  await page.locator('.dr__foot .btn--primary', { hasText: '导出该条' }).click()
  await sleep(350)
  const msgExp = await lastToast()
  ok('单条导出有反馈', msgExp.includes('已导出'), msgExp)

  /* ================= Files：分享链接 ================= */
  await page.goto(BASE + '/files', { waitUntil: 'networkidle' })
  await sleep(400)
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  await page.locator('.dr__foot .btn', { hasText: '生成分享链接' }).click()
  await sleep(400)
  const shareToast = await lastToast()
  ok('分享链接有反馈', shareToast.includes('分享链接') || shareToast.includes('剪贴板'), shareToast)
  const shareClip = await page.evaluate(() => navigator.clipboard.readText())
  const shareCode = shareClip.trim().split('/').pop()
  ok(
    '剪贴板是分享链接',
    shareClip.startsWith('https://') && shareClip.includes('/s/') && shareCode.length > 6 && shareToast.includes(shareCode),
    shareClip,
  )

  /* ================= Users：重置密码 ================= */
  await page.goto(BASE + '/users', { waitUntil: 'networkidle' })
  await sleep(400)
  const userName = (await page.locator('.table tbody tr').first().locator('.usr__name').innerText()).trim()
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '编辑' }).click()
  await sleep(400)
  await page.locator('.dr__foot .btn', { hasText: '重置密码' }).click()
  await sleep(350)
  const pwdTitle = (await page.locator('.dlg__box h3').first().innerText()).trim()
  ok('重置密码二次确认', pwdTitle.includes(userName), `${pwdTitle} / ${userName}`)
  await page.locator('.dlg__act .btn--primary').click()
  await sleep(400)
  const pwdToast = await lastToast()
  ok('重置链接发送提示', pwdToast.includes('重置链接已发给'), pwdToast)

  /* ================= Logs：查看该用户的操作 ================= */
  await page.goto(BASE + '/logs', { waitUntil: 'networkidle' })
  await sleep(400)
  const logRows0 = await page.locator('.table tbody tr').count()
  await page.locator('.table tbody tr').first().locator('.linkbtn', { hasText: '详情' }).click()
  await sleep(400)
  const who = (await page.locator('.dr__body .kv li', { hasText: '操作人' }).locator('b').innerText()).trim().split(' · ')[0]
  await page.locator('.dr__foot .btn', { hasText: '查看该用户的操作' }).click()
  await sleep(500)
  const logKw = await page.locator('.search input').first().inputValue()
  ok('搜索框填成该用户', logKw === who, `${logKw} vs ${who}`)
  const logRows1 = await page.locator('.table tbody tr').count()
  ok('列表已按该用户收敛', logRows1 <= logRows0, `${logRows0} → ${logRows1}`)
  ok('抽屉已关闭', (await page.locator('.dr').count()) === 0)

  ok('无控制台报错', errs.length === 0, errs.join(' | '))
  await browser.close()
  console.log(`\n${pass}/${rows.length} passed`)
})().catch((e) => {
  console.log('ERR', e && e.message)
  process.exit(1)
})
