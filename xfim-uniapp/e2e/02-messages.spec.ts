import { test, expect } from './fixtures'

test.describe('消息列表', () => {
  test('四档筛选的条数与激活态都是精确值', async ({ app }) => {
    await app.open('')
    const cases = [
      { label: '全部', count: 9 },
      { label: '@我', count: 1 },
      { label: '未读', count: 5 },
      { label: '文件', count: 2 },
    ]
    for (const c of cases) {
      await app.page.locator('.fchip').filter({ hasText: c.label }).first().click()
      await app.page.waitForTimeout(300)
      expect(await app.page.locator('.sess').count(), `筛选「${c.label}」条数`).toBe(c.count)
      await expect(
        app.page.locator('.fchip--on .fchip__txt'),
        `筛选「${c.label}」激活态唯一`,
      ).toHaveText(c.label)
    }
    // 回到全部，后续断言基于全量列表
    await app.page.locator('.fchip').filter({ hasText: '全部' }).first().click()
  })

  test('未读数与 @我 标识按会话真实渲染', async ({ app }) => {
    await app.open('')
    const badges = await app.page.locator('.sess__unread-txt').allTextContents()
    expect(badges.length, '应有带未读数的会话').toBeGreaterThan(0)
    for (const b of badges) expect(b).toMatch(/^\d+$/)

    const ats = await app.page.locator('.sess__at').allTextContents()
    expect(ats.length, '@我 标识数量').toBe(1)
    expect(ats[0]).toContain('@')
  })

  test('未读徽标数字不小于 11pt，免打扰会话仍是徽标而不是裸数字', async ({ app }) => {
    await app.open('')
    const txt = app.page.locator('.sess__unread-txt').first()
    expect(
      parseFloat(await txt.evaluate((el) => getComputedStyle(el).fontSize)),
      '18rpx≈9px 太小，徽标数字下限 11pt',
    ).toBeGreaterThanOrEqual(11)

    const mute = app.page.locator('.sess__unread--mute')
    expect(await mute.count(), '技术架构组是免打扰会话').toBeGreaterThan(0)
    expect(
      await mute.first().evaluate((el) => getComputedStyle(el).backgroundColor),
      '免打扰徽标不能是透明底，否则只剩一串灰数字',
    ).not.toBe('rgba(0, 0, 0, 0)')
  })

  test('会话行竖排信息完整：名称、时间、摘要', async ({ app }) => {
    await app.open('')
    const first = app.page.locator('.sess').first()
    await expect(first.locator('.sess__name')).not.toBeEmpty()
    await expect(first.locator('.sess__time')).toHaveText(/\d{1,2}:\d{2}|昨天|星期/)
    await expect(first.locator('.sess__sum')).not.toBeEmpty()
  })

  test('点击会话进入聊天页，标题与被点会话一致', async ({ app }) => {
    await app.open('')
    const name = (await app.page.locator('.sess__name').first().textContent())!.trim()
    await app.page.locator('.sess').first().click()
    await app.page.waitForTimeout(900)
    await expect(app.page).toHaveURL(/\/pages\/chat\/chat\?id=\d+/)
    await expect(app.page.locator('.nav__title')).toHaveText(name)
  })

  test('搜索与加号入口都能打开搜索页', async ({ app }) => {
    await app.open('')
    await app.page.locator('.head__acts .ibtn').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/search\/search/)
    await app.open('')
    await app.page.locator('.head__acts .ibtn').nth(1).click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/search\/search/)
  })
})
