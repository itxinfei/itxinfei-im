import { test, expect } from './fixtures'

test.describe('App 骨架 / 底部导航', () => {
  test('首屏加载：9 条会话、无横向溢出、容器高等于视口', async ({ app }) => {
    await app.open('')
    await expect(app.page.locator('.sess')).toHaveCount(9)
    expect(await app.overflowX(), '首页横向溢出').toBe(0)
    const h = await app.page
      .locator('.xf-app')
      .evaluate((el) => el.getBoundingClientRect().height)
    expect(Math.round(h)).toBe(844)
  })

  test('五个 tab 逐一切换：激活项唯一、每页无横向溢出', async ({ app }) => {
    await app.open('')
    for (const name of ['消息', '工作台', 'DING', '通讯录', '我的']) {
      await app.tab(name)
      await expect(
        app.page.locator('.tab--active .tab__label'),
        `激活 tab 应唯一为 ${name}`,
      ).toHaveText(name)
      expect(await app.overflowX(), `tab「${name}」横向溢出`).toBe(0)
    }
  })

  test('底部 tab 栏贴合视口底边（误差 ≤ 1px）', async ({ app }) => {
    await app.open('')
    const bb = await app.page.locator('.tabbar').boundingBox()
    expect(bb, 'tabbar 应存在').not.toBeNull()
    expect(Math.abs(bb!.y + bb!.height - 844)).toBeLessThanOrEqual(1)
  })
})
