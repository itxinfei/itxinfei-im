import { test, expect } from './fixtures'

test.describe('聊天设置', () => {
  test('群聊显示 8 位成员 + 添加位，群名称与公告为真实值', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    expect(await app.page.locator('.members__item').count(), '成员格总数（8 人 + 添加）').toBe(9)
    await expect(app.page.locator('.members__name').last()).toHaveText('添加')
    const rows = await app.page.locator('.row').evaluateAll((els) =>
      els.slice(0, 2).map((e) => [
        e.querySelector('.row__label')?.textContent?.trim(),
        e.querySelector('.row__value')?.textContent?.trim(),
      ]),
    )
    expect(rows[0]).toEqual(['群名称', '产品需求评审群'])
    expect(rows[1]).toEqual(['群公告', '本周五 16:00 需求评审，全员参加'])
    expect(await app.overflowX()).toBe(0)
  })

  test('单聊不显示成员区，也不出现群名称与群公告', async ({ app }) => {
    await app.open('/pages/settings/settings?id=1')
    await expect(app.page.locator('.members')).toHaveCount(0)
    expect(await app.page.getByText('群名称', { exact: true }).count(), '单聊不该有群名称').toBe(0)
    expect(await app.page.getByText('群公告', { exact: true }).count(), '单聊不该有群公告').toBe(0)
    expect(await app.page.locator('.x-switch').count(), '单聊仍有三个开关').toBe(3)
  })

  test('开关点一下真的切换：class 与滑块位移都变化', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    const sw = app.page.locator('.x-switch').first()
    const knobX = () =>
      sw.locator('.x-switch__knob').evaluate((el) => {
        const t = getComputedStyle(el).transform
        if (t === 'none') return 0
        const m = t.match(/matrix\(([^)]+)\)/)
        return m ? +(+m[1].split(',')[4]).toFixed(2) : NaN
      })

    expect(await sw.getAttribute('class'), '初始应为关闭').not.toContain('x-switch--on')
    const x0 = await knobX()
    expect(x0, '关闭态滑块位移').toBe(0)

    await sw.click()
    await app.page.waitForTimeout(400)
    expect(await sw.getAttribute('class'), '点击后应开启').toContain('x-switch--on')
    const x1 = await knobX()
    expect(x1, '开启态滑块位移应为 36rpx ≈ 18.72px').toBeCloseTo(18.72, 1)
  })

  test('清空聊天记录先弹确认，取消不改状态', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    await app.page.getByText('清空聊天记录', { exact: true }).click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.uni-modal')).toBeVisible()
    await expect(app.page.locator('.uni-modal')).toContainText('清空')
    await app.page.locator('.uni-modal').getByText('取消').click()
    await app.page.waitForTimeout(500)
    // uni-app 的 modal 关闭是宿主 display:none，DOM 保留，因此断言不可见而非移除
    await expect(app.page.locator('.uni-modal'), '取消后弹窗应关闭').toBeHidden()
  })

  test('点成员进入个人资料', async ({ app }) => {
    await app.open('/pages/settings/settings?id=0')
    const name = (await app.page.locator('.members__name').first().textContent())!.trim()
    await app.page.locator('.members__item').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/profile\/profile/)
    await expect(app.page.locator('.hero__name')).toHaveText(name)
  })
})

test.describe('个人资料', () => {
  test('6 行字段值全部为真实数据', async ({ app }) => {
    await app.open('/pages/profile/profile?name=张三')
    await expect(app.page.locator('.hero__name')).toHaveText('张三')
    await expect(app.page.locator('.hero__sub')).toHaveText('产品设计部 · 产品经理')
    const kv = await app.page.locator('.kv').evaluateAll((els) =>
      els.map((e) => [
        e.querySelector('.kv__k')?.textContent?.trim(),
        e.querySelector('.kv__v')?.textContent?.trim(),
      ]),
    )
    expect(kv).toEqual([
      ['手机', '138****1024'],
      ['邮箱', 'xf-1097@xinfei.com'],
      ['部门', '产品设计部'],
      ['职位', '产品经理'],
      ['工号', 'XF-1097'],
      ['汇报给', '徐静'],
    ])
    // 邮箱必须由工号派生，避免两处各写一套假数据后漂移
    const mail = kv.find((r) => r[0] === '邮箱')![1]
    const empNo = kv.find((r) => r[0] === '工号')![1]
    expect(mail).toBe(`${empNo.toLowerCase()}@xinfei.com`)
  })

  test('共同群组 4 个并显示计数', async ({ app }) => {
    await app.open('/pages/profile/profile?name=张三')
    await expect(app.page.locator('.sechead__sub')).toHaveText('4 个')
    expect(await app.page.locator('.chip').count()).toBe(4)
  })

  test('发消息按钮跳转到聊天页', async ({ app }) => {
    await app.open('/pages/profile/profile?name=张三')
    await app.page.getByText('发消息', { exact: true }).click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/chat\/chat\?id=\d+/)
  })
})

test.describe('设置', () => {
  test('四组设置齐全，11 行、7 个开关', async ({ app }) => {
    await app.open('/pages/preferences/preferences')
    await expect(app.page.locator('.sechead__txt')).toHaveText(['消息通知', '隐私', '通用', '关于'])
    expect(await app.page.locator('.row').count(), '设置行数').toBe(11)
    expect(await app.page.locator('.x-switch').count(), '开关数').toBe(7)
    await expect(app.page.getByText('v8.2.0')).toBeVisible()
  })

  test('清除缓存有二次确认，确认后缓存显示归零', async ({ app }) => {
    await app.open('/pages/preferences/preferences')
    await app.page.getByText('清除缓存', { exact: true }).click()
    await app.page.waitForTimeout(500)
    await expect(app.page.locator('.uni-modal')).toBeVisible()
    await app.page.locator('.uni-modal').getByText('确定').click()
    await app.page.waitForTimeout(600)
    await expect(app.page.locator('.uni-modal')).toBeHidden()
    await expect(app.page.getByText('0 B', { exact: true })).toBeVisible()
  })

  test('关于入口收进设置页，点进去落到真实关于页', async ({ app }) => {
    await app.open('/pages/preferences/preferences')
    await app.page.locator('.row__label').filter({ hasText: '关于 心飞IM' }).click()
    await app.page.waitForTimeout(700)
    expect(app.page.url()).toContain('pages/about/about')
  })
})

test.describe('我的页入口', () => {
  test('只剩一个「设置」，不再三个入口各自跳同一页', async ({ app }) => {
    await app.open('')
    await app.tab('我的')
    await expect(app.page.locator('.row__label:visible')).toHaveText([
      '个人资料',
      '账号与安全',
      '设置',
      '帮助与反馈',
      '关于 心飞IM',
    ])
  })
})
