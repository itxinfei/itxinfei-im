import { test as base, expect, type Page } from '@playwright/test'

export type App = {
  page: Page
  /** 打开某个 hash 路由，等页面稳定 */
  open: (hash?: string) => Promise<void>
  /** 点击底部 tab（按文本精确匹配） */
  tab: (name: string) => Promise<void>
  /** 横向溢出像素（应为 0） */
  overflowX: () => Promise<number>
}

export const test = base.extend<{ app: App; errors: string[]; guard: void }>({
  errors: async ({ page }, use) => {
    const list: string[] = []
    page.on('pageerror', (e) => list.push('[pageerror] ' + e.message))
    page.on('console', (m) => {
      if (m.type() === 'error') list.push('[console] ' + m.text())
    })
    await use(list)
  },

  app: async ({ page }, use) => {
    const open = async (hash = '') => {
      await page.goto('/#' + hash, { waitUntil: 'networkidle' })
      await page.waitForTimeout(800)
    }
    const tab = async (name: string) => {
      await page.getByText(name, { exact: true }).last().click()
      await page.waitForTimeout(500)
    }
    const overflowX = async () =>
      page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
    await use({ page, open, tab, overflowX })
  },

  /** 每个用例结束后断言：不得有任何 pageerror / console error */
  guard: [
    async ({ errors }, use) => {
      await use()
      expect(errors, '页面不应产生运行期错误（console error / pageerror）').toEqual([])
    },
    { auto: true },
  ],
})

export { expect }

/** 取元素某个 CSS 属性的真实计算值 */
export async function css(page: Page, selector: string, prop: string): Promise<string> {
  return page.locator(selector).first().evaluate(
    (el, p) => getComputedStyle(el as HTMLElement).getPropertyValue(p as string),
    prop,
  )
}

/** 十六进制色 + 白字的对比度（WCAG） */
export function contrast(hex: string, on = '#ffffff'): number {
  const lum = (h: string) => {
    const c = h.replace('#', '')
    const [r, g, b] = [0, 2, 4].map((i) => parseInt(c.slice(i, i + 2), 16) / 255)
    const f = (v: number) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4)
    return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)
  }
  const a = lum(hex)
  const b = lum(on)
  const [hi, lo] = a > b ? [a, b] : [b, a]
  return (hi + 0.05) / (lo + 0.05)
}
