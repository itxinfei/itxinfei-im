/**
 * 接口层（唯一出口）。页面只 import 这里。
 *
 * 两条实现路径共享同一签名：
 *  - USE_MOCK = true  → ./mock（本地数据，无网络）
 *  - USE_MOCK = false → 真实 HTTP，路径已按 itxinfei-im-im 的实际 @RequestMapping 对齐
 *
 * 默认走真实后端；要演示假数据才在 .env.local 写 VITE_USE_MOCK=true，此时全局出现「演示数据」横幅。
 */
import { API_BASE_URL, ApiError, clearToken, getToken, http, setToken } from './http'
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

export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'false') === 'true'

export { getToken, setToken, clearToken } from './http'

const PROFILE_KEY = 'itxinfei-im.profile'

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

/** 后端会话列表的 lastMessage 实际是消息对象（历史类型只声明了 string），这里统一取可展示文本 */
function summaryOf(raw?: string | Record<string, unknown>): string {
  if (!raw) return ''
  if (typeof raw === 'string') return raw
  const content = raw.content
  if (typeof content === 'string' && content.trim()) return content
  const fileName = raw.fileName
  if (typeof fileName === 'string' && fileName) return `[文件] ${fileName}`
  return ''
}

function mapConversation(c: RawConversation): Session {
  const type = String(c.type ?? 1)
  return {
    id: c.id as number,
    name: c.name || '未命名会话',
    avatar: c.avatar || '',
    group: type === '2' || type === 'group' || type === 'GROUP',
    memberCount: c.memberCount,
    time: toClock(c.lastTime) || toClock(c.createTime),
    summary: summaryOf(c.lastMessage),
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

function mapQuoted(raw: RawMessage['quotedMessage']): Msg['replyTo'] {
  if (!raw) return undefined
  const summary = (raw.content ?? '').trim() || (raw.isFile ? `[文件] ${raw.fileName ?? ''}` : '')
  if (!summary) return undefined
  return {
    id: raw.id === undefined || raw.id === null ? '' : String(raw.id),
    author: raw.senderName ?? '',
    summary,
  }
}

/** 本地和真实字段统一成人话尺寸：53 字节就写 53 B，不要四舍五入成 1 KB */
function toFileSize(size?: number | string) {
  if (size === undefined || size === null || size === '') return undefined
  const n = Number(size)
  if (!Number.isFinite(n)) return String(size)
  return n < 1024 ? `${n} B` : `${Math.round(n / 1024)} KB`
}

function mapMessage(m: RawMessage): Msg {
  // 列表接口回 messageType，发送接口只回 type；两条链路都要能识别图片和文件
  const type = toMsgType(m.messageType ?? m.msgType ?? m.type)
  return {
    id: m.id as number,
    // 发送接口的 isSelf 是权威值；没有它时再按当前登录 id 判断
    mine: m.isSelf === undefined || m.isSelf === null ? isMine(m.senderId) : Boolean(m.isSelf),
    name: m.senderName,
    avatar: m.senderAvatar,
    time: toClock(m.createTime ?? m.sendTime),
    type,
    text: m.content || '',
    fileName: m.fileName,
    fileSize: toFileSize(m.fileSize),
    fileUrl: m.fileUrl,
    // 图片气泡只认服务端地址；content 是文件名/正文，不能当 URL
    image: type === 'image' ? m.fileUrl : undefined,
    replyTo: mapQuoted(m.quotedMessage),
  }
}

/** 文件上传结果，字段与桌面 UploadedFile 对齐 */
export interface UploadedFile {
  fileId: string
  fileName: string
  fileSize: number
  fileUrl?: string
}

/** mock 验收用：fail- 开头的文件第一次上传失败，点重试可成功 */
const mockFailedOnce = new Set<string>()

export class UploadCanceledError extends Error {
  constructor() {
    super('上传已取消')
    this.name = 'UploadCanceledError'
  }
}

export interface UploadHandle {
  promise: Promise<UploadedFile>
  abort: () => void
}

/** 文件消息的 content 必须非空；图片没有正文时用文件名兜底 */
export const fileApi = {
  upload(
    filePath: string,
    fileName: string,
    fileSize: number,
    opts: { onProgress?: (percent: number) => void; file?: File } = {},
  ): UploadHandle {
    let aborted = false
    const abort = () => {
      aborted = true
    }

    if (USE_MOCK) {
      // mock 也分段上报，验收能看到进度和取消；真实上传由 uni.uploadFile 回调
      const promise = (async () => {
        for (const p of [8, 26, 48, 72, 90, 100]) {
          if (aborted) throw new UploadCanceledError()
          opts.onProgress?.(p)
          if (p === 26 && fileName.startsWith('fail-') && !mockFailedOnce.has(fileName)) {
            mockFailedOnce.add(fileName)
            throw new Error('模拟上传失败')
          }
          await new Promise((r) => setTimeout(r, 80))
        }
        if (aborted) throw new UploadCanceledError()
        return { fileId: `mock-${Date.now()}`, fileName, fileSize, fileUrl: filePath }
      })()
      return { promise, abort }
    }

    let task: ReturnType<typeof uni.uploadFile> | null = null
    const promise = new Promise<UploadedFile>((resolve, reject) => {
      task = uni.uploadFile({
        url: `${API_BASE_URL}/api/im/file/upload`,
        filePath,
        name: 'file',
        ...(opts.file ? { file: opts.file } : {}),
        header: getToken() ? { Authorization: `Bearer ${getToken()}` } : {},
        success: (res) => {
          if (aborted) {
            reject(new UploadCanceledError())
            return
          }
          if (res.statusCode === 401) {
            clearToken()
            reject(new ApiError('登录已失效，请重新登录', 401))
            return
          }
          let body: { code?: number; msg?: string; data?: any } = {}
          try {
            body = typeof res.data === 'string' ? JSON.parse(res.data) : (res.data as any)
          } catch {
            reject(new ApiError('上传响应解析失败', res.statusCode || -1))
            return
          }
          // 后端鉴权失败也走 HTTP 200，只把 code 放 body；不主动清 token 会一直重试失败
          if (res.statusCode === 401 || body.code === 401) {
            clearToken()
            reject(new ApiError('登录已失效，请重新登录', 401))
            return
          }
          const data = body.data || {}
          if ((body.code !== undefined && body.code !== 200) || !data.fileId) {
            reject(new ApiError(body.msg || '上传失败', body.code ?? res.statusCode))
            return
          }
          resolve({
            fileId: String(data.fileId),
            fileName: data.fileName || fileName,
            fileSize: Number(data.fileSize ?? fileSize),
            fileUrl: data.fileUrl || undefined,
          })
        },
        fail: (err) => {
          if (aborted) reject(new UploadCanceledError())
          else reject(new ApiError((err && (err as any).errMsg) || '上传失败'))
        },
      })
      if (task) {
        task.onProgressUpdate((e) => {
          if (!aborted) opts.onProgress?.(Math.max(0, Math.min(100, e.progress)))
        })
      }
    })

    return {
      promise,
      abort: () => {
        aborted = true
        task?.abort()
      },
    }
  },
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

  /** 和桌面端同一个接口：把处理完的会话重新挂 1 条待办 */
  markUnread(convId: string | number): Promise<void> {
    if (USE_MOCK) return Promise.resolve()
    return http.put<void>(`/api/im/conversation/${convId}/markAsUnread`)
  },

  /** 与桌面端同一个草稿接口：换设备/重进页面还能恢复 */
  saveDraft(convId: string | number, draft: string): Promise<void> {
    if (USE_MOCK) return Promise.resolve()
    return http.put<void>(`/api/im/conversation/${convId}/draft`, { draft })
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

export interface MentionUser {
  userId: string
  name: string
  avatar?: string
}

/** 跨会话搜索结果：会话身份优先于发送者，点一条就能跳回那段对话 */
export interface SearchHit {
  id: string
  conversationId: number
  conversationName: string
  senderName: string
  snippet: string
  sendTime: string
}

export const messageApi = {
  list(convId: string | number): Promise<Msg[]> {
    return USE_MOCK
      ? mockApi.messageList(convId)
      : http.get<RawMessage[]>(`/api/im/message/list/${convId}`).then((d) => (d || []).map(mapMessage))
  },

  send(
    convId: string | number,
    text: string,
    mentions: MentionUser[] = [],
    replyToMessageId?: string | number,
    clientMsgId?: string,
  ): Promise<Msg> {
    if (USE_MOCK) return mockApi.sendMessage(convId, text)
    const ids = mentions
      .map((m) => Number(m.userId))
      .filter((id) => Number.isFinite(id) && id > 0)
    const cid = Number(convId)
    // 与桌面端同一套 body：后端 DTO 只认 type（TEXT/IMAGE/FILE），msgType 会被判成“消息类型为空”
    return http
      .post<RawMessage>('/api/im/message/send', {
        conversationId: Number.isFinite(cid) ? cid : convId,
        type: 'TEXT',
        content: text,
        ...(clientMsgId ? { clientMsgId } : {}),
        ...(ids.length ? { mentionInfo: { userIds: ids } } : {}),
        ...(replyToMessageId ? { replyToMessageId: Number(replyToMessageId) || replyToMessageId } : {}),
      })
      .then(mapMessage)
  },

  /** 图片/文件：先上传拿 fileId，再按同一套 /message/send 发出去 */
  sendFile(
    convId: string | number,
    up: UploadedFile,
    type: 'image' | 'file',
    replyToMessageId?: string | number,
    clientMsgId?: string,
  ): Promise<Msg> {
    if (USE_MOCK) {
      return mockApi.sendMessage(convId, type === 'image' ? '' : up.fileName, {
        type,
        fileName: up.fileName,
        fileSize: `${Math.max(1, Math.round(up.fileSize / 1024))} KB`,
        image: type === 'image' ? up.fileUrl : undefined,
        fileUrl: up.fileUrl,
      })
    }
    const cid = Number(convId)
    return http
      .post<RawMessage>('/api/im/message/send', {
        conversationId: Number.isFinite(cid) ? cid : convId,
        type: type === 'image' ? 'IMAGE' : 'FILE',
        content: up.fileName,
        fileId: up.fileId,
        fileName: up.fileName,
        fileSize: up.fileSize,
        ...(clientMsgId ? { clientMsgId } : {}),
        ...(replyToMessageId ? { replyToMessageId: Number(replyToMessageId) || replyToMessageId } : {}),
      })
      .then(mapMessage)
  },

  /** 跨会话搜索：后端同一套 /message/search，conversationId 留空即全局；mock 扫描全部会话 */
  async searchGlobal(keyword: string): Promise<SearchHit[]> {
    const k = keyword.trim()
    if (!k) return []
    if (USE_MOCK) {
      const hits: SearchHit[] = []
      const list = await mockApi.sessionList()
      // 演示数据只有首个会话挂了完整聊天记录，其余会话按摘要命中，避免 9 个会话返回同一条消息
      for (const [i, s] of list.entries()) {
        if (i === 0) {
          const messages = await mockApi.messageList(s.id)
          const latest = messages.filter((m) => `${m.text ?? ''}${m.fileName ?? ''}`.includes(k)).pop()
          if (latest) {
            hits.push({
              id: String(latest.id),
              conversationId: Number(s.id),
              conversationName: s.name,
              senderName: latest.mine ? '我' : latest.name || '未知用户',
              snippet: latest.text || (latest.fileName ? `[文件] ${latest.fileName}` : '[消息]'),
              sendTime: latest.time ?? '',
            })
            continue
          }
        }
        if (s.summary.includes(k)) {
          hits.push({
            id: `summary-${s.id}`,
            conversationId: Number(s.id),
            conversationName: s.name,
            senderName: '',
            snippet: s.summary,
            sendTime: s.time,
          })
        }
      }
      return hits.slice(0, 20)
    }
    const raw = await http.post<{
      items?: Array<{
        id?: number | string
        conversationId?: number | string
        conversationName?: string
        senderName?: string
        type?: string
        content?: string
        highlightSnippet?: string
        sendTime?: string
      }>
    }>('/api/im/message/search', {
      keyword: k,
      pageNum: 1,
      pageSize: 20,
      includeRevoked: false,
      exactMatch: false,
    })
    return (raw?.items ?? []).map((it) => {
      const cid = Number(it.conversationId)
      const content = (it.content ?? '').replace(/<[^>]+>/g, '')
      const snippet = (it.highlightSnippet ?? content).replace(/<[^>]+>/g, '')
      const type = String(it.type ?? 'TEXT').toUpperCase()
      return {
        id: String(it.id ?? ''),
        conversationId: Number.isFinite(cid) ? cid : 0,
        conversationName: it.conversationName || '会话',
        senderName: it.senderName ?? '',
        snippet: snippet || (type === 'IMAGE' ? '[图片]' : type === 'FILE' ? '[文件]' : '[消息]'),
        sendTime: it.sendTime ?? '',
      }
    })
  },

  recall(convId: string | number, msgId: string | number): Promise<void> {
    return USE_MOCK ? mockApi.recallMessage(convId, msgId) : http.del<void>(`/api/im/message/${msgId}/recall`)
  },
}

/** 当前会话可 @ 的成员：桌面端和 H5 走同一个后端接口，群里只列真实成员 */
export const mentionApi = {
  users(convId: string | number, keyword = ''): Promise<MentionUser[]> {
    if (USE_MOCK) {
      const pool = [
        { userId: '1', name: '张三' },
        { userId: '2', name: '李四' },
        { userId: '3', name: '王五' },
      ]
      const k = keyword.trim()
      return Promise.resolve(k ? pool.filter((u) => u.name.includes(k)) : pool)
    }
    const q = keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''
    return http.get<Array<Record<string, unknown>>>(`/api/im/mention/users/${convId}${q}`).then((list) =>
      (list || []).map((u) => ({
        userId: String(u.userId ?? ''),
        name: String(u.displayName ?? u.nickname ?? u.userName ?? '成员'),
        avatar: typeof u.avatar === 'string' ? u.avatar : undefined,
      })),
    )
  },
}

/* ------------------------------------------------------------------ 通讯录 */

export const contactApi = {
  depts(): Promise<Dept[]> {
    if (USE_MOCK) return mockApi.depts()
    return http.get<any[]>('/api/im/organization/department/tree').then((roots) =>
      (roots || [])
        .map((d: any) => ({
          id: Number(d.id),
          name: String(d.name || ''),
          leader: String(d.leaderName || d.leader || ''),
          count: Number(d.memberCount ?? d.count ?? 0),
          members: Array.isArray(d.members) ? d.members : [],
        }))
        .filter((d) => d.name),
    )
  },

  /** 部门成员接口带真实 avatar；部门树本身只有人数，没有成员 */
  deptMembers(id: number): Promise<OrgMember[]> {
    return http.get<any[]>(`/api/im/organization/department/${id}/members`).then((list) =>
      (list || []).map((u: any) => ({
        name: u.nickname || u.nickName || u.username || '成员',
        title: u.position || u.postName || '',
        dept: u.departmentName || u.department || '',
        phone: u.mobile || u.phonenumber || u.phone || '',
        avatar: typeof u.avatar === 'string' ? u.avatar : undefined,
      })),
    )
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
            avatar: typeof u.avatar === 'string' ? u.avatar : undefined,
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
