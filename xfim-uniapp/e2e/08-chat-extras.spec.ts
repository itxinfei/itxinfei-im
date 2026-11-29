import { test, expect } from './fixtures'

/**
 * 补齐的交互：表情面板、长按消息菜单、图片预览、进会话清未读。
 * 长按在 H5 用 contextmenu（右键）触发，与移动端 @longpress 共用同一个入口函数。
 */
const CHAT = '/pages/chat/chat?id=0'

test.describe('表情面板', () => {
  test('打开后 45 个表情，点选插入输入框，再点关闭', async ({ app }) => {
    await app.open(CHAT)
    await app.page.locator('.composer__emoji').click()
    await expect(app.page.locator('.emoji')).toBeVisible()
    expect(await app.page.locator('.emoji__item').count(), '表情数量（5 行 × 9 列）').toBe(45)

    const emoji = (await app.page.locator('.emoji__item').nth(2).textContent())!.trim()
    await app.page.locator('.emoji__item').nth(2).click()
    await app.page.waitForTimeout(400)
    // uni 的 textarea 是组件包裹，程序写入后原生 value 同步有延迟，这里用"发出去的内容"做端到端验证更可靠
    await expect(app.page.locator('.composer__send'), '输入框应变为可发送态').toHaveClass(/composer__send--on/)
    await app.page.locator('.composer__send').click()
    await app.page.waitForTimeout(600)
    await expect(app.page.locator('.bubble__txt').last(), '发出内容应为点选的表情').toHaveText(emoji)
    const value = await app.page.locator('.uni-textarea-textarea').inputValue()
    expect(value, '发送后输入框应清空').toBe('')

    // 发送时面板自动收起；再点两次验证手动开关
    await expect(app.page.locator('.emoji'), '发送后面板应自动收起').toHaveCount(0)
    await app.page.locator('.composer__emoji').click()
    await expect(app.page.locator('.emoji')).toBeVisible()
    await app.page.locator('.composer__emoji').click()
    await expect(app.page.locator('.emoji')).toHaveCount(0)
  })

  test('表情面板与加号面板互斥', async ({ app }) => {
    await app.open(CHAT)
    await app.page.locator('.composer__plus').click()
    await expect(app.page.locator('.plus')).toBeVisible()
    await app.page.locator('.composer__emoji').click()
    await expect(app.page.locator('.plus')).toHaveCount(0)
    await expect(app.page.locator('.emoji')).toBeVisible()
    await app.page.locator('.composer__plus').click()
    await expect(app.page.locator('.emoji')).toHaveCount(0)
    await expect(app.page.locator('.plus')).toBeVisible()
  })

  test('表情面板不挤压输入栏，输入栏仍在视口内', async ({ app }) => {
    await app.open(CHAT)
    await app.page.locator('.composer__emoji').click()
    await app.page.waitForTimeout(400)
    const composer = await app.page.locator('.composer').boundingBox()
    expect(composer!.y + composer!.height, '输入栏底边').toBeLessThanOrEqual(845)
    expect(await app.overflowX()).toBe(0)
  })
})

test.describe('消息长按菜单', () => {
  test('打开菜单含复制/转发/删除，点删除后消息少一条', async ({ app }) => {
    await app.open(CHAT)
    const before = await app.page.locator('.mrow').count()
    await app.page.locator('.bubble').first().click({ button: 'right' })
    await expect(app.page.locator('.acts')).toBeVisible()
    await expect(app.page.locator('.acts__card .acts__txt')).toHaveText([
      '回复', '复制', '转发', '删除',
    ])

    await app.page.getByText('删除', { exact: true }).click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.acts')).toHaveCount(0)
    expect(await app.page.locator('.mrow').count(), '删除后条数').toBe(before - 1)
  })

  test('自己的消息菜单多出撤回，撤回后消息少一条', async ({ app }) => {
    await app.open(CHAT)
    const before = await app.page.locator('.mrow').count()
    await app.page.locator('.bubble--mine').first().click({ button: 'right' })
    await expect(app.page.locator('.acts__card .acts__txt')).toHaveText([
      '回复', '复制', '转发', '撤回', '删除',
    ])
    await app.page.getByText('撤回', { exact: true }).click()
    await app.page.waitForTimeout(500)
    expect(await app.page.locator('.mrow').count(), '撤回后条数').toBe(before - 1)
  })

  test('取消关闭菜单且不删消息', async ({ app }) => {
    await app.open(CHAT)
    const before = await app.page.locator('.mrow').count()
    await app.page.locator('.bubble').first().click({ button: 'right' })
    await expect(app.page.locator('.acts')).toBeVisible()
    await app.page.getByText('取消', { exact: true }).click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.acts')).toHaveCount(0)
    expect(await app.page.locator('.mrow').count()).toBe(before)
  })
})

test.describe('图片预览', () => {
  test('点图片全屏预览并显示说明，点关闭退出', async ({ app }) => {
    await app.open(CHAT)
    const cap = (await app.page.locator('.imgmsg__cap').first().textContent())!.trim()
    await app.page.locator('.imgmsg').first().click()
    await expect(app.page.locator('.viewer')).toBeVisible()
    await expect(app.page.locator('.viewer__cap')).toHaveText(cap)
    await app.page.locator('.viewer__close').click()
    await app.page.waitForTimeout(400)
    await expect(app.page.locator('.viewer')).toHaveCount(0)
  })
})

test.describe('未读清零', () => {
  test('进入会话再返回，列表未读徽标消失', async ({ app }) => {
    await app.open('')
    const row = app.page.locator('.sess').filter({ hasText: '产品需求评审群' })
    await expect(row.locator('.sess__unread-txt'), '进入前未读应为 3').toHaveText('3')

    await row.click()
    await app.page.waitForTimeout(900)
    await app.page.locator('.nav__back').click()
    await app.page.waitForTimeout(900)

    await expect(row.locator('.sess__unread-txt'), '返回后未读徽标应消失').toHaveCount(0)
    // 未读筛选条数也应同步减少
    await app.page.locator('.fchip').filter({ hasText: '未读' }).first().click()
    await app.page.waitForTimeout(400)
    expect(await app.page.locator('.sess').count(), '未读筛选剩余条数').toBe(4)
  })
})
