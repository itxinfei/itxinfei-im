import { defineConfig } from '@playwright/test'

/**
 * itxinfei-im-uniapp 端到端回归配置
 *
 * 选型：Playwright Test —— 真实浏览器 + 真机尺寸模拟（390×844 / DPR2 / touch），
 * 断言基于 getBoundingClientRect 与 computedStyle 的真实值，可挂 CI。
 * 本机已装 Chrome，用 channel:'chrome' 跳过内核下载。
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 45_000,
  expect: { timeout: 8_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }],
  ],
  use: {
    baseURL: process.env.ITXINFEI_IM_BASE ?? 'http://127.0.0.1:5175',
    channel: 'chrome',
    viewport: { width: 390, height: 844 },
    deviceScaleFactor: 2,
    isMobile: true,
    hasTouch: true,
    locale: 'zh-CN',
    actionTimeout: 15_000,
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  // 默认跑 dev 源码；设置 ITXINFEI_IM_BASE 时改为验证已构建的 dist 产物
  webServer: process.env.ITXINFEI_IM_BASE
    ? {
        command: 'node scripts/serve-dist.mjs 5176',
        url: 'http://127.0.0.1:5176',
        reuseExistingServer: true,
        timeout: 60_000,
      }
    : {
        command: 'npm run dev:h5',
        url: 'http://127.0.0.1:5175',
        reuseExistingServer: true,
        timeout: 150_000,
      },
})
