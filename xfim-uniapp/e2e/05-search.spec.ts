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

  test('聊天记录结果以会话身份出现，点进去进对应会话', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('评审')
    // 250ms 防抖 + mock 两次 220ms 等待：固定等 500ms 会抢在结果回来前断言
    await expect(app.page.locator('.row--msg').first()).toBeVisible({ timeout: 6000 })
    const rows = app.page.locator('.row--msg')
    expect(await rows.count(), '聊天记录应有命中').toBeGreaterThan(0)
    // 同一会话只回一条；不同会话可以各自命中，不再要求全局只有一行
    const target = rows.filter({ hasText: '产品需求评审群' }).first()
    await expect(target.locator('.row__name')).toHaveText('产品需求评审群')
    await expect(target.locator('.row__desc')).toContainText('需求评审会')
    expect(
      await target.locator('.x-icon').count(),
      '结果行尾都要有同一个箭头，不能只有联系人组有',
    ).toBe(1)

    await target.click()
    await app.page.waitForTimeout(900)
    await expect(app.page).toHaveURL(/\/pages\/chat\/chat\?id=0/)
  })

  test('命中文件消息时摘要不能只剩发送者加冒号', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('1122')
    await app.page.waitForTimeout(500)
    const desc = app.page.locator('.row--msg').first().locator('.row__desc')
    await expect(desc).toContainText('王五：')
    await expect(desc).toContainText('[文件] 评审纪要-1122.docx')
  })

  test('清空输入后回到历史与最近会话', async ({ app }) => {
    await app.open('/pages/search/search')
    await app.page.locator('.sb__input input').fill('评审')
    await app.page.waitForTimeout(400)
    await app.page.locator('.sb__clear').click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.row--msg')).toHaveCount(0)
    expect(await app.page.locator('.row').count(), '回到最近会话 3 条').toBe(3)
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
