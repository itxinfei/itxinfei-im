import { test, expect, css } from './fixtures'

const BG_BODY_LIGHT = 'rgb(245, 246, 247)' // #f5f6f7
const BG_CARD_LIGHT = 'rgb(255, 255, 255)'
const BG_BODY_DARK = 'rgb(18, 19, 23)' // #121317
const BG_CARD_DARK = 'rgb(27, 29, 34)' // #1b1d22
const T1_DARK = 'rgb(232, 233, 235)' // #e8e9eb
const BG_SOFT_DARK = 'rgb(31, 33, 38)' // #1f2126
const BADGE_DARK = 'rgb(207, 47, 47)' // #cf2f2f

async function openPrefs(app: any) {
  await app.open('/pages/preferences/preferences')
  await app.page.waitForSelector('.row', { timeout: 15000 })
}

/** 按行标签取该行的开关 */
const sw = (app: any, label: string) =>
  app.page.locator('.row', { hasText: label }).locator('.x-switch')

async function toggle(app: any, label: string) {
  await sw(app, label).click()
  await app.page.waitForTimeout(300)
}

/** 关掉跟随系统，再手动开深色 */
async function forceDark(app: any) {
  await toggle(app, '跟随系统外观')
  await toggle(app, '深色模式')
}

const rootClass = async (app: any) =>
  (await app.page.locator('.xf-app').first().getAttribute('class')) ?? ''

test.describe('深色模式 · 跟随系统', () => {
  test('默认跟随系统：系统切深色页面即时变暗，切回即恢复', async ({ app }) => {
    await openPrefs(app)
    expect(await rootClass(app), '浅色系统下默认应是亮色').not.toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_LIGHT)

    await app.page.emulateMedia({ colorScheme: 'dark' })
    await app.page.waitForTimeout(400)
    expect(await rootClass(app), '系统转深色后应自动变暗').toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)

    await app.page.emulateMedia({ colorScheme: 'light' })
    await app.page.waitForTimeout(400)
    expect(await rootClass(app), '系统转浅色后应自动恢复').not.toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_LIGHT)
  })

  test('跟随系统开启时，深色模式开关被禁用且点了不生效', async ({ app }) => {
    await openPrefs(app)
    await expect(sw(app, '深色模式'), '跟随时手动开关应灰化').toHaveClass(/x-switch--disabled/)
    // 禁用态必须是灰轨道：留在开启态的品牌蓝再叠透明度会被读成「开了却没生效」
    expect(
      await sw(app, '深色模式').evaluate((el) => getComputedStyle(el).backgroundColor),
      '禁用态轨道应退回 --sw-off 灰值',
    ).toBe('rgb(213, 216, 221)') // #d5d8dd
    expect(
      await sw(app, '深色模式').evaluate((el) => getComputedStyle(el).opacity),
      '禁用态整体应减淡但不消失',
    ).toBe('0.55')
    await sw(app, '深色模式').click()
    await app.page.waitForTimeout(300)
    expect(await rootClass(app)).not.toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_LIGHT)
  })

  test('系统转深色后，被禁用的开关也不冒出品牌蓝', async ({ app }) => {
    await openPrefs(app)
    await app.page.emulateMedia({ colorScheme: 'dark' })
    await app.page.waitForTimeout(400)

    expect(await rootClass(app)).toContain('xf-app--dark')
    await expect(sw(app, '深色模式')).toHaveClass(/x-switch--disabled/)
    expect(
      await sw(app, '深色模式').evaluate((el) => getComputedStyle(el).backgroundColor),
      '暗色下禁用轨道同样取暗色 --sw-off',
    ).toBe('rgb(59, 63, 71)') // #3b3f47
    // 滑块仍停在右侧，表达「当前的值是开」，只是不由用户改
    const knobX = await sw(app, '深色模式')
      .locator('.x-switch__knob')
      .evaluate((el) => {
        const m = /matrix\(1, 0, 0, 1, ([-\d.]+)/.exec(getComputedStyle(el).transform || '')
        return m ? parseFloat(m[1]) : 0
      })
    expect(knobX, '滑块应停在开启位（36rpx≈18.7px），不能被灰化推回左侧').toBeGreaterThan(15)
  })

  test('关掉跟随后手动开深色：背景 / 卡片 / 文字取暗色真实值', async ({ app }) => {
    await openPrefs(app)
    await forceDark(app)

    expect(await rootClass(app)).toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)
    expect(await css(app.page, '.card', 'background-color')).toBe(BG_CARD_DARK)
    expect(await css(app.page, '.row__label', 'color')).toBe(T1_DARK)
  })

  test('暗色下首页列表跟随令牌，未读徽标用能压住白字的暗红', async ({ app }) => {
    await openPrefs(app)
    await forceDark(app)
    await app.page.goto('/#/pages/index/index')
    await app.page.waitForTimeout(800)

    expect(await rootClass(app)).toContain('xf-app--dark')
    expect(await css(app.page, '.sess__name', 'color')).toBe(T1_DARK)
    // 第 2 个筛选胶囊是未选中态，底色取暗色 soft 面
    expect(
      await app.page.locator('.fchip').nth(1).evaluate((el) => getComputedStyle(el).backgroundColor),
    ).toBe(BG_SOFT_DARK)
    expect(await css(app.page, '.sess__unread', 'background-color')).toBe(BADGE_DARK)
  })

  test('暗色下聊天输入框不留白底', async ({ app }) => {
    await openPrefs(app)
    await forceDark(app)
    await app.open('/pages/chat/chat?id=1')
    await app.page.waitForSelector('.composer', { timeout: 15000 })

    expect(await css(app.page, '.composer__input', 'background-color')).toBe('rgba(0, 0, 0, 0)')
    expect(await rootClass(app)).toContain('xf-app--dark')
  })

  test('选择写入本地存储，重新加载后仍为暗色', async ({ app }) => {
    await openPrefs(app)
    await forceDark(app)

    await app.page.reload({ waitUntil: 'networkidle' })
    await app.page.waitForTimeout(600)

    expect(await rootClass(app)).toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)
  })

  test('关掉深色开关即时回到亮色', async ({ app }) => {
    await openPrefs(app)
    await forceDark(app)
    await toggle(app, '深色模式')

    expect(await rootClass(app)).not.toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_LIGHT)
    expect(await css(app.page, '.card', 'background-color')).toBe(BG_CARD_LIGHT)
  })
})

test.describe('深色模式 · 旧版本键迁移', () => {
  test('旧键开过深色，升级后延续深色并清掉旧键', async ({ app }) => {
    await openPrefs(app)

    await app.page.evaluate(() => {
      localStorage.clear()
      localStorage.setItem('xf-theme-dark', '1') // 上一版用户手动打开的深色
    })
    await app.page.reload({ waitUntil: 'networkidle' })
    await app.page.waitForSelector('.row', { timeout: 15000 })
    await app.page.waitForTimeout(500)

    expect(await rootClass(app), '旧键 1 应恢复深色而不是退回跟随系统').toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_DARK)
    // 迁移结果是显式 dark，所以跟随系统为关、深色开关为开
    await expect(sw(app, '跟随系统外观'), '迁移后不应处于跟随系统').not.toHaveClass(/x-switch--on/)
    await expect(sw(app, '深色模式'), '迁移后深色开关应为开').toHaveClass(/x-switch--on/)

    const stored = await app.page.evaluate(() => ({
      mode: localStorage.getItem('xf-theme-mode'),
      legacy: localStorage.getItem('xf-theme-dark'),
    }))
    expect(stored.mode, '新键应写入 dark').toBe('dark')
    expect(stored.legacy, '旧键迁移后应被删除').toBeNull()
  })

  test('旧键关着深色，系统为暗时仍保持亮色', async ({ app }) => {
    await openPrefs(app)
    await app.page.emulateMedia({ colorScheme: 'dark' })

    await app.page.evaluate(() => {
      localStorage.clear()
      localStorage.setItem('xf-theme-dark', '0') // 上一版用户明确没开深色
    })
    await app.page.reload({ waitUntil: 'networkidle' })
    await app.page.waitForSelector('.row', { timeout: 15000 })
    await app.page.waitForTimeout(500)

    expect(await rootClass(app), '系统暗色下也不能把用户选的亮色改掉').not.toContain('xf-app--dark')
    expect(await css(app.page, '.xf-app', 'background-color')).toBe(BG_BODY_LIGHT)
    expect(await app.page.evaluate(() => localStorage.getItem('xf-theme-mode'))).toBe('light')
  })
})

test.describe('深色模式 · 首帧底色', () => {
  /**
   * index.html 里的内联脚本负责在 Vue 挂载前定底色，data-theme 只有它写，
   * 断言它等于 dark 才能证明「打开就是暗的」，而不是先白闪一帧再变暗。
   */
  const firstFrameTheme = (app: any) =>
    app.page.evaluate(() => document.documentElement.getAttribute('data-theme'))

  test('显式深色的用户冷启动，首帧就是暗底', async ({ app }) => {
    await openPrefs(app)
    await app.page.evaluate(() => {
      localStorage.clear()
      localStorage.setItem('xf-theme-mode', 'dark')
    })
    await app.page.reload({ waitUntil: 'domcontentloaded' })

    expect(await firstFrameTheme(app), '首帧应直接是暗色，不能等 Vue 挂载').toBe('dark')
    expect(
      await app.page.evaluate(() => document.documentElement.style.backgroundColor),
      'html 底色应是暗色令牌值',
    ).toBe('rgb(18, 19, 23)')
  })

  test('旧版本深色的用户冷启动，首帧判定同样要给暗底', async ({ app }) => {
    await openPrefs(app)
    await app.page.evaluate(() => {
      localStorage.clear()
      localStorage.setItem('xf-theme-dark', '1')
    })
    await app.page.reload({ waitUntil: 'domcontentloaded' })

    expect(await firstFrameTheme(app), '首帧判定要带旧键兜底，和老用户感知一致').toBe('dark')
  })

  test('跟随系统 + 系统深色，首帧就是暗底', async ({ app }) => {
    await openPrefs(app)
    await app.page.emulateMedia({ colorScheme: 'dark' })
    await app.page.evaluate(() => localStorage.clear())
    await app.page.reload({ waitUntil: 'domcontentloaded' })

    expect(await firstFrameTheme(app), '跟随系统分支也要在挂载前定好').toBe('dark')
  })
})
