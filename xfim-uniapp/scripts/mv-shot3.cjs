const { chromium } = require('playwright')

const OUT =
  'C:/Users/itxinfei/AppData/Local/Doubao/User Data/Profile 5/.doubao/agent_mode/workspace/.sessions/38455645260504834/agents/m_0cwelgxCv2K/shots'
const BASE = 'http://127.0.0.1:5175/#/'

;(async () => {
  const b = await chromium.launch({ channel: 'chrome' })
  const page = await b.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2 })

  // 消息列表 -> 第一条会话
  await page.goto(BASE + 'pages/index/index', { waitUntil: 'networkidle' })
  await page.waitForTimeout(1300)
  await page.locator('text=产品需求评审群').first().click()
  await page.waitForTimeout(1200)
  console.log('url', page.url())
  await page.screenshot({ path: `${OUT}/mv-chat.png` })

  // 设置页
  await page.goto(BASE + 'pages/settings/settings', { waitUntil: 'networkidle' })
  await page.waitForTimeout(1000)
  await page.screenshot({ path: `${OUT}/mv-settings.png` })

  await b.close()
  console.log('ok')
})().catch((e) => console.log('ERR', e && e.message))
