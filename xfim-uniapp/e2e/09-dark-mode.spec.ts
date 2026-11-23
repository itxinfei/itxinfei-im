import { test, expect, css } from './fixtures'

/** 打开应用设置页（选主题的入口） */
async function openPrefs(app: any) {
  await app.open('/pages/preferences/preferences')
  await app.page.waitForSelector('.row', { timeout: 15000 })
}

async function toggleDark(app: any) {
  await app.page.locator('.row', { hasText: '深色模式' }).locator('.x-switch').click()
  await app.page.waitForTimeout(300)
}

const BG_BODY_DARK = 'rgb(18, 19, 23)' // #121317
const BG_CARD_DARK = 'rgb(27, 29, 34)' // #1b1d22
const T1_DARK = 'rgb(232, 233, 235)' // #e8e9eb
const BG_SOFT_DARK = 'rgb(31, 33, 38)' // #1f2126
const BADGE_DARK = 'rgb(207, 47, 47)' // #cf2f2f

test.describe('深色模式', () => {
  test('开启后根节点带暗色类，且背景 / 卡片 / 文字取暗色真实值', async ({ app }) => {
    await openPrefs(app)
    const before = await app.page.locator('.xf-app').first().getAttribute('class')
    expect(before, '默认应为亮色').not.toContain('xf-app--dark')

    await toggleDark(app)

    const after = await app.page.locator('.xf-app').first().getAttribute('class')
    expect(after).toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)
    expect(await css(app.page, '.card', 'background-color')).toBe(BG_CARD_DARK)
    expect(await css(app.page, '.row__label', 'color')).toBe(T1_DARK)
  })

  test('暗色下首页列表跟随令牌，未读徽标用能压住白字的暗红', async ({ app }) => {
    await openPrefs(app)
    await toggleDark(app)
    await app.page.goto('/#/pages/index/index')
    await app.page.waitForTimeout(800)

    expect(await app.page.locator('.xf-app').first().getAttribute('class')).toContain('xf-app--dark')
    expect(await css(app.page, '.sess__name', 'color')).toBe(T1_DARK)
    // 第 2 个筛选胶囊是未选中态，底色应为暗色 soft 面
    expect(
      await app.page.locator('.fchip').nth(1).evaluate((el) => getComputedStyle(el).backgroundColor),
    ).toBe(BG_SOFT_DARK)
    expect(await css(app.page, '.sess__unread', 'background-color')).toBe(BADGE_DARK)
  })

  test('暗色下聊天输入框不留白底', async ({ app }) => {
    await openPrefs(app)
    await toggleDark(app)
    await app.open('/pages/chat/chat?id=1')
    await app.page.waitForSelector('.composer', { timeout: 15000 })

    expect(await css(app.page, '.composer__input', 'background-color')).toBe('rgba(0, 0, 0, 0)')
    expect(await css(app.page, '.msgs__end', 'background-color')).toBe('rgba(0, 0, 0, 0)')
  })

  test('选择写入本地存储，重新加载后仍为暗色', async ({ app }) => {
    await openPrefs(app)
    await toggleDark(app)

    await app.page.reload({ waitUntil: 'networkidle' })
    await app.page.waitForTimeout(600)

    expect(await app.page.locator('.xf-app').first().getAttribute('class')).toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)
  })

  test('关掉开关即时回到亮色', async ({ app }) => {
    await openPrefs(app)
    await toggleDark(app)
    await toggleDark(app)

    expect(await app.page.locator('.xf-app').first().getAttribute('class')).not.toContain(
      'xf-app--dark',
    )
    expect(await css(app.page, '.xf-app', 'background-color')).toBe('rgb(245, 246, 247)')
    expect(await css(app.page, '.card', 'background-color')).toBe('rgb(255, 255, 255)')
  })
})
