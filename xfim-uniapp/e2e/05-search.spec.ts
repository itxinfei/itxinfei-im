import { test, expect } from './fixtures'

test.describe('全局搜索', () => {
  test('空输入：3 条搜索历史 + 3 条最近会话', async ({ app }) => {
    await app.open('/pages/search/search')
    expect(await app.page.locator('.hist__chip').count(), '搜索历史条数').toBe(3)
    expect(await app.page.locator('.row').count(), '最近会话条数').toBe(3)
    await expect(app.page.locator('.sb__input input')).toBeFocused()
    expect(await app.overflowX()).toBe(0)
  })

  test('搜索「架构」命中联系人 1 条、群组 1 条', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('架构')
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.sechead__txt')).toHaveText(['联系人 · 1', '群组 · 1'])
    expect(await app.page.locator('.row').count()).toBe(2)
  })

  test('无命中时给出带关键词的空态文案', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('zzz不存在')
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.row')).toHaveCount(0)
    await expect(app.page.locator('.empty__txt')).toHaveText('没有找到「zzz不存在」')
  })

  test('点联系人结果进入对应个人资料', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('架构')
    await app.page.waitForTimeout(500)
    await app.page.locator('.row').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/profile\/profile/)
    await expect(app.page.locator('.hero__name')).toHaveText('架构师')
  })

  test('清除历史后 chips 归零', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.getByText('清除', { exact: true }).click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.hist__chip')).toHaveCount(0)
  })

  test('取消返回上一页（首页）', async ({ app }) => {
    await app.open('')
    await app.page.locator('.head__acts .ibtn').first().click()
    await app.page.waitForTimeout(800)
    await app.page.getByText('取消', { exact: true }).click()
    await app.page.waitForTimeout(600)
    await expect(app.page).not.toHaveURL(/\/pages\/search\/search/)
  })
})
