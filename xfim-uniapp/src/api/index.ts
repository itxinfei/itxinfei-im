/**
 * 接口层（唯一出口）。页面只 import 这里。
 *
 * 两条实现路径共享同一签名：
 *  - USE_MOCK = true  → ./mock（本地数据，无网络）
 *  - USE_MOCK = false → 真实 HTTP，路径已按 xfim-im 的实际 @RequestMapping 对齐
 *
 * 关 mock：.env.local 里写 VITE_USE_MOCK=false，再把 VITE_API_BASE 指向后端地址。
 */
import { clearToken, getToken, http, setToken } from './http'
import { mockApi } from './mock'
import type {
  AppItem,
  Dept,
  DingItem,
  LoginResult,
  Msg,
  Notice,
  OrgMember,
  RawConversation,
  RawMessage,
  Session,
  UserProfile,
} from './types'

export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false'

export { getToken, setToken, clearToken } from './http'

const PROFILE_KEY = 'xfim.profile'

export function getCachedProfile(): UserProfile | null {
  try {
    const raw = uni.getStorageSync(PROFILE_KEY)
    return raw ? (JSON.parse(raw) as UserProfile) : null
  } catch {
    return null
  }
}

function cacheProfile(p: UserProfile) {
  uni.setStorageSync(PROFILE_KEY, JSON.stringify(p))
}

/** 当前登录用户 id，真实实现里用于判断 mine */
let myUserId: string | number | null = null
function setMyId(id: string | number) {
  myUserId = id
}
function isMine(senderId?: string | number) {
  if (myUserId === null || senderId === undefined) return false
  return String(senderId) === String(myUserId)
}

/** 后端时间 → 列表展示用的 HH:mm */
function toClock(t?: string) {
  if (!t) return ''
  const m = t.match(/(\d{1,2}):(\d{2})/)
  return m ? `${m[1].padStart(2, '0')}:${m[2]}` : ''
}

function mapConversation(c: RawConversation): Session {
  const type = String(c.type ?? 1)
  return {
    id: c.id as number,
    name: c.name || '未命名会话',
    avatar: c.avatar || '',
    group: type === '2' || type === 'group' || type === 'GROUP',
    time: toClock(c.lastTime) || toClock(c.createTime),
    summary: c.lastMessage || '',
    unread: c.unreadCount || 0,
    atMe: !!(c as any).atMe,
    mute: !!(c as any).mute,
    tag: (c as any).tag,
  }
}

function toMsgType(raw?: string | number): Msg['type'] {
  const s = String(raw ?? '').toUpperCase()
  if (s === 'IMAGE' || s === '2') return 'image'
  if (s === 'FILE' || s === '3') return 'file'
  if (s === 'SYSTEM' || s === '4') return 'system'
  if (s === 'TODO' || s === '5') return 'todo'
  return 'text'
}

function mapMessage(m: RawMessage): Msg {
  return {
    id: m.id as number,
    mine: isMine(m.senderId),
    name: m.senderName,
    avatar: m.senderAvatar,
    time: toClock(m.createTime),
    type: toMsgType(m.messageType ?? m.msgType),
    text: m.content || '',
    fileName: m.fileName,
    fileSize: m.fileSize ? `${Math.max(1, Math.round(Number(m.fileSize) / 1024))} KB` : undefined,
  }
}

/* ------------------------------------------------------------------ 认证 */

export const authApi = {
  async login(username: string, password: string): Promise<LoginResult> {
    if (USE_MOCK) {
      const r = await mockApi.login(username, password)
      setToken(r.token)
      cacheProfile(r.user)
      return r
    }
    const token = await http.post<string>('/login', { username, password })
    setToken(token)
    const info = await authApi.profile()
    return { token, user: info }
  },

  async logout(): Promise<void> {
    if (USE_MOCK) await mockApi.logout()
    else {
      try {
        await http.post<void>('/logout')
      } catch {
        /* 退出失败不阻塞本地清理 */
      }
    }
    clearToken()
    uni.removeStorageSync(PROFILE_KEY)
  },

  /** 当前用户资料。/getInfo 返回 { user, roles, permissions } */
  async profile(): Promise<UserProfile> {
    if (USE_MOCK) return mockApi.me()
    const info = await http.get<{ user: any }>('/getInfo')
    const u = info?.user || {}
    setMyId(u.userId ?? u.id)
    const p: UserProfile = {
      id: u.userId ?? u.id,
      nickname: u.nickName || u.nickname || u.userName || '我',
      avatar: u.avatar || '',
      dept: u.dept?.deptName || u.department || '',
      title: u.postName || u.title || '',
      phone: u.phonenumber || u.phone || '',
      email: u.email || '',
    }
    cacheProfile(p)
    return p
  },
}

/* -------------------------------------------------------------- 会话/消息 */

export const sessionApi = {
  list(): Promise<Session[]> {
    return USE_MOCK
      ? mockApi.sessionList()
      : http.get<RawConversation[]>('/api/im/conversation/list').then((d) => (d || []).map(mapConversation))
  },

  markRead(convId: string | number): Promise<void> {
    return USE_MOCK ? mockApi.markRead(convId) : http.put<void>('/api/im/message/mark-read', { conversationId: convId })
  },

  pin(convId: string | number, pinned: boolean): Promise<Session> {
    return USE_MOCK
      ? mockApi.sessionPatch(convId, { tag: pinned ? '置顶' : undefined })
      : http.put<Session>(`/api/im/conversation/${convId}/pin`, { pinned }).then(mapConversation)
  },

  mute(convId: string | number, muted: boolean): Promise<Session> {
    return USE_MOCK
      ? mockApi.sessionPatch(convId, { mute: muted })
      : http.put<Session>(`/api/im/conversation/${convId}/mute`, { muted }).then(mapConversation)
  },
}

export const messageApi = {
  list(convId: string | number): Promise<Msg[]> {
    return USE_MOCK
      ? mockApi.messageList(convId)
      : http.get<RawMessage[]>(`/api/im/message/list/${convId}`).then((d) => (d || []).map(mapMessage))
  },

  send(convId: string | number, text: string): Promise<Msg> {
    return USE_MOCK
      ? mockApi.sendMessage(convId, text)
      : http.post<RawMessage>('/api/im/message/send', { conversationId: convId, content: text, msgType: 1 }).then(mapMessage)
  },

  recall(convId: string | number, msgId: string | number): Promise<void> {
    return USE_MOCK ? mockApi.recallMessage(convId, msgId) : http.del<void>(`/api/im/message/${msgId}/recall`)
  },
}

/* ------------------------------------------------------------------ 通讯录 */

export const contactApi = {
  depts(): Promise<Dept[]> {
    return USE_MOCK ? mockApi.depts() : http.get<any>('/api/im/organization/department/tree').then((d) => d?.children || d || [])
  },

  members(): Promise<OrgMember[]> {
    return USE_MOCK
      ? mockApi.members()
      : http.get<any[]>('/api/im/user/list').then((d) =>
          (d || []).map((u: any) => ({
            name: u.nickname || u.nickName || u.userName,
            title: u.title || u.postName || '',
            dept: u.department || u.deptName || '',
            phone: u.phone || u.phonenumber || '',
          }))
        )
  },
}

/* --------------------------------------------------------------------- DING */

function mapDing(d: any): DingItem {
  const pending = String(d.status ?? '').toLowerCase() !== 'confirmed' && String(d.status ?? '') !== 'done'
  return {
    id: d.id,
    title: d.title || d.content || '',
    from: d.senderName || d.sender || '',
    time: toClock(d.createTime),
    status: pending ? 'pending' : 'done',
    statusText: pending ? '待确认' : '已确认',
  } as DingItem
}

export const dingApi = {
  inbox(): Promise<DingItem[]> {
    return USE_MOCK ? mockApi.dingInbox() : http.get<any[]>('/api/im/ding/received').then((d) => (d || []).map(mapDing))
  },

  outbox(): Promise<DingItem[]> {
    return USE_MOCK ? mockApi.dingOutbox() : http.get<any[]>('/api/im/ding/sent').then((d) => (d || []).map(mapDing))
  },

  confirm(id: string | number): Promise<void> {
    return USE_MOCK ? mockApi.confirmDing(id) : http.put<void>(`/api/im/ding/${id}/confirm`)
  },
}

/* --------------------------------------------------------------------- 通知 */

export const noticeApi = {
  list(): Promise<Notice[]> {
    return USE_MOCK ? mockApi.noticeList() : http.get<any[]>('/api/im/notification/list').then((d) => d as any)
  },

  readAll(): Promise<void> {
    return USE_MOCK ? mockApi.readAllNotice() : http.put<void>('/api/im/notification/read-all')
  },

  unreadCount(): Promise<number> {
    return USE_MOCK ? Promise.resolve(0) : http.get<number>('/api/im/notification/unread/count')
  },
}

/* --------------------------------------------------------------------- 应用 */

export const appApi = {
  list(): Promise<{ common: AppItem[]; quick: AppItem[] }> {
    return USE_MOCK
      ? mockApi.apps()
      : http.get<any[]>('/api/im/app/list').then((d) => {
          const all = (d || []).map((a: any) => ({
            label: a.name || a.label,
            icon: a.icon || 'grid',
            color: a.color || 'var(--c-brand)',
            bg: 'var(--bg-chip)',
            badge: a.badge,
          })) as AppItem[]
          return { common: all, quick: all.slice(0, 4) }
        })
  },
}
