/**
 * mock 实现：与真实接口同名同签名，只是不落网络。
 * 数据源复用 @/mock 的常量，但内部拷贝一份可变副本，避免页面改动污染原始常量（e2e 依赖原始文本）。
 * 关掉 mock：在 .env.local 写 VITE_USE_MOCK=false，同签名会走真实 /api/im/*。
 */
import {
  COMMON_APPS,
  DEPTS,
  DINGS_IN,
  DINGS_OUT,
  ME,
  MESSAGES,
  NOTICES,
  QUICK_ACTIONS,
  SESSIONS,
} from '@/mock'
import type { AppItem, Dept, DingItem, LoginResult, Msg, Notice, OrgMember, Session, UserProfile } from './types'

function clone<T>(v: T): T {
  return JSON.parse(JSON.stringify(v)) as T
}

const wait = (ms = 220) => new Promise<void>((r) => setTimeout(r, ms))

function withIds(list: DingItem[], prefix: string): DingItem[] {
  return clone(list).map((d, i) => ({ ...d, id: `${prefix}-${i + 1}` })) as DingItem[]
}

function mapMe(): UserProfile {
  return {
    id: 'me',
    nickname: ME.name,
    avatar: ME.avatar,
    dept: ME.dept,
    title: ME.title,
    email: ME.account,
  }
}

let sessions: Session[] = clone(SESSIONS)
let messages: Record<string, Msg[]> = {}
let dingsIn: DingItem[] = withIds(DINGS_IN, 'in')
let dingsOut: DingItem[] = withIds(DINGS_OUT, 'out')
let notices: Notice[] = clone(NOTICES)
let seq = 1000

function nowTime() {
  const d = new Date()
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function ensureConv(convId: string | number) {
  const key = String(convId)
  if (!messages[key]) messages[key] = clone(MESSAGES)
  return messages[key]
}

export const mockApi = {
  async login(username: string, password: string): Promise<LoginResult> {
    await wait(400)
    if (!username.trim() || !password.trim()) throw new Error('账号和密码不能为空')
    if (password.length < 6) throw new Error('密码至少 6 位')
    return { token: 'mock-token-' + Date.now(), user: mapMe() }
  },

  async logout(): Promise<void> {
    await wait(120)
    return
  },

  async me(): Promise<UserProfile> {
    await wait(120)
    return mapMe()
  },

  async sessionList(): Promise<Session[]> {
    await wait()
    return clone(sessions)
  },

  async markRead(convId: string | number): Promise<void> {
    await wait(80)
    const s = sessions.find((x) => String(x.id) === String(convId))
    if (s) s.unread = 0
  },

  async sessionPatch(convId: string | number, patch: Partial<Session>): Promise<Session> {
    await wait(80)
    const s = sessions.find((x) => String(x.id) === String(convId))
    if (!s) throw new Error('会话不存在')
    Object.assign(s, patch)
    return clone(s)
  },

  async messageList(convId: string | number): Promise<Msg[]> {
    await wait()
    return clone(ensureConv(convId))
  },

  async sendMessage(convId: string | number, text: string, extra: Partial<Msg> = {}): Promise<Msg> {
    await wait(120)
    const list = ensureConv(convId)
    const type = extra.type ?? 'text'
    const msg: Msg = {
      id: ++seq,
      mine: true,
      type,
      text,
      time: nowTime(),
      readCount: '0/8',
      ...extra,
    }
    list.push(msg)
    const s = sessions.find((x) => String(x.id) === String(convId))
    if (s) {
      s.summary =
        type === 'image' ? '[图片]' : type === 'file' ? `[文件] ${extra.fileName ?? text}` : text
      s.time = msg.time as string
    }
    return clone(msg)
  },

  async recallMessage(convId: string | number, msgId: string | number): Promise<void> {
    await wait(120)
    const list = ensureConv(convId)
    const idx = list.findIndex((x) => String(x.id) === String(msgId))
    if (idx >= 0) list.splice(idx, 1)
  },

  async depts(): Promise<Dept[]> {
    await wait()
    return clone(DEPTS)
  },

  async members(): Promise<OrgMember[]> {
    await wait()
    const out: OrgMember[] = []
    DEPTS.forEach((d: any) => {
      ;(d.members || []).forEach((m: any) => {
        out.push({ name: m.name, title: m.title || '', dept: d.name, phone: m.phone || '' })
      })
    })
    return out
  },

  async dingInbox(): Promise<DingItem[]> {
    await wait()
    return clone(dingsIn)
  },

  async dingOutbox(): Promise<DingItem[]> {
    await wait()
    return clone(dingsOut)
  },

  async confirmDing(id: string | number): Promise<void> {
    await wait(120)
    const d = dingsIn.find((x: any) => String(x.id) === String(id))
    if (d) {
      ;(d as any).status = 'done'
      ;(d as any).statusText = '已确认'
    }
  },

  async noticeList(): Promise<Notice[]> {
    await wait()
    return clone(notices)
  },

  async readAllNotice(): Promise<void> {
    await wait(100)
    notices.forEach((n: any) => (n.unread = false))
  },

  async apps(): Promise<{ common: AppItem[]; quick: AppItem[] }> {
    await wait()
    return { common: clone(COMMON_APPS), quick: clone(QUICK_ACTIONS) }
  },
}

/** 单测/调试用：把 mock 状态重置回初始数据 */
export function resetMockState() {
  sessions = clone(SESSIONS)
  messages = {}
  dingsIn = withIds(DINGS_IN, 'in')
  dingsOut = withIds(DINGS_OUT, 'out')
  notices = clone(NOTICES)
}
