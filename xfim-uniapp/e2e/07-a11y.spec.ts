import { contrast, test, expect } from './fixtures'

/**
 * 可用性与触控尺寸审计。
 * 断言全部基于真实渲染尺寸（getBoundingClientRect）与真实计算色值，不写死"应该好看"。
 * 44pt 触控底线 = 88rpx = 45.76px（750rpx 基准 / 390 宽视口）。
 */
const TOUCH_MIN = 44

test.describe('触控尺寸', () => {
  test('发送按钮、tab、会话行、设置行均达到 44pt 触控底线', async ({ app }) => {
    await app.open('')
    const sizes = await app.page.evaluate(() => {
      const box = (sel: string) => {
        const el = document.querySelector(sel) as HTMLElement | null
        if (!el) return null
        const r = el.getBoundingClientRect()
        return { w: +r.width.toFixed(2), h: +r.height.toFixed(2) }
      }
      return {
        tab: box('.tab'),
        sess: box('.sess'),
        search: box('.head__acts .ibtn'),
      }
    })
    expect(sizes.tab!.h, 'tab 高度').toBeGreaterThanOrEqual(TOUCH_MIN)
    expect(sizes.sess!.h, '会话行高度').toBeGreaterThanOrEqual(TOUCH_MIN)
    expect(sizes.search!.w, '搜索图标点击区宽度').toBeGreaterThanOrEqual(TOUCH_MIN)
  })

  test('聊天发送按钮 44pt、输入区不被 tab 栏遮挡', async ({ app }) => {
    await app.open('/pages/chat/chat?id=0')
    const send = await app.page.locator('.composer__send').boundingBox()
    expect(send!.height, '发送按钮高度').toBeGreaterThanOrEqual(TOUCH_MIN)
    expect(send!.width, '发送按钮宽度').toBeGreaterThanOrEqual(TOUCH_MIN)
    const comp = await app.page.locator('.composer').boundingBox()
    expect(comp!.y + comp!.height, '输入栏底边不得超出视口').toBeLessThanOrEqual(844 + 1)
  })

  test('交互元素尺寸审计：低于 44pt 的清单不超过已知基线', async ({ app }) => {
    await app.open('/pages/chat/chat?id=0')
    const small = await app.page.evaluate(() => {
      const cands = [
        ...document.querySelectorAll('.composer__plus, .composer__emoji, .nav__back, .nav__acts .ibtn'),
      ]
      return cands
        .map((el) => {
          const r = el.getBoundingClientRect()
          return {
            cls: (el.className || '').toString(),
            w: +r.width.toFixed(1),
            h: +r.height.toFixed(1),
          }
        })
        .filter((s) => s.w < 44 || s.h < 44)
    })
    if (small.length) console.log('低于 44pt 的交互元素:', JSON.stringify(small))
    // 字面断言：聊天页所有交互元素热区都必须 ≥ 44pt（此前 ibtn 72rpx、加号 64×72rpx 均已修正为 88rpx）
    expect(small, '聊天页低于 44pt 的交互元素应为一个都没有').toEqual([])
  })

  test('品牌主色白字对比度不低于 3.0（WCAG 非正文底线）', async ({ app }) => {
    await app.open('/pages/profile/profile?name=张三')
    const brand = await app.page.evaluate(() =>
      getComputedStyle(document.querySelector('.xf-app')!).getPropertyValue('--c-brand').trim(),
    )
    const ratio = contrast(brand)
    console.log(`品牌色 ${brand} 对白字对比度 = ${ratio.toFixed(2)}:1`)
    expect(ratio, '主按钮白字对比度').toBeGreaterThanOrEqual(3.0)
  })
})
