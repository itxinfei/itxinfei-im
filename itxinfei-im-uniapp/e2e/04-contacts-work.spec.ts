import { test, expect } from './fixtures'

test.describe('通讯录', () => {
  test('5 个部门，默认展开一部门显示 8 人', async ({ app }) => {
    await app.open('')
    await app.tab('通讯录')
    await expect(app.page.locator('.row--dept')).toHaveCount(5)
    expect(await app.page.locator('.member').count(), '默认展开成员数').toBe(8)
    expect(await app.overflowX()).toBe(0)
  })

  test('折叠已展开部门后成员列表清空，再次点击恢复', async ({ app }) => {
    await app.open('')
    await app.tab('通讯录')
    const expanded = app.page.locator('.row--dept').first()
    await expanded.click()
    await app.page.waitForTimeout(400)
    expect(await app.page.locator('.member').count()).toBe(0)
    await expanded.click()
    await app.page.waitForTimeout(400)
    expect(await app.page.locator('.member').count()).toBe(8)
  })

  test('成员行含姓名、职位、手机号', async ({ app }) => {
    await app.open('')
    await app.tab('通讯录')
    const m = app.page.locator('.member').first()
    await expect(m.locator('.member__name')).not.toBeEmpty()
    await expect(m.locator('.member__title')).not.toBeEmpty()
    await expect(m.locator('.member__phone')).toHaveText(/^\d{3}\*{4}\d{4}$/)
  })

  test('点击成员进入个人资料，姓名与所点成员一致', async ({ app }) => {
    await app.open('')
    await app.tab('通讯录')
    const name = (await app.page.locator('.member__name').first().textContent())!.trim()
    await app.page.locator('.member').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/profile\/profile/)
    await expect(app.page.locator('.hero__name')).toHaveText(name)
  })
})

test.describe('工作台', () => {
  test('打卡卡显示时间与状态，按钮可切换上下班', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    const btn = app.page.locator('.punch__btn-txt')
    await expect(btn).toHaveText('下班打卡')
    await expect(app.page.locator('.punch__time')).toHaveText(/^\d{2}:\d{2}$/)
    await app.page.locator('.punch__btn').click()
    await app.page.waitForTimeout(500)
    await expect(btn).toHaveText('上班打卡')
    await expect(app.page.locator('.punch__time')).toHaveText('18:06')
  })

  test('常用应用 8 个，与快捷操作不重复', async ({ app }) => {
    await app.open('')
    await app.tab('工作台')
    expect(await app.page.locator('.apps__item').count(), '常用应用数量').toBe(8)
    expect(await app.page.locator('.quick__item').count(), '快捷入口数量').toBe(4)

    const quick = await app.page.locator('.quick__label').allTextContents()
    const apps = await app.page.locator('.apps__label').allTextContents()
    expect(apps, '同一屏上下不能出现同一入口两遍').toEqual(
      expect.arrayContaining(['邮箱', '日历', '文档']),
    )
    expect(apps).not.toEqual(expect.arrayContaining(quick))
    expect(await app.overflowX()).toBe(0)
  })
})

test.describe('DING', () => {
  test('收到的/发出的切换后列表内容不同', async ({ app }) => {
    await app.open('')
    await app.tab('DING')
    const titles = () => app.page.locator('.ding__title').allTextContents()
    const within = await titles()
    expect(within.length, '收到的 DING 数量').toBe(3)
    await app.page.locator('.seg__item').nth(1).click()
    await app.page.waitForTimeout(400)
    const sent = await titles()
    expect(sent.length, '发出的 DING 数量').toBe(2)
    expect(sent).not.toEqual(within)
  })
})
