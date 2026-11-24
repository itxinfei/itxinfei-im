/**
 * 桌面端接口层
 *
 * 默认 mock：页面当前直接读 @/mock 常量展示，接口层提供同形状返回值；
 * 把 VITE_USE_MOCK 设为 'false' 即切真实后端。
 *
 * 路径约定：IM 接口自带 /api 前缀（/api/im/*），若依原生接口无前缀（/login、/getInfo）。
 */
import { http, getToken, setToken, clearToken } from './http'
import type {
  ChatMessage,
  Session,
  ListResult,
  LoginResult,
  UserProfile,
  RawConversation,
  RawMessage,
  RawUser,
  RawDeptNode,
  RawScheduleEvent,
  RawApproval,
  RawDocument,
  RawEmail,
  RawDing,
  RawWorkbenchOverview,
} from './types'
import { sessions, messagesOf, messages, me } from '@/mock'
import { DEPARTMENTS, ALL_PEOPLE, MY_GROUPS, findPerson } from '@/mock/org'
import { EVENTS, WEEK } from '@/mock/calendar'
import { APPROVAL_ITEMS, TEMPLATES } from '@/mock/approval'
import { DOCS, PERSON_SPACES, STORAGE } from '@/mock/docs'
import { MAILS } from '@/mock/mail'
import { ATTENDANCE, SHORTCUTS, TODOS, APPROVALS, RECENTS, APPS } from '@/mock/workbench'

/** 只有显式写 false 才走真实后端，避免本地误连 */
export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false'

function wait(ms = 120): Promise<void> {
  return new Promise((r) => setTimeout(() => r(), ms))
}

function listOf<T>(raw: ListResult<T> | unknown): T[] {
  if (Array.isArray(raw)) return raw as T[]
  const box = raw as { list?: T[]; rows?: T[] }
  return box?.list ?? box?.rows ?? []
}

function toClock(value?: string): string {
  if (!value) return ''
  const v = value.replace('T', ' ')
  return v.slice(11, 16) || v.slice(0, 5)
}

/** 会话列表里 lastMessage 可能是纯文本，也可能是完整消息对象，统一压成一行预览 */
function previewOf(raw: RawConversation): string {
  const lm = raw.lastMessage
  if (!lm) return ''
  if (typeof lm === 'string') return lm
  if (lm.isRevoked) return '[消息已撤回]'
  const type = (lm.type ?? raw.lastMessageType ?? 'TEXT').toUpperCase()
  if (type.includes('IMAGE')) return '[图片]'
  if (type.includes('FILE')) return lm.fileName ? `[文件] ${lm.fileName}` : '[文件]'
  if (type.includes('SYSTEM')) return lm.content ?? '[系统消息]'
  return lm.content ?? ''
}

/** 会话：后端字段 → 页面 Session */
export function mapConversation(raw: RawConversation): Session {
  const type = (raw.type ?? '').toUpperCase()
  const isPrivate = type === 'PRIVATE' || type === ''
  const preview = previewOf(raw)
  return {
    id: String(raw.id),
    name: raw.name || raw.peerName || `会话 ${raw.id}`,
    group: raw.isGroup === undefined ? !isPrivate : Boolean(raw.isGroup),
    members: raw.memberCount,
    online: raw.peerOnline === undefined || raw.peerOnline === null ? undefined : Boolean(raw.peerOnline),
    subtitle: preview,
    preview,
    time: toClock(raw.lastMessageTime),
    unread: raw.unreadCount || undefined,
    at: Boolean(raw.hasMention),
    pinned: Boolean(raw.pinned ?? raw.isPinned),
    muted: Boolean(raw.muted ?? raw.isMuted),
    draft: Boolean(raw.hasDraft ?? raw.draft),
  }
}

/** 消息：后端字段 → 页面 ChatMessage */
export function mapMessage(raw: RawMessage): ChatMessage {
  const type = (raw.contentType ?? raw.type ?? 'text').toLowerCase()
  const kind: ChatMessage['kind'] = type.includes('image')
    ? 'image'
    : type.includes('file')
      ? 'file'
      : type.includes('system')
        ? 'system'
        : 'text'
  const self =
    raw.isSelf === undefined || raw.isSelf === null
      ? String(raw.senderId ?? '') === String(me.account ?? '')
      : Boolean(raw.isSelf)
  const fileSize =
    raw.fileSize === undefined || raw.fileSize === null
      ? undefined
      : typeof raw.fileSize === 'number'
        ? `${Math.round(raw.fileSize / 1024)} KB`
        : raw.fileSize
  return {
    id: String(raw.id),
    sessionId: String(raw.conversationId ?? ''),
    author: raw.senderName ?? (self ? '我' : ''),
    self,
    kind,
    text: kind === 'text' ? raw.content ?? '' : undefined,
    time: toClock(raw.createdAt ?? raw.sendTime),
    edited: Boolean(raw.isEdited),
    fileName: raw.fileName,
    fileSize,
  }
}

// ---------------- 登录 / 个人 ----------------

export const authApi = {
  async login(username: string, password: string): Promise<LoginResult> {
    if (USE_MOCK) {
      await wait()
      setToken('mock-token')
      return { token: 'mock-token', user: { userName: username, nickName: me.name } }
    }
    const res = await http.post<LoginResult & { token?: string }>('/login', { username, password })
    const token = res?.token ?? ''
    if (token) setToken(token)
    return res
  },

  logout(): void {
    clearToken()
    if (!USE_MOCK) http.post('/logout').catch(() => undefined)
  },

  async profile(): Promise<UserProfile> {
    if (USE_MOCK) {
      await wait()
      return { userId: me.account, name: me.name, dept: me.role }
    }
    const raw = await http.get<{ user?: RawUser } & RawUser>('/getInfo')
    const u = raw.user ?? raw
    return {
      userId: String(u.userId ?? ''),
      name: u.nickName ?? u.userName ?? '',
      dept: u.deptName,
      title: u.postName,
      avatar: u.avatar,
    }
  },

  isLoggedIn(): boolean {
    return USE_MOCK || Boolean(getToken())
  },
}

// ---------------- 消息与会话 ----------------

export const chatApi = {
  async conversations(): Promise<Session[]> {
    if (USE_MOCK) {
      await wait()
      return [...sessions]
    }
    return listOf<RawConversation>(await http.get<ListResult<RawConversation>>('/api/im/conversation/list')).map(
      mapConversation,
    )
  },

  async messages(sessionId: string): Promise<ChatMessage[]> {
    if (USE_MOCK) {
      await wait()
      return messagesOf(sessionId).length ? messagesOf(sessionId) : [...messages]
    }
    return listOf<RawMessage>(
      await http.get<ListResult<RawMessage>>(`/api/im/message/list/${sessionId}`),
    ).map(mapMessage)
  },

  async send(sessionId: string, content: string, contentType = 'text'): Promise<{ id: string }> {
    if (USE_MOCK) {
      await wait()
      return { id: `local-${Date.now()}` }
    }
    return http.post<{ id: string }>('/api/im/message/send', { conversationId: sessionId, content, contentType })
  },

  async recall(messageId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.del(`/api/im/message/${messageId}/recall`)
  },

  async markRead(conversationId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put('/api/im/message/mark-read', { conversationId })
  },

  async pin(conversationId: string, pinned: boolean): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/pinned`, { pinned })
  },

  async mute(conversationId: string, muted: boolean): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/muted`, { muted })
  },
}

// ---------------- 通讯录 ----------------

export const contactApi = {
  async deptTree(): Promise<RawDeptNode[]> {
    if (USE_MOCK) {
      await wait()
      return DEPARTMENTS.map((d) => ({ id: d.name, deptName: d.name, memberCount: d.people.length, children: [] }))
    }
    return listOf<RawDeptNode>(await http.get<ListResult<RawDeptNode>>('/api/im/organization/department/tree'))
  },

  async deptMembers(deptId: string): Promise<RawUser[]> {
    if (USE_MOCK) {
      await wait()
      const d = DEPARTMENTS.find((x) => x.name === deptId)
      return (d?.people ?? ALL_PEOPLE).map((p) => ({
        userId: p.id,
        nickName: p.name,
        postName: p.title,
        deptName: p.dept,
        phone: p.phone,
        email: p.email,
      }))
    }
    return listOf<RawUser>(
      await http.get<ListResult<RawUser>>(`/api/im/organization/department/${deptId}/members`),
    )
  },

  async users(): Promise<RawUser[]> {
    if (USE_MOCK) {
      await wait()
      return ALL_PEOPLE.map((p) => ({ userId: p.id, nickName: p.name, postName: p.title, deptName: p.dept, phone: p.phone }))
    }
    return listOf<RawUser>(await http.get<ListResult<RawUser>>('/api/im/user/list'))
  },

  findPerson(name: string) {
    return findPerson(name)
  },

  myGroups() {
    return MY_GROUPS
  },
}

// ---------------- 日历 ----------------

export const calendarApi = {
  async range(start: string, end: string): Promise<RawScheduleEvent[]> {
    if (USE_MOCK) {
      await wait()
      const pad = (h: number) => String(Math.floor(h)).padStart(2, '0') + ':' + String(Math.round((h % 1) * 60)).padStart(2, '0')
      return EVENTS.map((e) => ({
        id: e.id,
        title: e.title,
        startTime: `${WEEK[e.day]?.iso ?? ''} ${pad(e.start)}`,
        endTime: `${WEEK[e.day]?.iso ?? ''} ${pad(e.end)}`,
        location: e.place,
      }))
    }
    return listOf<RawScheduleEvent>(await http.get<ListResult<RawScheduleEvent>>('/api/im/schedule/range', { start, end }))
  },

  async detail(id: string): Promise<RawScheduleEvent | null> {
    if (USE_MOCK) {
      await wait()
      return null
    }
    return http.get<RawScheduleEvent>(`/api/im/schedule/${id}`)
  },

  async create(payload: Record<string, unknown>): Promise<{ id: string }> {
    if (USE_MOCK) {
      await wait()
      return { id: `local-${Date.now()}` }
    }
    return http.post<{ id: string }>('/api/im/schedule', payload)
  },
}

// ---------------- 审批 ----------------

export const approvalApi = {
  async pending(): Promise<RawApproval[]> {
    if (USE_MOCK) {
      await wait()
      return APPROVAL_ITEMS.filter((a) => a.status === 'pending').map((a) => ({
        id: a.id,
        title: a.title,
        type: a.type,
        applicantName: a.applicant,
        deptName: a.dept,
        status: a.status,
        urgent: a.urgent,
        submitTime: a.submittedAt,
      }))
    }
    return listOf<RawApproval>(await http.get<ListResult<RawApproval>>('/api/im/approval/pending'))
  },

  async mine(): Promise<RawApproval[]> {
    if (USE_MOCK) {
      await wait()
      return []
    }
    return listOf<RawApproval>(await http.get<ListResult<RawApproval>>('/api/im/approval/my'))
  },

  async processed(): Promise<RawApproval[]> {
    if (USE_MOCK) {
      await wait()
      return []
    }
    return listOf<RawApproval>(await http.get<ListResult<RawApproval>>('/api/im/approval/processed'))
  },

  async templates(): Promise<unknown[]> {
    if (USE_MOCK) {
      await wait()
      return [...TEMPLATES]
    }
    return listOf<unknown>(await http.get<ListResult<unknown>>('/api/im/approval/templates'))
  },

  async approve(id: string, comment = ''): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post(`/api/im/approval/${id}/approve`, { comment })
  },

  async reject(id: string, comment = ''): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post(`/api/im/approval/${id}/reject`, { comment })
  },

  async create(payload: Record<string, unknown>): Promise<{ id: string }> {
    if (USE_MOCK) {
      await wait()
      return { id: `local-${Date.now()}` }
    }
    return http.post<{ id: string }>('/api/im/approval/create', payload)
  },
}

// ---------------- 云文档 ----------------

export const docsApi = {
  async list(): Promise<RawDocument[]> {
    if (USE_MOCK) {
      await wait()
      return DOCS.map((d) => ({
        id: d.id,
        title: d.name,
        docType: d.type,
        ownerName: d.owner,
        updatedAt: d.updated,
        starred: d.starred,
        size: d.size,
      }))
    }
    return listOf<RawDocument>(await http.get<ListResult<RawDocument>>('/api/im/document/list'))
  },

  async detail(id: string): Promise<RawDocument | null> {
    if (USE_MOCK) {
      await wait()
      return null
    }
    return http.get<RawDocument>(`/api/im/document/${id}`)
  },

  async search(keyword: string): Promise<RawDocument[]> {
    if (USE_MOCK) {
      await wait()
      return DOCS.filter((d) => d.name.includes(keyword)).map((d) => ({ id: d.id, title: d.name }))
    }
    return listOf<RawDocument>(await http.get<ListResult<RawDocument>>('/api/im/document/search', { keyword }))
  },

  async star(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post(`/api/im/document/${id}/star`)
  },

  async share(payload: Record<string, unknown>): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post('/api/im/document/share', payload)
  },

  spaces() {
    return { person: PERSON_SPACES, storage: STORAGE }
  },
}

// ---------------- 邮件 ----------------

export const mailApi = {
  async list(folder = 'inbox'): Promise<RawEmail[]> {
    if (USE_MOCK) {
      await wait()
      return MAILS.map((m) => ({
        id: m.id,
        subject: m.subject,
        senderName: m.from,
        senderAddress: m.email,
        summary: m.summary,
        sentAt: m.time,
        isRead: !m.unread,
        starred: m.starred,
        attachmentCount: m.attachments?.length ?? 0,
        folder: m.folder,
      }))
    }
    return listOf<RawEmail>(await http.get<ListResult<RawEmail>>('/api/im/email/list', { folder }))
  },

  async detail(id: string): Promise<RawEmail | null> {
    if (USE_MOCK) {
      await wait()
      return null
    }
    return http.get<RawEmail>(`/api/im/email/${id}`)
  },

  async send(payload: Record<string, unknown>): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post('/api/im/email/send', payload)
  },

  async reply(id: string, content: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.post(`/api/im/email/${id}/reply`, { content })
  },

  async markRead(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/email/${id}/read`)
  },

  async star(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/email/${id}/star`)
  },

  async trash(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/email/${id}/trash`)
  },

  async unreadCount(): Promise<number> {
    if (USE_MOCK) {
      await wait()
      return MAILS.filter((m) => m.unread).length
    }
    const res = await http.get<number | { count?: number }>('/api/im/email/unread/count')
    return typeof res === 'number' ? res : res?.count ?? 0
  },
}

// ---------------- DING ----------------

export const dingApi = {
  async received(): Promise<RawDing[]> {
    if (USE_MOCK) {
      await wait()
      return []
    }
    return listOf<RawDing>(await http.get<ListResult<RawDing>>('/api/im/ding/received'))
  },

  async sent(): Promise<RawDing[]> {
    if (USE_MOCK) {
      await wait()
      return []
    }
    return listOf<RawDing>(await http.get<ListResult<RawDing>>('/api/im/ding/sent'))
  },

  async confirm(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/ding/${id}/confirm`)
  },
}

// ---------------- 工作台 ----------------

export const workbenchApi = {
  async overview(): Promise<RawWorkbenchOverview> {
    if (USE_MOCK) {
      await wait()
      return { todos: TODOS, approvals: APPROVALS, recents: RECENTS, apps: APPS, attendance: { ...ATTENDANCE } }
    }
    return http.get<RawWorkbenchOverview>('/api/im/workbench/overview')
  },

  async todos(): Promise<unknown[]> {
    if (USE_MOCK) {
      await wait()
      return [...TODOS]
    }
    return listOf<unknown>(await http.get<ListResult<unknown>>('/api/im/workbench/todos'))
  },

  async completeTodo(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/workbench/todos/${id}/complete`)
  },

  async apps(): Promise<unknown[]> {
    if (USE_MOCK) {
      await wait()
      return [...APPS]
    }
    return listOf<unknown>(await http.get<ListResult<unknown>>('/api/im/workbench/apps'))
  },

  shortcuts() {
    return SHORTCUTS
  },
}

// ---------------- 全局搜索 ----------------

export const searchApi = {
  async global(keyword: string): Promise<unknown> {
    if (USE_MOCK) {
      await wait()
      return { conversations: [], messages: [], users: [], documents: [] }
    }
    return http.get('/api/im/search', { keyword }).catch(() => http.post('/api/im/search', { keyword }))
  },
}
