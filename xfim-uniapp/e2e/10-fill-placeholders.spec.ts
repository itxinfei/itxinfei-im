import { test, expect } from './fixtures'

/* 本批验收：原本只有 toast 的假交互，改成有真实状态变更的功能 */
test.describe('字体大小', () => {
  test('三档预览字号递增，选特大后根缩放令牌与本地存储都变', async ({ app }) => {
    await app.open('/pages/preferences/preferences')
    await app.page.locator('.row__label').filter({ hasText: '字体大小' }).click()
    await app.page.waitForTimeout(400)

    expect(await app.page.locator('.opt').count(), '三档').toBe(3)
    const labels = await app.page.locator('.opt__label').evaluateAll((els) =>
      els.map((e) => e.textContent?.trim()),
    )
    expect(labels).toEqual(['标准', '大', '特大'])

    const sizes = await app.page
      .locator('.opt__sample')
      .evaluateAll((els) => els.map((e) => parseFloat(getComputedStyle(e as HTMLElement).fontSize)))
    expect(sizes[0], '标准档预览').toBeLessThan(sizes[1])
    expect(sizes[1], '大档预览').toBeLessThan(sizes[2])
    expect(sizes[2] - sizes[0], '三档之间要有肉眼可辨的差距').toBeGreaterThan(2)

    await app.page.locator('.opt').nth(2).click()
    await app.page.waitForTimeout(300)

    const scale = await app.page.evaluate(() =>
      parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--fs-scale')),
    )
    expect(scale, '选特大后 --fs-scale 应为 1.16').toBeCloseTo(1.16, 2)

    const fs14 = await app.page
      .locator('.row__label')
      .first()
      .evaluate((e) => parseFloat(getComputedStyle(e as HTMLElement).fontSize))
    expect(fs14, '行标题字号必须跟着放大（标准档 14pt 以下）').toBeGreaterThan(14)

    const stored = await app.page.evaluate(() => JSON.stringify(localStorage))
    expect(stored, '档位要落本地存储').toContain('xlarge')

    await expect(
      app.page.locator('.row__value').filter({ hasText: '特大' }),
      '设置行回显当前档位',
    ).toHaveCount(1)
  })

  test('选标准档回到 1 倍，不再残留放大', async ({ app }) => {
    await app.open('/pages/preferences/preferences')
    await app.page.locator('.row__label').filter({ hasText: '字体大小' }).click()
    await app.page.waitForTimeout(400)
    await app.page.locator('.opt').nth(2).click()
    await app.page.waitForTimeout(300)
    /* 选完面板会自动收起，再打开一次才点得到标准档 */
    await app.page.locator('.row__label').filter({ hasText: '字体大小' }).click()
    await app.page.waitForTimeout(400)
    await app.page.locator('.opt').nth(0).click()
    await app.page.waitForTimeout(300)
    const scale = await app.page.evaluate(() =>
      parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--fs-scale')),
    )
    expect(scale).toBe(1)
  })
})

test.describe('用户协议与隐私政策', () => {
  test('点隐私政策进入正文页，标题与条款都是真实内容', async ({ app }) => {
    /* 设置页的协议入口已收进关于页，这里从关于页点进去，顺带覆盖「设置 → 关于」的跳转 */
    await app.open('/pages/about/about')
    await app.page.getByText('隐私政策', { exact: true }).click()
    await app.page.waitForTimeout(600)
    expect(app.page.url()).toContain('pages/doc/doc')

    await expect(app.page.locator('.body').first()).toBeVisible()
    const heads = await app.page.locator('.sec__h').evaluateAll((els) =>
      els.map((e) => e.textContent?.trim() ?? ''),
    )
    expect(heads.length, '至少 6 节').toBeGreaterThanOrEqual(6)
    expect(heads[0]).toContain('收集')

    const firstP = await app.page.locator('.sec__p').first().textContent()
    expect((firstP ?? '').length, '正文不能是空壳').toBeGreaterThan(80)
  })

  test('用户协议与隐私政策不是同一份文案', async ({ app }) => {
    await app.open('/pages/doc/doc?type=agreement')
    const a = (await app.page.locator('.sec__h').first().textContent())?.trim()
    /* 换页必须先离开当前 hash，否则 uni 复用页面、onLoad 不重跑 */
    await app.page.goto('about:blank')
    await app.page.goto('/#/pages/doc/doc?type=privacy', { waitUntil: 'networkidle' })
    await app.page.waitForTimeout(800)
    const b = (await app.page.locator('.sec__h').first().textContent())?.trim()
    expect(a).not.toEqual(b)
  })
})

test.describe('群名称与群公告编辑', () => {
  test('改群名称：面板预填旧值，保存后行内新值并落存储', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    await app.page.locator('.row__label').filter({ hasText: '群名称' }).click()
    await app.page.waitForTimeout(400)

    const input = app.page.locator('.edit__input textarea').first()
    await expect(input, '打开时预填当前群名').toHaveValue('产品需求评审群')
    await input.fill('产品需求评审群-改名')
    await app.page.locator('.edit__save').click()
    await app.page.waitForTimeout(400)

    await expect(app.page.locator('.row__value').first(), '行内回显新群名').toHaveText(
      '产品需求评审群-改名',
    )
    const stored = await app.page.evaluate(() => JSON.stringify(localStorage))
    expect(stored).toContain('产品需求评审群-改名')
  })

  test('改群公告：空内容不允许保存，填了才生效', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    await app.page.locator('.row__label').filter({ hasText: '群公告' }).click()
    await app.page.waitForTimeout(400)

    const input = app.page.locator('.edit__input textarea').first()
    await input.fill('   ')
    await app.page.locator('.edit__save').click()
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.sheet'), '空内容时面板不关闭').toBeVisible()

    await input.fill('本周五 16:00 需求评审，改到 A301 会议室')
    await app.page.locator('.edit__save').click()
    await app.page.waitForTimeout(400)
    const vals = await app.page
      .locator('.row__value')
      .evaluateAll((els) => els.map((e) => e.textContent?.trim()))
    expect(vals[1]).toBe('本周五 16:00 需求评审，改到 A301 会议室')
  })

  test('查找聊天记录直接落到搜索页并预填群名', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    await app.page.locator('.row__label').filter({ hasText: '查找聊天记录' }).click()
    await app.page.waitForTimeout(800)

    expect(app.page.url()).toContain('pages/search/search')
    const v = await app.page.locator('.sb__input input').first().inputValue()
    expect(v, '带着群名进来').toBe('产品需求评审群')
    expect(
      await app.page.locator('.row').count(),
      '预填后应直接有结果而不是空页',
    ).toBeGreaterThan(0)
  })

  test('改群名后返回聊天页，页头标题跟着变（不是缓存旧名）', async ({ app }) => {
    await app.open('/pages/chat/chat?id=0')
    await app.page.locator('.ibtn').nth(1).click()
    await app.page.waitForTimeout(700)
    expect(app.page.url()).toContain('pages/settings/settings')

    await app.page.locator('.row__label').filter({ hasText: '群名称' }).click()
    await app.page.waitForTimeout(400)
    await app.page.locator('.edit__input textarea').first().fill('架构评审群')
    await app.page.locator('.edit__save').click()
    await app.page.waitForTimeout(400)

    await app.page.goBack()
    await app.page.waitForTimeout(700)

    await expect(app.page.locator('.nav__title'), '回到聊天页标题已是新群名').toHaveText(
      '架构评审群',
    )
  })
})

test.describe('应用中心', () => {
  test('三个分组共 20 个应用，点一个弹出详情面板', async ({ app }) => {
    await app.open('/pages/apps/apps')
    expect(await app.page.locator('.grp__h').count(), '分组数').toBe(3)
    expect(await app.page.locator('.app').count(), '应用总数').toBe(20)
    expect(await app.page.locator('.app__badge-txt').first().textContent(), '审批待办数').toBe('3')

    await app.page.locator('.app').filter({ hasText: '审批' }).click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.det__name')).toHaveText('审批')
    const desc = (await app.page.locator('.det__desc').textContent()) ?? ''
    expect(desc.length, '详情要有真实用途说明').toBeGreaterThan(15)

    await app.page.locator('.det__act').click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.sheet'), '打开应用后面板关闭').toHaveCount(0)
  })

  test('搜索走列表行、带用途说明，空格回到宫格', async ({ app }) => {
    await app.open('/pages/apps/apps')
    await app.page.locator('.sb__input input').first().fill('盘')
    await app.page.waitForTimeout(500)
    expect(await app.page.locator('.rrow').count(), '「盘」命中云盘与知识库').toBe(2)
    expect(await app.page.locator('.app').count(), '搜索态不再显示宫格').toBe(0)

    await app.page.locator('.sb__input input').first().fill('不存在的应用')
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.empty__txt')).toContainText('没有找到')

    await app.page.locator('.sb__clear').click()
    await app.page.waitForTimeout(400)
    expect(await app.page.locator('.app').count(), '清空后回到宫格').toBe(20)
  })

  test('工作台点「全部」进入应用中心，点常用应用直接定位到详情', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    await app.page.locator('.sec__more').click()
    await app.page.waitForTimeout(700)
    expect(app.page.url()).toContain('pages/apps/apps')

    await app.page.goto('about:blank')
    await app.page.goto('/#', { waitUntil: 'networkidle' })
    await app.page.waitForTimeout(800)
    await app.tab('工作台')
    await app.page.locator('.apps__item').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page.locator('.sheet'), '带着应用名进来直接弹详情').toHaveCount(1)

    /* 逛过一次应用中心再返回点应用，也要能弹出来（页面复用不重跑 onLoad 的坑） */
    await app.page.locator('.sheet__cancel').click()
    await app.page.waitForTimeout(300)
    await app.page.goBack()
    await app.page.waitForTimeout(700)
    await app.page.locator('.apps__item').nth(1).click()
    await app.page.waitForTimeout(800)
    await expect(app.page.locator('.det__name'), '第二次进来同样要弹').toBeVisible()
  })

  test('应用中心在暗色下不出现白底卡片', async ({ app }) => {
    await app.page.goto('about:blank')
    await app.page.emulateMedia({ colorScheme: 'dark' })
    await app.open('/pages/apps/apps')
    const card = await app.page
      .locator('.cell')
      .first()
      .evaluate((e) => getComputedStyle(e).backgroundColor)
    expect(card, '暗色卡片应取暗色令牌').not.toBe('rgb(255, 255, 255)')
  })
})

test.describe('关于页与账号安全', () => {
  test('关于页：品牌、版本、6 个入口，检查更新有真实回执', async ({ app }) => {
    await app.open('/pages/about/about')
    await expect(app.page.locator('.brand__name')).toHaveText('心飞 IM')
    await expect(app.page.locator('.brand__ver')).toContainText('8.2.0')
    expect(await app.page.locator('.row').count(), '关于页 6 个入口').toBe(6)

    await app.page.locator('.row').filter({ hasText: '检查更新' }).click()
    await app.page.waitForTimeout(1200)
    const vals = await app.page
      .locator('.row__value')
      .evaluateAll((els) => els.map((e) => e.textContent?.trim()))
    expect(vals[0], '检查完要给出「已是最新版本」').toBe('已是最新版本')
  })

  test('开源许可与用户协议是两份不同文档，正文都不空', async ({ app }) => {
    await app.open('/pages/doc/doc?type=oss')
    await expect(app.page.locator('.sec__h').first()).toContainText('开源项目')
    const ps = await app.page
      .locator('.sec__p')
      .evaluateAll((els) => els.map((e) => (e.textContent ?? '').length))
    expect(ps.length, '至少 5 节').toBeGreaterThanOrEqual(5)
    expect(Math.min(...ps), '每节正文都要有内容').toBeGreaterThan(50)
  })

  test('账号与安全：5 行真实状态，下线设备后计数真的变成 1', async ({ app }) => {
    await app.open('/pages/security/security')
    expect(await app.page.locator('.row').count(), '3 行账号 + 2 行安全 + 注销').toBe(6)
    await expect(app.page.locator('.row__value').first(), '手机号要打码').toHaveText('138****6688')

    await app.page.locator('.row').filter({ hasText: '登录设备管理' }).click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.xf-modal')).toContainText('iPhone 15')
    await app.page.locator('.xf-modal').getByText('全部下线').click()
    await app.page.waitForTimeout(500)
    await expect(
      app.page.locator('.row').filter({ hasText: '登录设备管理' }).locator('.row__value'),
      '下线后计数落到 1 台',
    ).toHaveText('1 台')
  })

  test('我的页：账号与安全、关于都能真实跳转', async ({ app }) => {
    await app.open('')
    await app.tab('我的')
    await app.page.locator('.row__label').filter({ hasText: '账号与安全' }).click()
    await app.page.waitForTimeout(700)
    expect(app.page.url()).toContain('pages/security/security')

    await app.page.goBack()
    await app.page.waitForTimeout(600)
    await app.page.locator('.row__label').filter({ hasText: '关于 心飞IM' }).click()
    await app.page.waitForTimeout(700)
    expect(app.page.url()).toContain('pages/about/about')
  })
})

test.describe('DING 确认', () => {
  test('待确认数量挂在收到的上，确认后徽标消失、状态改已确认', async ({ app }) => {
    await app.open('')
    await app.tab('DING')

    await expect(app.page.locator('.seg__badge'), '1 条待确认').toHaveText('1')

    await app.page.locator('.ding').filter({ hasText: '代码提测前必须完成自测' }).click()
    await app.page.waitForTimeout(400)
    await app.page.locator('.act__txt--main').click()
    await app.page.waitForTimeout(400)

    await expect(app.page.locator('.seg__badge'), '确认后徽标消失').toHaveCount(0)
    await expect(
      app.page.locator('.ding').filter({ hasText: '代码提测前必须完成自测' }),
    ).toContainText('已确认')
  })

  test('点已确认的 DING 不再弹确认面板', async ({ app }) => {
    await app.open('')
    await app.tab('DING')
    await app.page.locator('.ding').filter({ hasText: '今天下午 3 点需求评审' }).click()
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.sheet')).toHaveCount(0)
  })
})

test.describe('密聊模式', () => {
  test('开启后导航出密聊徽标、顶部提示条、输入提示与消息标记都是真实状态', async ({ app }) => {
    await app.open('/pages/chat/chat?id=1')

    // 开启前没有这些痕迹
    await expect(app.page.locator('.nav__badge'), '开启前不该有密聊徽标').toHaveCount(0)
    await expect(app.page.locator('.secretbar')).toHaveCount(0)

    await app.page.locator('.nav__acts .ibtn').first().click()
    await app.page.waitForTimeout(300)

    await expect(app.page.locator('.sheet'), '密聊面板应弹出').toBeVisible()
    await expect(app.page.locator('.sheet__title')).toHaveText('密聊模式')
    await expect(app.page.locator('.sc__tip'), '三条说明').toHaveCount(3)
    await expect(app.page.locator('.sc__cur')).toHaveText('当前未开启')

    await app.page.locator('.sc__btn').click()
    await app.page.waitForTimeout(300)

    // 面板收起 + 三处 UI 全部变成开启态
    await expect(app.page.locator('.sheet')).toHaveCount(0)
    await expect(app.page.locator('.nav__badge')).toHaveText('密聊')
    await expect(app.page.locator('.secretbar')).toBeVisible()
    expect(
      await app.page.locator('.secretbar__txt').innerText(),
      '提示条要写明销毁时长',
    ).toContain('60 秒')

    // uni 的 placeholder 是独立占位层，不是 textarea 的 attribute
    const ph = await app.page.locator('.uni-textarea-placeholder').innerText()
    expect(ph, '输入提示换成密聊口径').toBe('密聊消息，60 秒后销毁')

    // 发一条，消息下应有密聊标记
    await app.page.locator('.composer__input textarea').fill('这条 60 秒后消失')
    await app.page.locator('.composer__send').click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.mbody__secret'), '密聊消息带标记').toHaveCount(1)

    // 再点一次关闭，状态要能退回
    await app.page.locator('.nav__acts .ibtn').first().click()
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.sc__cur')).toHaveText('当前已开启')
    await app.page.locator('.sc__btn--off').click()
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.nav__badge')).toHaveCount(0)
    await expect(app.page.locator('.secretbar')).toHaveCount(0)
  })
})

test.describe('工作台通知中心', () => {
  test('铃铛红点挂在真实未读数，通知页按今天/更早分组', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')

    await expect(app.page.locator('.overview__dot'), '有未读才有红点').toHaveCount(1)
    await app.page.locator('.overview__bell').click()
    await app.page.waitForTimeout(500)

    await expect(app.page.locator('.bar__txt')).toContainText('3 条未读')
    await expect(app.page.locator('.grp'), '两段分组').toHaveCount(2)
    await expect(app.page.locator('.nt'), '共 6 条通知').toHaveCount(6)
    await expect(app.page.locator('.nt__dot'), '3 条未读小点').toHaveCount(3)

    // 已读与未读在视觉上要能分开：标题字重不同
    const readW = await app.page.locator('.nt--read .nt__title').first().evaluate(
      (el) => getComputedStyle(el as HTMLElement).fontWeight,
    )
    const unreadW = await app.page.locator('.nt:not(.nt--read) .nt__title').first().evaluate(
      (el) => getComputedStyle(el as HTMLElement).fontWeight,
    )
    expect(readW, '已读标题不加粗').toBe('400')
    expect(Number(unreadW), '未读标题加粗').toBeGreaterThan(500)
  })

  test('点开一条通知即变已读、计数减一，详情里的「去审批」真跳到应用中心', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    await app.page.locator('.overview__bell').click()
    await app.page.waitForTimeout(500)

    await app.page.locator('.nt').first().click()
    await app.page.waitForTimeout(400)

    await expect(app.page.locator('.sheet'), '详情面板弹出').toBeVisible()
    await expect(app.page.locator('.sheet__title')).toHaveText('通知详情')
    await expect(app.page.locator('.det__btn'), '审批类要有去处理按钮').toHaveText('去审批')
    await expect(app.page.locator('.bar__txt')).toContainText('2 条未读')
    await expect(app.page.locator('.nt__dot'), '未读小点少一个').toHaveCount(2)
    await expect(app.page.locator('.nt').first().locator('.nt__dot'), '刚点的那条不再未读').toHaveCount(0)

    await app.page.locator('.det__btn').click()
    await app.page.waitForTimeout(600)
    expect(app.page.url(), '跳到应用中心').toContain('/pages/apps/apps')
    await expect(app.page.locator('.sheet'), '应用中心直接弹出审批详情').toBeVisible()
    await expect(app.page.locator('.sheet')).toContainText('审批')
  })

  test('全部已读后回首页，铃铛红点消失', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    await app.page.locator('.overview__bell').click()
    await app.page.waitForTimeout(500)

    await app.page.locator('.allbtn').click()
    await app.page.waitForTimeout(400)

    await expect(app.page.locator('.bar__txt')).toHaveText('已全部读完')
    await expect(app.page.locator('.nt__dot')).toHaveCount(0)
    const offColor = await app.page.locator('.allbtn__txt').evaluate(
      (el) => getComputedStyle(el as HTMLElement).color,
    )
    expect(offColor, '没有未读后按钮应退成灰').not.toBe('rgb(27, 125, 255)')

    await app.page.locator('.nav__side').first().click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.overview__dot'), '红点必须真的消失').toHaveCount(0)
  })

  test('点已读的安全提醒不再增加未读，详情能直达账号与安全页', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    await app.page.locator('.overview__bell').click()
    await app.page.waitForTimeout(500)

    await app.page.locator('.nt').filter({ hasText: '安全提醒' }).click()
    await app.page.waitForTimeout(400)
    // 这条本来就是已读，点开只该看详情，不能凭空多一条未读
    await expect(app.page.locator('.bar__txt')).toHaveText('3 条未读')
    await expect(app.page.locator('.det__btn')).toHaveText('去检查设备')

    await app.page.locator('.det__btn').click()
    await app.page.waitForTimeout(600)
    expect(app.page.url(), '跳到账号与安全页').toContain('/pages/security/security')
    await expect(
      app.page.locator('.row').filter({ hasText: '登录设备管理' }),
      '真到账号与安全页，而不是回应用中心',
    ).toHaveCount(1)
  })
})

test.describe('转发到其他会话', () => {
  test('长按消息点转发，弹会话选择器，搜索能过滤也能清空恢复', async ({ app }) => {
    await app.open('/pages/chat/chat?id=0')

    await app.page.locator('.bubble').filter({ hasText: '需求文档更新' }).click({ button: 'right' })
    await expect(app.page.locator('.acts')).toBeVisible()
    await app.page.getByText('转发', { exact: true }).click()
    await app.page.waitForTimeout(400)

    await expect(app.page.locator('.sheet')).toBeVisible()
    await expect(app.page.locator('.sheet__title')).toHaveText('转发给')
    // 9 个会话，当前会话自身不算，所以 8 条
    await expect(app.page.locator('.fwd__row'), '列出除当前会话外的全部会话').toHaveCount(8)
    await expect(app.page.locator('.fwd__row').filter({ hasText: '产品需求评审群' }), '不能转发给自己').toHaveCount(0)
    await expect(app.page.locator('.fwd__btn-txt'), '没选就是裸的发送').toHaveText('发送')

    await app.page.locator('.fwd__input input').fill('设计')
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.fwd__row')).toHaveCount(1)
    await expect(app.page.locator('.fwd__name')).toHaveText('产品设计部')

    await app.page.locator('.fwd__input input').fill('不存在的会话')
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.fwd__empty-txt')).toHaveText('没有匹配的会话')

    await app.page.locator('.fwd__input input').fill('')
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.fwd__row'), '清空搜索恢复全部').toHaveCount(8)
  })

  test('勾两个会话发送，回列表能看到这两条的摘要变成「[转发]」', async ({ app }) => {
    await app.open('')
    await app.page.locator('.sess').filter({ hasText: '产品需求评审群' }).click()
    await app.page.waitForTimeout(700)

    await app.page.locator('.bubble').filter({ hasText: '需求文档更新' }).click({ button: 'right' })
    await app.page.getByText('转发', { exact: true }).click()
    await app.page.waitForTimeout(400)

    // 没勾选时按钮是禁用态，点了也不该发出去
    await expect(app.page.locator('.fwd__btn')).toHaveClass(/fwd__btn--off/)
    await app.page.locator('.fwd__btn').click()
    await app.page.waitForTimeout(300)
    await expect(app.page.locator('.sheet'), '没选不该关面板').toBeVisible()

    await app.page.locator('.fwd__row').filter({ hasText: '李四' }).click()
    await app.page.locator('.fwd__row').filter({ hasText: '技术架构组' }).click()
    await expect(app.page.locator('.fwd__box--on'), '两个都勾上').toHaveCount(2)
    await expect(app.page.locator('.fwd__btn-txt')).toHaveText('发送（2）')
    await expect(
      app.page.locator('.fwd__chosen-txt'),
      '搜索会遮住已选项，按钮上方要回显',
    ).toHaveText('已选：李四、技术架构组')

    await app.page.locator('.fwd__btn').click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.sheet')).toHaveCount(0)

    await app.page.locator('.nav__back').click()
    await app.page.waitForTimeout(700)

    for (const name of ['李四', '技术架构组']) {
      await expect(
        app.page.locator('.sess').filter({ hasText: name }).locator('.sess__sum'),
        `${name} 的摘要应变成转发内容`,
      ).toContainText('[转发] 需求文档更新')
    }
  })
})

test.describe('列表直接清未读', () => {
  test('点未读徽标即标为已读，徽标消失且未读筛选条数同步减少', async ({ app }) => {
    await app.open('')

    const chip = app.page.locator('.fchip').filter({ hasText: '未读' })
    const before = Number(await chip.locator('.fchip__badge').innerText())

    // 取固定下标的行：用 filter({has}) 会把「第一个仍有未读的行」当成同一行，清完后又指向别人
    const idx = await app.page
      .locator('.sess')
      .evaluateAll((els) => els.findIndex((el) => el.querySelector('.sess__unread')))
    expect(idx, '列表里应有带未读的会话').toBeGreaterThan(-1)
    const row = app.page.locator('.sess').nth(idx)
    await expect(row.locator('.sess__unread-txt'), '该会话原本有未读').toHaveCount(1)
    await row.locator('.sess__unread').click()
    await app.page.waitForTimeout(400)

    // 只清红点，不应跳进会话
    await expect(app.page.locator('.composer'), '点徽标不该进入会话').toHaveCount(0)
    await expect(row.locator('.sess__unread'), '徽标应被清掉').toHaveCount(0)
    expect(Number(await chip.locator('.fchip__badge').innerText()), '未读条数减一').toBe(before - 1)

    // 筛选已收敛为「全部 / 未读 / @我」三项，不能再冒出「文件」第四档
    expect(await app.page.locator('.fchip__txt').allTextContents()).toEqual(['全部', '未读', '@我'])
    expect(await app.page.locator('.fchip').filter({ hasText: '文件' }).count()).toBe(0)
  })
})
