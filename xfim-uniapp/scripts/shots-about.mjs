import { chromium } from 'playwright'

const OUT =
  'C:/Users/itxinfei/AppData/Local/Doubao/User Data/Profile 5/.doubao/agent_mode/workspace/.sessions/38455645260504834/agents/m_0cwelgxCv2K/shots'
const BASE = 'http://127.0.0.1:5175'

const browser = await chromium.launch({ channel: 'chrome' })

async function run(scheme, files) {
  const ctx = await browser.newContext({
    viewport: { width: 390, height: 844 },
    deviceScaleFactor: 2,
    colorScheme: scheme,
  })
  const page = await ctx.newPage()
  for (const f of files) {
    await page.goto('about:blank')
    await page.goto(`${BASE}/#${f[0]}`, { waitUntil: 'networkidle' })
    await page.waitForTimeout(900)
    if (f[2]) await f[2](page)
    await page.waitForTimeout(500)
    await page.screenshot({ path: `${OUT}/${f[1]}.png` })
    console.log('ok', f[1])
  }
  await ctx.close()
}

await run('light', [
  ['/pages/about/about', 'ab-1-about'],
  ['/pages/security/security', 'ab-2-security'],
  ['/pages/doc/doc?type=oss', 'ab-3-oss'],
  ['', 'ab-4-my', async (p) => {
    await p.getByText('我的', { exact: true }).last().click()
    await p.waitForTimeout(700)
  }],
])

await run('dark', [
  ['/pages/about/about', 'ab-5-about-dark'],
  ['/pages/security/security', 'ab-6-security-dark'],
])

await browser.close()
