import { test, expect } from './fixtures'

const CHAT = '/pages/chat/chat?id=0'

/** 逐条测量：头像顶边与气泡顶边的差值（用户反复强调的硬规范） */
async function avatarBubbleDiffs(page: import('@playwright/test').Page): Promise<number[]> {
  return page.evaluate(() => {
    const out: number[] = []
    document.querySelectorAll('.mrow').forEach((row) => {
      const av = row.querySelector('.mrow__av, .mrow__av-self')
      const bubble = row.querySelector('.bubble')
      if (!av || !bubble) return
      out.push(+(bubble.getBoundingClientRect().top - av.getBoundingClientRect().top).toFixed(2))
    })
    return out
  })
}

test.describe('聊天页 · 布局硬规范', () => {
  test('每条带头像的消息：头像顶边与气泡顶边差值必须为 0', async ({ app }) => {
    await app.open(CHAT)
    const diffs = await avatarBubbleDiffs(app.page)
    expect(diffs.length, '带头像的消息条数').toBe(7)
    for (const [i, d] of diffs.entries()) {
      expect(Math.abs(d), `第 ${i + 1} 条消息头像/气泡顶边错位 ${d}px`).toBeLessThanOrEqual(0.5)
    }
  })

  test('己方头像贴在消息体外侧，不越出视口也不压住气泡', async ({ app }) => {
    await app.open(CHAT)
    const rows = await app.page.evaluate(() => {
      const iw = window.innerWidth
      return [...document.querySelectorAll('.mrow--mine')].map((row) => {
        const av = row.querySelector('.mrow__av-self')!.getBoundingClientRect()
        const body = row.querySelector('.mbody')!.getBoundingClientRect()
        return {
          avRight: +av.right.toFixed(1),
          gap: +(av.left - body.right).toFixed(1),
          iw,
          bodyScroll: document.body.scrollWidth,
        }
      })
    })
    expect(rows.length, '己方消息条数').toBeGreaterThan(0)
    for (const [i, r] of rows.entries()) {
      expect(r.avRight, `第 ${i + 1} 条己方头像右边界`).toBeLessThanOrEqual(r.iw)
      expect(r.gap, `第 ${i + 1} 条头像与消息体间距`).toBeGreaterThanOrEqual(7)
      expect(r.bodyScroll, '页面不许因头像产生横向滚动').toBe(r.iw)
    }
  })

  test('他人消息昵称行独立在气泡上方，自己消息无昵称行', async ({ app }) => {
    await app.open(CHAT)
    const rowGeo = await app.page.evaluate(() => {
      const out: { mine: boolean; sys: boolean; hasSrow: boolean; srowH: number; name: string }[] = []
      document.querySelectorAll('.mrow').forEach((row) => {
        const mine = row.classList.contains('mrow--mine')
        const sys = row.classList.contains('mrow--sys')
        const srow = row.querySelector('.mbody__srow') as HTMLElement | null
        const name = row.querySelector('.mbody__name')?.textContent?.trim() ?? ''
        out.push({ mine, sys, hasSrow: !!srow, srowH: srow ? +srow.getBoundingClientRect().height.toFixed(1) : 0, name })
      })
      return out
    })
    const theirs = rowGeo.filter((r) => !r.mine && !r.sys)
    const mine = rowGeo.filter((r) => r.mine)
    expect(theirs.length).toBeGreaterThan(0)
    expect(mine.length).toBeGreaterThan(0)

    for (const r of theirs) {
      expect(r.hasSrow, '他人消息必须有昵称行').toBe(true)
      expect(r.name.length, '昵称不得为空').toBeGreaterThan(0)
      expect(r.srowH, '昵称行高度应为 40rpx ≈ 20.8px').toBeCloseTo(20.8, 0)
    }
    for (const r of mine) expect(r.hasSrow, '自己的消息不应有昵称行').toBe(false)
  })

  test('系统消息整行居中且不渲染头像', async ({ app }) => {
    await app.open(CHAT)
    await expect(app.page.locator('.mrow--sys')).toHaveCount(1)
    const sys = app.page.locator('.mrow--sys')
    await expect(sys.locator('.x-av')).toHaveCount(0)
    await expect(sys.locator('.bubble')).toHaveCount(0)
    const box = await sys.boundingBox()
    expect(Math.abs(box!.x + box!.width / 2 - 390 / 2)).toBeLessThanOrEqual(2)
  })

  test('气泡尖角：他人左上、自己右上为 8rpx，其余 24rpx', async ({ app }) => {
    await app.open(CHAT)
    const radii = await app.page.evaluate(() => {
      const b = document.querySelector('.bubble') as HTMLElement
      const m = document.querySelector('.bubble--mine') as HTMLElement
      const cs = (el: HTMLElement) => {
        const s = getComputedStyle(el)
        return [s.borderTopLeftRadius, s.borderTopRightRadius, s.borderBottomLeftRadius, s.borderBottomRightRadius].map(
          (v) => +parseFloat(v).toFixed(2),
        )
      }
      return { theirs: cs(b), mine: cs(m) }
    })
    // 8rpx ≈ 4.16px，24rpx ≈ 12.48px（750rpx 基准换算，令牌见 itxinfei-im-tokens.scss）
    expect(radii.theirs[0]).toBeCloseTo(4.16, 1)
    expect(radii.theirs[1]).toBeCloseTo(12.48, 1)
    expect(radii.mine[0]).toBeCloseTo(12.48, 1)
    expect(radii.mine[1]).toBeCloseTo(4.16, 1)
  })
})

test.describe('聊天页 · 发送与交互', () => {
  test('空输入点击发送不产生消息', async ({ app }) => {
    await app.open(CHAT)
    const before = await app.page.locator('.mrow').count()
    await app.page.locator('.composer__send').click()
    await app.page.waitForTimeout(400)
    expect(await app.page.locator('.mrow').count()).toBe(before)
  })

  test('输入后发送：消息条数 +1、内容一致、属于自己、不遮挡输入栏', async ({ app }) => {
    await app.open(CHAT)
    const before = await app.page.locator('.mrow').count()
    const text = '自动化回归 ' + Date.now()
    await app.page.locator('.uni-textarea-textarea').fill(text)
    await app.page.locator('.composer__send').click()
    await app.page.waitForTimeout(700)

    expect(await app.page.locator('.mrow').count(), '发送后条数').toBe(before + 1)
    const last = app.page.locator('.mrow').last()
    await expect(last.locator('.bubble__txt')).toHaveText(text)
    await expect(last, '末条应为自己的消息').toHaveClass(/mrow--mine/)

    const bubble = await last.locator('.bubble').boundingBox()
    const composer = await app.page.locator('.composer').boundingBox()
    expect(bubble!.y + bubble!.height, '末条气泡底边不得越过输入栏顶边').toBeLessThanOrEqual(
      composer!.y + 0.5,
    )
  })

  test('输入非空时发送按钮为品牌蓝，空输入时为灰', async ({ app }) => {
    await app.open(CHAT)
    const bg = () =>
      app.page.locator('.composer__send').evaluate((el) => getComputedStyle(el).backgroundColor)
    const empty = await bg()
    await app.page.locator('.uni-textarea-textarea').fill('x')
    await app.page.waitForTimeout(300)
    const filled = await bg()
    expect(empty, '空输入发送按钮').not.toBe(filled)
    expect(filled).toBe('rgb(27, 125, 255)')
  })

  test('加号面板：4 个真实入口且标签与设计一致，可开可关', async ({ app }) => {
    await app.open(CHAT)
    await app.page.locator('.composer__plus').click()
    await expect(app.page.locator('.plus')).toBeVisible()
    expect(await app.page.locator('.plus__item').count()).toBe(4)
    expect(await app.page.locator('.plus__label').allTextContents()).toEqual([
      '相册', '拍摄', '文件', '提及',
    ])
    await app.page.locator('.composer__plus').click()
    await expect(app.page.locator('.plus')).toHaveCount(0)
  })

  test('展开加号面板把消息区压矮后，末条消息仍贴底不被切', async ({ app }) => {
    await app.open(CHAT)
    const scroller = '.msgs .uni-scroll-view-scrollbar-hidden'
    await app.page.locator('.composer__plus').click()
    await app.page.waitForTimeout(700)

    const st = await app.page.locator(scroller).evaluate((el) => ({
      top: el.scrollTop,
      max: el.scrollHeight - el.clientHeight,
    }))
    expect(st.max, '内容应超出视口，这条用例才有意义').toBeGreaterThan(0)
    expect(st.top, '面板展开后必须重新滚到底').toBeCloseTo(st.max, 0)

    const last = app.page.locator('.mrow').last()
    const bubble = await last.locator('.bubble').boundingBox()
    const composer = await app.page.locator('.composer').boundingBox()
    expect(bubble!.y + bubble!.height, '末条气泡不得钻到输入栏下面').toBeLessThanOrEqual(
      composer!.y + 0.5,
    )
  })

  test('多行输入把输入框限在 5 行内，不顶出屏幕', async ({ app }) => {
    await app.open(CHAT)
    const input = app.page.locator('.uni-textarea-textarea')
    await input.fill('很长的一段输入内容，用来验证输入框长高之后的表现。'.repeat(6))
    await app.page.waitForTimeout(700)

    const box = await input.evaluate((el) => {
      const r = el.getBoundingClientRect()
      return {
        max: getComputedStyle(el).maxHeight,
        overflow: getComputedStyle(el).overflowY,
        h: Math.round(r.height),
        bottom: Math.round(r.bottom),
        vh: window.innerHeight,
      }
    })
    expect(box.max, '必须真的限高，否则一路长高会把消息区挤没').toBe('124.8px') // 240rpx
    expect(box.overflow, '超出部分要能内部滚动，不能直接裁掉').toMatch(/auto|scroll/)
    expect(box.h, '高度不越过限高').toBeLessThanOrEqual(126)
    expect(box.bottom, '输入框底边不许超出视口').toBeLessThanOrEqual(box.vh)
  })

  test('图片预览是纯黑底，图片区撑满屏宽', async ({ app }) => {
    await app.open(CHAT)
    await app.page.locator('.imgmsg').first().click()
    await expect(app.page.locator('.viewer')).toBeVisible()
    const v = await app.page.locator('.viewer').evaluate((el) => getComputedStyle(el).backgroundColor)
    expect(v, '预览遮罩必须不透明，否则下面的消息会透出来').toBe('rgb(11, 12, 14)')
    const w = await app.page
      .locator('.viewer__img, .viewer__ph')
      .evaluate((el) => el.getBoundingClientRect().width)
    expect(Math.round(w), '图片区要撑宽，不能是小方块').toBeGreaterThanOrEqual(360)
  })

  test('头部显示会话名、群类型，更多入口进入聊天设置', async ({ app }) => {
    await app.open(CHAT)
    await expect(app.page.locator('.nav__title')).toHaveText('产品需求评审群')
    // 拿不到真实成员数时只写「群聊」；能拿到就写「N 人」，都不能再写假的在线人数
    await expect(app.page.locator('.nav__sub')).toHaveText(/群聊|\d+ 人/)
    await app.page.locator('.nav__acts .ibtn').nth(1).click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/settings\/settings\?id=0/)
  })

  test('单聊头部「在线」是绿的，群聊的人数仍是次要灰', async ({ app }) => {
    await app.page.goto('about:blank')
    await app.open('/pages/chat/chat?id=1')
    await expect(app.page.locator('.nav__sub')).toHaveText('在线')
    expect(
      await app.page.locator('.nav__sub').evaluate((el) => getComputedStyle(el).color),
      '在线状态要用成功色，不能和群聊人数一样灰',
    ).toBe('rgb(0, 180, 42)') // --c-success #00b42a

    // 同一 hash 路由下换 id 不会重跑 onLoad，必须先回空白页再进
    await app.page.goto('about:blank')
    await app.open(CHAT)
    expect(
      await app.page.locator('.nav__sub').evaluate((el) => getComputedStyle(el).color),
      '群聊的人数是次要信息，保持 t-3',
    ).toBe('rgb(134, 144, 156)')
  })

  test('自己的气泡下写「已读 2/8」，元信息不小于 12pt', async ({ app }) => {
    await app.open(CHAT)
    const read = app.page.locator('.mbody__read').first()
    await expect(read).toHaveText('已读 2/8')
    expect(
      await read.evaluate((el) => parseFloat(getComputedStyle(el).fontSize)),
      '已读回执要能看清，24rpx≈12px',
    ).toBeGreaterThanOrEqual(12)
  })

  test('点击他人头像进入个人资料，姓名一致', async ({ app }) => {
    await app.open(CHAT)
    const name = (await app.page.locator('.mbody__name').first().textContent())!.trim()
    await app.page.locator('.mrow__av').first().click()
    await app.page.waitForTimeout(800)
    await expect(app.page).toHaveURL(/\/pages\/profile\/profile/)
    await expect(app.page.locator('.hero__name')).toHaveText(name)
  })
})
