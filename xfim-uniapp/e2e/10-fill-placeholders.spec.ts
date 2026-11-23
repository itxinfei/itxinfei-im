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
    await app.open('/pages/preferences/preferences')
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
