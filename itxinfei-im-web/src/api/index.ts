/**
 * 桌面端接口层
 *
 * 默认真实后端；页面初值不许再直接读 @/mock 常量（那是演示数据），统一走本层方法 + 加载态。
 * 要演示假数据才把 VITE_USE_MOCK 设为 'true'，此时全局出现「演示数据」横幅。
 *
 * 路径约定：IM 接口自带 /api 前缀（/api/im/*），若依原生接口无前缀（/login、/getInfo）。
 */
import { http, getToken, setToken, clearToken, ApiError, UploadCanceledError } from './http'
export { realtime, type ImRealtime, type RealtimeStatus } from './ws'
import type {
  ChatMessage,
  Session,
  ListResult,
  LoginResult,
  UserProfile,
  RawConversation,
  ConversationMember,
  RawMessage,
  RawUser,
  RawDeptNode,
  RawScheduleEvent,
  RawApproval,
  RawApprovalTemplate,
  RawDocument,
  RawEmail,
  RawDing,
  DingItem,
  RawWorkbenchOverview,
  RawTodo,
  RawApp,
  AttendanceToday,
  AttendanceStats,
} from './types'
import { sessions, messagesOf, messages, me } from '@/mock'
import { DEPARTMENTS, ALL_PEOPLE, MY_GROUPS, findPerson } from '@/mock/org'
import type { Person, Department } from '@/mock/org'
import { EVENTS, WEEK } from '@/mock/calendar'
import type { CalEvent, EventTone, WeekDay } from '@/mock/calendar'
import { APPROVAL_ITEMS, TEMPLATES } from '@/mock/approval'
import type { ApprovalItem } from '@/mock/approval'
import { DOCS, PERSON_SPACES, STORAGE } from '@/mock/docs'
import type { DocItem } from '@/mock/docs'
import { MAILS } from '@/mock/mail'
import type { MailItem } from '@/mock/mail'
import { ATTENDANCE, TODOS, APPROVALS, RECENTS, WORKBENCH_ENTRIES } from '@/mock/workbench'
import type { TodoItem, RecentItem, WorkbenchEntry, ApprovalItem as WbApprovalItem } from '@/mock/workbench'
import type { IconName } from '@/components/base/icons'

/** 默认走真实后端；只有显式写 VITE_USE_MOCK=true 才用本地 mock 数据演示 */
export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'false') === 'true'

/**
 * 当前登录用户 id：由 authApi.profile 回写，供消息归属判定。
 * 真实模式只认这个值，不再拿 mock 账号当「我」。
 */
let currentUserId = ''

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

/** 会话最后消息的完整时间：左栏按今天/昨天/更早分组，不能只靠 HH:mm 猜 */
function toEpoch(value?: string | null): number | undefined {
  if (!value) return undefined
  const t = new Date(value.replace(' ', 'T')).getTime()
  return Number.isFinite(t) ? t : undefined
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
    lastAt: toEpoch(raw.lastMessageTime),
    unread: raw.unreadCount || undefined,
    at: Boolean(raw.hasMention),
    pinned: Boolean(raw.pinned ?? raw.isPinned),
    muted: Boolean(raw.muted ?? raw.isMuted),
    draft: Boolean((raw.draft ?? '').trim()),
    draftText: typeof raw.draft === 'string' ? raw.draft : '',
    avatar: raw.peerAvatar || undefined,
  }
}

/** 文件类消息的扩展名大类：决定气泡图标配色，图片走另一条分支 */
export function fileKindOfName(name?: string | null): 'pdf' | 'doc' | 'xls' | 'zip' | 'other' {
  const n = (name ?? '').toLowerCase()
  if (n.endsWith('.pdf')) return 'pdf'
  if (/\.(docx?|wps|rtf|txt|md|markdown|json|log)$/.test(n)) return 'doc'
  if (/\.(xlsx?|csv)$/.test(n)) return 'xls'
  if (/\.(zip|rar|7z|gz|tar|bz2)$/.test(n)) return 'zip'
  return 'other'
}

function fileKindOf(raw: RawMessage): 'pdf' | 'doc' | 'xls' | 'zip' | 'other' {
  return fileKindOfName(raw.fileName ?? raw.content)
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
  /* isSelf 缺失时按真实登录用户 id 判定；取不到登录 id 就当作他人消息，不回落到 mock 账号 */
  const self =
    raw.isSelf === undefined || raw.isSelf === null
      ? Boolean(currentUserId) && String(raw.senderId ?? '') === currentUserId
      : Boolean(raw.isSelf)
  const fileSize =
    raw.fileSize === undefined || raw.fileSize === null
      ? undefined
      : typeof raw.fileSize === 'number'
        ? raw.fileSize < 1024
          ? `${raw.fileSize} B`
          : raw.fileSize < 1024 * 1024
            ? `${Math.round(raw.fileSize / 1024)} KB`
            : `${(raw.fileSize / (1024 * 1024)).toFixed(1)} MB`
        : raw.fileSize
  // 空字符串一律转 undefined：模板里用 v-if 判空，'' 会当成"有值"渲染出坏图
  const url = (v?: string | null) => (v && v.trim() ? v : undefined)
  return {
    id: String(raw.id),
    sessionId: String(raw.conversationId ?? ''),
    seq: raw.seq === undefined || raw.seq === null || raw.seq === '' ? undefined : Number(raw.seq),
    author: raw.senderName ?? (self ? '我' : ''),
    avatar: url(raw.senderAvatar),
    self,
    kind,
    text: kind === 'text' ? raw.content ?? '' : undefined,
    time: toClock(raw.createdAt ?? raw.sendTime),
    sentAt: parseSentAt(raw),
    edited: Boolean(raw.isEdited),
    fileName: raw.fileName,
    fileSize,
    fileType: kind === 'file' ? fileKindOf(raw) : undefined,
    fileId: raw.fileId === null || raw.fileId === undefined ? undefined : String(raw.fileId),
    fileUrl: url(raw.fileUrl),
    thumbUrl: url(raw.thumbUrl),
    replyTo: mapQuoted(raw.quotedMessage),
  }
}

/** 引用摘要：后端已对撤回/删除的原消息做遮蔽，这里只做字段裁剪与空值兜底 */
/** 服务端毫秒时间戳；兼容只有 "yyyy-MM-dd HH:mm:ss" 字符串的老报文 */
function parseSentAt(raw: RawMessage): number | undefined {
  if (raw.timestamp !== undefined && raw.timestamp !== null && raw.timestamp !== '') {
    const n = Number(raw.timestamp)
    return Number.isFinite(n) && n > 0 ? n : undefined
  }
  const text = raw.createdAt ?? raw.sendTime
  if (!text) return undefined
  // 后端字符串无时区，本地时区直接解析
  const parsed = Date.parse(text.replace(' ', 'T'))
  return Number.isFinite(parsed) ? parsed : undefined
}

/** 引用摘要：后端已对撤回/删除的原消息做遮蔽，这里只做字段裁剪与空值兜底 */
function mapQuoted(raw: RawMessage['quotedMessage']): ChatMessage['replyTo'] {
  if (!raw) return undefined
  const content = (raw.content ?? '').trim()
  const fallback = raw.isFile ? '[文件]' : ''
  const summary = content || fallback
  if (!summary) return undefined
  return {
    id: raw.id === undefined || raw.id === null ? '' : String(raw.id),
    author: raw.senderName ?? '',
    summary: summary.length > 60 ? `${summary.slice(0, 60)}…` : summary,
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
      currentUserId = me.account
      return { userId: me.account, name: me.name, dept: me.role, avatar: me.avatar }
    }
    const raw = await http.get<{ user?: RawUser } & RawUser>('/getInfo')
    const u = raw.user ?? raw
    currentUserId = String(u.userId ?? '')
    return {
      userId: String(u.userId ?? ''),
      name: u.nickName ?? u.userName ?? '',
      dept: u.deptName,
      title: u.postName,
      avatar: u.avatar ?? undefined,
    }
  },

  isLoggedIn(): boolean {
    return USE_MOCK || Boolean(getToken())
  },
}

// ---------------- 消息与会话 ----------------

/** seq 增量同步结果，nextSeq 作为下次请求的 sinceSeq */
export interface SyncResult {
  messages: ChatMessage[]
  nextSeq: number
  hasMore: boolean
}

/** ES 高亮用 <em>，DB 兜底不带标记；统一剥掉后由前端按关键词自行切分，杜绝 v-html 注入面 */
function stripEm(text: string | null | undefined): string {
  return (text ?? '').replace(/<\/?em>/g, '')
}

export interface SearchHit {
  id: string
  conversationId: string
  /** 跨会话搜索时告诉用户这条在哪个会话；会话内搜索可不传 */
  conversationName?: string
  senderName: string
  snippet: string
  sendTime: string
  isSelf: boolean
  type: string
}

export interface SearchPage {
  total: number
  pageNum: number
  pageSize: number
  totalPages: number
  items: SearchHit[]
}

export interface CreateConversationInput {
  type: 'PRIVATE' | 'GROUP'
  /** 单聊：对方用户 ID */
  targetId?: string | number
  groupName?: string
  groupAvatar?: string
  /** 群聊成员；后端 Long 数组，真实模式会过滤非数字 ID */
  memberIds?: Array<string | number>
}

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

  /**
   * 新建单聊/群聊。
   * 单聊若已存在同名会话，mock 直接返回原会话，避免左栏出现两个同名私聊。
   */
  async create(input: CreateConversationInput): Promise<Session> {
    if (USE_MOCK) {
      await wait()
      if (input.type === 'PRIVATE') {
        const person = ALL_PEOPLE.find((p) => String(p.id) === String(input.targetId))
        const name = person?.name ?? String(input.targetId ?? '新会话')
        const existing = sessions.find((s) => !s.group && s.name === name)
        if (existing) return existing
        const created: Session = {
          id: `s-local-${Date.now()}`,
          name,
          group: false,
          online: person?.online,
          subtitle: '暂无消息',
          preview: '',
          time: '',
        }
        sessions.unshift(created)
        return created
      }
      const name = (input.groupName ?? '').trim() || '新群聊'
      const created: Session = {
        id: `s-local-${Date.now()}`,
        name,
        group: true,
        members: (input.memberIds?.length ?? 0) + 1,
        subtitle: '暂无消息',
        preview: '',
        time: '',
      }
      sessions.unshift(created)
      return created
    }

    if (input.type === 'PRIVATE') {
      const targetId = Number(input.targetId)
      if (!Number.isFinite(targetId) || targetId <= 0) throw new ApiError('该联系人缺少有效用户 ID，无法发起会话')
      const raw = await http.post<RawConversation>('/api/im/conversation/create', { type: 'PRIVATE', targetId })
      return mapConversation(raw)
    }
    const memberIds = (input.memberIds ?? [])
      .map((id) => Number(id))
      .filter((id) => Number.isFinite(id) && id > 0)
    const raw = await http.post<RawConversation>('/api/im/conversation/create', {
      type: 'GROUP',
      groupName: input.groupName?.trim(),
      groupAvatar: input.groupAvatar,
      memberIds,
    })
    return mapConversation(raw)
  },

  /** lastId 传当前最早一条的 id 可向上翻页，后端按 id 倒序取 N 条后翻回正序返回 */
  async messages(sessionId: string, lastId?: string, limit = 20): Promise<ChatMessage[]> {
    if (USE_MOCK) {
      await wait()
      return messagesOf(sessionId).length ? messagesOf(sessionId) : [...messages]
    }
    return listOf<RawMessage>(
      await http.get<ListResult<RawMessage>>(`/api/im/message/list/${sessionId}`, { lastId, limit }),
    ).map(mapMessage)
  },

  /** 按 seq 游标增量拉消息：断线重连后补齐断档，nextSeq 作为下次游标 */
  async sync(sessionId: string, sinceSeq: number, limit = 200): Promise<SyncResult> {
    if (USE_MOCK) {
      await wait()
      return { messages: [], nextSeq: sinceSeq, hasMore: false }
    }
    const raw = await http.get<{ messages?: RawMessage[]; nextSeq?: number; hasMore?: boolean }>(
      '/api/im/message/sync',
      { conversationId: sessionId, sinceSeq, limit },
    )
    return {
      messages: (raw.messages ?? []).map(mapMessage),
      nextSeq: Number(raw.nextSeq ?? sinceSeq),
      hasMore: Boolean(raw.hasMore),
    }
  },

  /**
   * 发送消息。type 是后端必填（ImMessageSendRequest），clientMsgId 用于幂等与服务端 ACK 对齐。
   * 文件/图片消息：content 仍需非空（后端 @NotBlank），传文件名；真正的文件信息用 fileId 交给服务端回填。
   */
  async send(
    sessionId: string,
    content: string,
    clientMsgId?: string,
    meta?: {
      type?: 'TEXT' | 'IMAGE' | 'FILE'
      fileId?: string
      fileName?: string
      fileSize?: number
      /** 引用回复的原消息 id */
      replyToMessageId?: string
      /** @ 提及的用户 id：正文写 @昵称，元数据负责让后端落提及记录 */
      mentionInfo?: { userIds: number[]; mentionAll?: boolean }
    },
  ): Promise<RawMessage> {
    if (USE_MOCK) {
      await wait()
      return {
        id: `local-${Date.now()}`,
        conversationId: sessionId,
        content,
        type: meta?.type ?? 'TEXT',
        senderName: '我',
        isSelf: true,
        createdAt: new Date().toISOString(),
        fileId: meta?.fileId,
        fileName: meta?.fileName,
        fileSize: meta?.fileSize,
      }
    }
    const conversationId = Number(sessionId)
    return http.post<RawMessage>('/api/im/message/send', {
      conversationId: Number.isFinite(conversationId) ? conversationId : sessionId,
      type: meta?.type ?? 'TEXT',
      content,
      clientMsgId,
      ...(meta?.fileId ? { fileId: Number(meta.fileId) || meta.fileId } : {}),
      ...(meta?.fileName ? { fileName: meta.fileName } : {}),
      ...(meta?.fileSize ? { fileSize: meta.fileSize } : {}),
      ...(meta?.replyToMessageId ? { replyToMessageId: Number(meta.replyToMessageId) || meta.replyToMessageId } : {}),
      ...(meta?.mentionInfo ? { mentionInfo: meta.mentionInfo } : {}),
    })
  },

  /**
   * 会话内消息搜索。后端优先走 ES（命中片段带 <em>），索引不可用时回落 DB 扫描。
   * 只按 conversationId 检索，跨会话搜索留给后面的全局搜索。
   */
  async searchMessages(sessionId: string, keyword: string, pageNum = 1, pageSize = 20): Promise<SearchPage> {
    if (USE_MOCK) {
      await wait()
      const pool = sessionId
        ? messagesOf(sessionId).length
          ? messagesOf(sessionId)
          : messages.filter((m) => String(m.sessionId ?? '') === sessionId)
        : sessions.flatMap((s) =>
            messagesOf(s.id).length
              ? messagesOf(s.id).map((m) => ({ ...m, sessionId: String(m.sessionId ?? s.id) }))
              : messages.filter((m) => String(m.sessionId ?? '') === s.id),
          )
      const lower = keyword.toLowerCase()
      const matched = pool.filter(
        (m) => (m.text ?? '').toLowerCase().includes(lower) || (m.fileName ?? '').toLowerCase().includes(lower),
      )
      const start = (pageNum - 1) * pageSize
      return {
        total: matched.length,
        pageNum,
        pageSize,
        totalPages: Math.max(1, Math.ceil(matched.length / pageSize)),
        items: matched.slice(start, start + pageSize).map((m) => {
          const cid = String(m.sessionId ?? sessionId)
          return {
            id: String(m.id),
            conversationId: cid,
            conversationName: sessions.find((s) => s.id === cid)?.name,
            senderName: m.self ? '我' : (m.author ?? '未知用户'),
            snippet: (m.text ?? m.fileName ?? '').slice(0, 160),
            sendTime: m.time ?? '',
            isSelf: Boolean(m.self),
            type: m.kind === 'image' ? 'IMAGE' : m.kind === 'file' ? 'FILE' : 'TEXT',
          }
        }),
      }
    }
    const raw = await http.post<{
      total?: number
      pageNum?: number
      pageSize?: number
      totalPages?: number
      items?: Array<{
        id?: number | string
        conversationId?: number | string
        conversationName?: string
        senderName?: string
        type?: string
        content?: string
        highlightSnippet?: string
        sendTime?: string
        isSelf?: boolean
      }>
    }>('/api/im/message/search', {
      // 会话 id 传空就是跨会话检索；后端 conversationId 可空，并按 userId 限定可见会话
      ...(sessionId ? { conversationId: Number.isFinite(Number(sessionId)) ? Number(sessionId) : sessionId } : {}),
      keyword,
      pageNum,
      pageSize,
      includeRevoked: false,
      exactMatch: false,
    })
    const items = (raw?.items ?? []).map((it) => {
      const type = it.type ?? 'TEXT'
      const snippet =
        stripEm(it.highlightSnippet) ||
        (type === 'IMAGE' ? '[图片]' : type === 'FILE' ? '[文件]' : stripEm(it.content))
      return {
        id: String(it.id ?? ''),
        conversationId: String(it.conversationId ?? ''),
        conversationName: it.conversationName,
        senderName: it.senderName ?? '未知用户',
        snippet: snippet.slice(0, 160),
        sendTime: it.sendTime ?? '',
        isSelf: Boolean(it.isSelf),
        type,
      }
    })
    return {
      total: Number(raw?.total ?? items.length),
      pageNum: Number(raw?.pageNum ?? pageNum),
      pageSize: Number(raw?.pageSize ?? pageSize),
      totalPages: Number(raw?.totalPages ?? 1),
      items,
    }
  },

  /** 跨会话搜消息：同一个检索服务，只是不带 conversationId */
  searchGlobal(keyword: string, pageNum = 1, pageSize = 20): Promise<SearchPage> {
    return this.searchMessages('', keyword, pageNum, pageSize)
  },

  /** 撤回：服务端标记 is_revoked 并广播，被引用过的消息会同时做遮蔽 */
  async recall(messageId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.del(`/api/im/message/${messageId}/recall`)
  },

  /**
   * 删除（标记删除，不做物理删除）：仅影响自己的视图，但被引用场景由服务端遮蔽。
   * 后端对非发送者的删除请求会拒（400），这里不预先判断，交给服务端裁决。
   */
  async removeMessage(messageId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.del(`/api/im/message/${messageId}`)
  },

  async markRead(conversationId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put('/api/im/message/mark-read', { conversationId })
  },

  /** 手动标为未读：让处理完的会话重新挂 1 条待办 */
  async markUnread(conversationId: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/markAsUnread`)
  },

  /** 会话成员：群信息面板用，mock 按会话人数生成，真实模式读后端 */
  async members(conversationId: string): Promise<ConversationMember[]> {
    if (USE_MOCK) {
      await wait()
      const s = sessions.find((x) => String(x.id) === String(conversationId))
      const count = Math.max(1, Number(s?.members ?? 2))
      const others = ALL_PEOPLE.slice(0, Math.max(0, count - 1)).map<ConversationMember>((p) => ({
        userId: String(p.id),
        name: p.name,
      }))
      return [...others, { userId: 'me', name: '我' }]
    }
    const raw = await http.get<ListResult<Record<string, unknown>>>(
      `/api/im/conversationMember/${conversationId}/members`,
    )
    return listOf<Record<string, unknown>>(raw).map((m) => ({
      userId: String(m.userId ?? m.user_id ?? ''),
      name: String(m.userNickname ?? m.user_nickname ?? m.nickname ?? '成员'),
      avatar: typeof m.userAvatar === 'string' ? m.userAvatar : undefined,
    }))
  },

  /** 草稿落库到 im_user_session，换设备/重进页面还能恢复 */
  async saveDraft(conversationId: string, draft: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/draft`, { draft })
  },

  /** 置顶/取消置顶：后端是 @RequestParam，必须走 query，放 body 会 500 */
  async pin(conversationId: string, pinned: boolean): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/pinned`, undefined, { pinned })
  },

  /** 免打扰开关：同样是 @RequestParam，走 query */
  async mute(conversationId: string, muted: boolean): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/conversation/${conversationId}/muted`, undefined, { muted })
  },
}

/** 上传后的文件资产（对应后端 ImFileVO），fileUrl/thumbUrl 是服务端现签的临时地址 */
export interface UploadedFile {
  fileId: string
  fileName: string
  fileSize: number
  /** image/video/audio/document/other */
  fileType: string
  fileExtension: string
  fileUrl?: string
  thumbUrl?: string
}

export const fileApi = {
  /** 表单上传（multipart），后端落对象存储并返回 fileId + 预签名地址 */
  async upload(file: File, opts: { signal?: AbortSignal; onProgress?: (percent: number) => void } = {}): Promise<UploadedFile> {
    if (USE_MOCK) {
      // mock 也走分段进度，验收能看到「上传中 45%」和取消；真实上传由 XHR 上报
      for (const p of [8, 26, 48, 72, 90, 100]) {
        if (opts.signal?.aborted) throw new UploadCanceledError()
        opts.onProgress?.(p)
        await wait(90)
      }
      if (opts.signal?.aborted) throw new UploadCanceledError()
      return {
        fileId: `mock-${Date.now()}`,
        fileName: file.name,
        fileSize: file.size,
        fileType: file.type.startsWith('image/') ? 'image' : 'other',
        fileExtension: file.name.split('.').pop() ?? '',
        fileUrl: URL.createObjectURL(file),
      }
    }
    const form = new FormData()
    form.append('file', file, file.name)
    const raw = await http.upload<{
      fileId?: string | number
      fileName?: string
      fileSize?: number
      fileType?: string
      fileExtension?: string
      fileUrl?: string | null
      thumbUrl?: string | null
    }>('/api/im/file/upload', form, { signal: opts.signal, onProgress: opts.onProgress })
    if (!raw?.fileId) throw new Error('上传未返回 fileId')
    return {
      fileId: String(raw.fileId),
      fileName: raw.fileName ?? file.name,
      fileSize: raw.fileSize ?? file.size,
      fileType: raw.fileType ?? 'other',
      fileExtension: raw.fileExtension ?? (file.name.split('.').pop() ?? ''),
      fileUrl: raw.fileUrl ?? undefined,
      thumbUrl: raw.thumbUrl ?? undefined,
    }
  },

  /** 重新签一个访问地址：消息里的预签名 URL 有时效，图片加载失败时用它刷新 */
  async previewUrl(fileId: string): Promise<string | undefined> {
    if (USE_MOCK) return undefined
    const raw = await http.get<string | { url?: string }>(`/api/im/file/preview/${fileId}`)
    return typeof raw === 'string' ? raw : raw?.url
  },
}

/** @提及聚合项，对应后端 ImMentionItemVO */
export interface MentionItem {
  mentionId: number
  messageId: number
  conversationId: number
  conversationName?: string | null
  conversationType?: string | null
  senderId?: number | null
  senderName?: string | null
  messageType?: string | null
  /** 服务端已解密并截断的正文摘要 */
  content: string
  isRevoked?: number | null
  createTime?: string | null
}

export interface MentionableUser {
  userId: string
  name: string
  avatar?: string
}

export const mentionApi = {
  /** 当前会话可 @ 的成员：优先用后端过滤，前端只做本地兜底筛选 */
  async users(conversationId: string, keyword = ''): Promise<MentionableUser[]> {
    if (USE_MOCK) {
      await wait()
      const list = await chatApi.members(conversationId)
      return list
        .filter((m) => m.userId !== 'me')
        .filter((m) => (keyword ? m.name.toLowerCase().includes(keyword.toLowerCase()) : true))
        .map((m) => ({ userId: m.userId, name: m.name, avatar: m.avatar }))
    }
    const raw = await http.get<Array<Record<string, unknown>>>(
      `/api/im/mention/users/${conversationId}${keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''}`,
    )
    return (raw ?? []).map((u) => ({
      userId: String(u.userId ?? ''),
      name: String(u.displayName ?? u.nickname ?? u.userName ?? '成员'),
      avatar: typeof u.avatar === 'string' ? u.avatar : undefined,
    }))
  },

  /** 未读@我 的聚合列表，带会话名/发送人/摘要，可直接渲染 */
  async unreadItems(limit = 50): Promise<MentionItem[]> {
    if (USE_MOCK) {
      await wait()
      return []
    }
    return listOf<MentionItem>(
      await http.get<ListResult<MentionItem>>(`/api/im/mention/unread/items?limit=${limit}`),
    )
  },

  /** 按消息维度把当前用户在该消息上的提及标已读 */
  async markMessageRead(messageId: number): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    await http.put(`/api/im/mention/${messageId}/read`, {})
  },
}

// ---------------- 通讯录 ----------------

/**
 * 后端部门树里存在大量重复同名节点（同一 name+parentId 被反复写入），
 * 这里按 name+parentId 去重并拍平成部门列表，避免左栏出现十条同名部门。
 */
function dedupeDepts(tree: RawDeptNode[]): RawDeptNode[] {
  const seen = new Set<string>()
  const out: RawDeptNode[] = []
  const walk = (list: RawDeptNode[]) => {
    for (const node of list) {
      const label = node.name ?? node.deptName ?? ''
      const key = `${node.parentId ?? ''}|${label}`
      if (seen.has(key)) continue
      seen.add(key)
      out.push(node)
      if (Array.isArray(node.children)) walk(node.children)
    }
  }
  walk(tree)
  return out
}

/** 成员接口 / 用户接口的字段名不一致，统一映射成页面 Person */
function mapPerson(raw: RawUser, deptName: string): Person {
  const uid = String(raw.userId ?? raw.id ?? '')
  return {
    name: raw.nickname || raw.nickName || raw.username || raw.userName || `用户${uid}`,
    title: raw.position || raw.postName || '',
    dept: raw.departmentName || raw.deptName || deptName,
    id: uid,
    email: raw.email ?? '',
    phone: raw.mobile ?? raw.phone ?? '',
    station: '',
    reportsTo: '',
    online: Boolean(raw.online),
    avatar: typeof raw.avatar === 'string' ? raw.avatar : undefined,
  }
}

export const contactApi = {
  /** 页面直用数据：部门树（带成员）+ 我的群组 */
  async page(): Promise<{ departments: Department[]; groups: typeof MY_GROUPS }> {
    if (USE_MOCK) {
      await wait()
      return { departments: DEPARTMENTS, groups: MY_GROUPS }
    }

    const nodes = dedupeDepts(
      listOf<RawDeptNode>(await http.get<ListResult<RawDeptNode>>('/api/im/organization/department/tree')),
    )

    const departments: Department[] = await Promise.all(
      nodes.map(async (node) => {
        const name = node.name ?? node.deptName ?? '未命名部门'
        let members: RawUser[] = []
        try {
          members = listOf<RawUser>(
            await http.get<ListResult<RawUser>>(`/api/im/organization/department/${node.id}/members`),
          )
        } catch {
          members = []
        }
        // 同一部门里同一 userId 出现多次是重复写入，按人去重后再映射
        const seen = new Set<string>()
        const people: Person[] = []
        for (const u of members) {
          const uid = String(u.userId ?? u.id ?? '')
          if (seen.has(uid)) continue
          seen.add(uid)
          people.push(mapPerson(u, name))
        }
        return { name, head: node.leaderName ?? '', people }
      }),
    )

    // 所有部门都没挂人时退回全员列表，避免整页空白
    if (departments.every((d) => d.people.length === 0)) {
      try {
        const users = listOf<RawUser>(await http.get<ListResult<RawUser>>('/api/im/user/list'))
        if (users.length) {
          departments.unshift({
            name: '未分配成员',
            head: '',
            people: users.map((u) => mapPerson(u, '未分配成员')),
          })
        }
      } catch {
        /* 忽略，保持空态 */
      }
    }

    // 「我的群」没有真实接口（/group/list 是好友分组名，不是群），宁可空着也不拿演示群组冒充
    return { departments, groups: [] }
  },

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

  /** 「我的群」暂无真实接口：真实模式返回空数组，演示模式才用本地群组 */
  myGroups() {
    return USE_MOCK ? MY_GROUPS : []
  },
}

// ---------------- 日历 ----------------

/** 后端色值 → 页面 5 档色调；缺失或不认识时按 id 稳定散列 */
const TONE_BY_COLOR: Record<string, EventTone> = {
  '#1b7dff': 'brand',
  '#00b42a': 'success',
  '#ff7d00': 'warning',
  '#722ed1': 'purple',
  '#f5319d': 'pink',
}
const TONE_LIST: EventTone[] = ['brand', 'success', 'warning', 'purple', 'pink']

function toneOf(color: string | undefined, seed: string): EventTone {
  const hit = color ? TONE_BY_COLOR[color.toLowerCase()] : undefined
  if (hit) return hit
  const n = seed.split('').reduce((a, c) => a + c.charCodeAt(0), 0)
  return TONE_LIST[n % TONE_LIST.length]
}

/** 'yyyy-MM-dd HH:mm:ss' → 小数小时 */
function hourOf(raw: string): number {
  const [h, m] = raw.slice(11, 16).split(':').map(Number)
  return (h || 0) + (m || 0) / 60
}

/** 日程 → 页面事件块；不在本周的（day = -1）丢弃 */
function mapSchedule(raw: RawScheduleEvent, week: WeekDay[]): CalEvent | null {
  const startAt = String(raw.startTime ?? '')
  const day = week.findIndex((w) => w.iso === startAt.slice(0, 10))
  if (day < 0) return null
  const start = hourOf(startAt)
  const end = Math.max(hourOf(String(raw.endTime ?? startAt)), start + 0.5)
  return {
    id: String(raw.id),
    day,
    start,
    end,
    title: raw.title || '未命名日程',
    tone: toneOf(raw.color, String(raw.id)),
    place: raw.location || undefined,
    owner: raw.userName || undefined,
  }
}

/** 真实后端：按时间区间拉日程（签名是 startTime/endTime，格式 yyyy-MM-dd HH:mm:ss） */
function fetchScheduleRange(start: string, end: string): Promise<RawScheduleEvent[]> {
  const withTime = (d: string, tail: string) => (d.length === 10 ? `${d} ${tail}` : d)
  return http
    .get<ListResult<RawScheduleEvent>>('/api/im/schedule/range', {
      startTime: withTime(start, '00:00:00'),
      endTime: withTime(end, '23:59:59'),
    })
    .then((res) => listOf<RawScheduleEvent>(res))
}

export const calendarApi = {
  /** 页面直用数据：本周日程块 */
  async page(): Promise<CalEvent[]> {
    if (USE_MOCK) {
      await wait()
      return EVENTS.map((e) => ({ ...e }))
    }
    const first = WEEK[0]?.iso ?? ''
    const last = WEEK[6]?.iso ?? first
    const list = await fetchScheduleRange(first, last)
    return list.map((raw) => mapSchedule(raw, WEEK)).filter((e): e is CalEvent => e !== null)
  },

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
    // 后端签名是 startTime/endTime，格式 yyyy-MM-dd HH:mm:ss；只给日期时补时分秒
    return fetchScheduleRange(start, end)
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

/** 后端模板 category（中文）→ 页面审批类型 */
const APPROVAL_TYPE_BY_CATEGORY: Record<string, ApprovalItem['type']> = {
  请假: 'leave',
  报销: 'expense',
  出差: 'travel',
  采购: 'purchase',
}

/** "2026-11-18 12:11:20" → "11/18 12:11" */
function shortStamp(input?: string): string {
  if (!input) return ''
  const m = /^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})/.exec(input)
  return m ? `${m[2]}/${m[3]} ${m[4]}:${m[5]}` : input
}

function mapApproval(
  raw: RawApproval,
  typeById: Map<string, ApprovalItem['type']>,
  mine = false,
): ApprovalItem {
  const params = (raw.params ?? raw.formData ?? {}) as Record<string, unknown>
  const st = String(raw.status ?? '').toLowerCase()
  const status: ApprovalItem['status'] = st === 'approved' ? 'approved' : st === 'rejected' ? 'rejected' : 'pending'
  const time = shortStamp(raw.applyTime ?? raw.submitTime)
  return {
    id: String(raw.id),
    type: typeById.get(String(raw.templateId)) ?? 'leave',
    title: raw.title || '未命名审批',
    applicant: raw.applicantName || '',
    dept: raw.deptName || '',
    fields: Object.entries(params)
      .filter(([, v]) => v !== null && v !== undefined && v !== '')
      .map(([k, v]) => ({ label: k, value: String(v) })),
    submittedAt: time,
    status,
    urgent: Boolean(raw.urgent),
    mine,
    flow: [{ name: raw.applicantName || '发起人', role: '发起人', action: '提交申请', time, state: 'done' }],
  }
}

export const approvalApi = {
  /** 三个列表合并成页面用的 ApprovalItem[]；mine 项带 mine 标记 */
  async list(): Promise<ApprovalItem[]> {
    if (USE_MOCK) {
      await wait()
      return APPROVAL_ITEMS.map((a) => ({ ...a }))
    }

    const [pendingRes, mineRes, doneRes, tplRes] = await Promise.allSettled([
      http.get<ListResult<RawApproval>>('/api/im/approval/pending'),
      http.get<ListResult<RawApproval>>('/api/im/approval/my'),
      http.get<ListResult<RawApproval>>('/api/im/approval/processed'),
      http.get<ListResult<RawApprovalTemplate>>('/api/im/approval/templates'),
    ])

    const typeById = new Map<string, ApprovalItem['type']>()
    if (tplRes.status === 'fulfilled') {
      for (const t of listOf<RawApprovalTemplate>(tplRes.value)) {
        const mapped = APPROVAL_TYPE_BY_CATEGORY[t.category ?? '']
        if (mapped) typeById.set(String(t.id), mapped)
      }
    }

    const byId = new Map<string, ApprovalItem>()
    const take = (res: PromiseSettledResult<ListResult<RawApproval>>, mine: boolean) => {
      if (res.status !== 'fulfilled') return
      for (const raw of listOf<RawApproval>(res.value)) {
        const id = String(raw.id)
        const existing = byId.get(id)
        if (existing && (mine || !existing.mine)) continue
        byId.set(id, mapApproval(raw, typeById, mine))
      }
    }
    take(mineRes, true)
    take(pendingRes, false)
    take(doneRes, false)

    return [...byId.values()].sort((a, b) => (a.submittedAt < b.submittedAt ? 1 : -1))
  },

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

const DOC_TYPES = ['doc', 'sheet', 'slide', 'pdf', 'mind']

/** 后端文档没有"空间"概念，统一挂全员共享；owner 名称未 join 时用当前用户昵称兜底 */
function mapDoc(raw: RawDocument, meId: string, meName: string): DocItem {
  const ownerId = String(raw.ownerId ?? '')
  const isMine = Boolean(meId) && ownerId === meId
  const owner = raw.ownerName || (isMine ? meName : ownerId ? `用户${ownerId}` : '他人')
  const t = String(raw.docType ?? 'doc').toLowerCase()
  const type = (DOC_TYPES.includes(t) ? t : 'doc') as DocItem['type']
  return {
    id: String(raw.id),
    name: raw.title || '未命名文档',
    type,
    space: '全员共享',
    owner,
    updated: shortStamp(raw.lastModifiedTime ?? raw.updatedAt ?? raw.createTime),
    size: raw.version ? `v${raw.version}` : '',
    starred: Boolean(raw.isStarred ?? raw.starred),
    shared: false,
    mine: isMine,
  }
}

export const docsApi = {
  /** mock 正文：真实模式读后端 content，mock 给一份可编辑的初始文本 */
  mockContents: {} as Record<string, string>,

  /** 页面直用数据：mock 直接给常量，真实模式拉列表并补当前用户 id 判断归属 */
  async page(): Promise<DocItem[]> {
    if (USE_MOCK) {
      await wait()
      return DOCS.map((d) => ({ ...d }))
    }
    const info = await http.get<{ user?: RawUser } & RawUser>('/getInfo').catch(() => null)
    const meId = String((info as { user?: RawUser } | null)?.user?.userId ?? (info as RawUser | null)?.userId ?? '')
    const meName =
      (info as { user?: RawUser } | null)?.user?.nickName ||
      (info as RawUser | null)?.nickName ||
      (info as { user?: RawUser } | null)?.user?.userName ||
      '我'
    const list = await http.get<ListResult<RawDocument>>('/api/im/document/list', { type: 'all' })
    return listOf<RawDocument>(list).map((d) => mapDoc(d, meId, meName))
  },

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
      const doc = DOCS.find((d) => String(d.id) === String(id))
      if (!doc) return null
      return {
        id: doc.id,
        title: doc.name,
        docType: doc.type,
        content:
          docsApi.mockContents[id] ??
          `${doc.name}\n\n一、背景\n\n这是「${doc.name}」的正文示例，可直接编辑后保存。\n\n二、要点\n\n1. 桌面端支持标题与正文编辑，保存后版本号递增。\n2. mock 数据只存在当前会话，刷新页面会恢复初始内容。\n3. 真实模式会把标题和正文提交到 /api/im/document/update。`,
      }
    }
    return http.get<RawDocument>(`/api/im/document/${id}`)
  },

  /** 保存标题与正文；autoSave=false 让后端按一次修改生成新版本 */
  async save(id: string, payload: { title: string; content: string }): Promise<void> {
    if (USE_MOCK) {
      await wait()
      docsApi.mockContents[id] = payload.content
      const doc = DOCS.find((d) => String(d.id) === String(id))
      if (doc) doc.name = payload.title
      return
    }
    await http.put('/api/im/document/update', { id, ...payload, autoSave: false })
  },

  async search(keyword: string): Promise<RawDocument[]> {
    if (USE_MOCK) {
      await wait()
      return DOCS.filter((d) => d.name.includes(keyword)).map((d) => ({ id: d.id, title: d.name }))
    }
    return listOf<RawDocument>(await http.get<ListResult<RawDocument>>('/api/im/document/search', { keyword }))
  },

  async star(id: string, starred = true): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    // 后端 starred 是必填 query 参数
    await http.post(`/api/im/document/${id}/star`, undefined, { starred })
  },

  /** 新建文档：后端只返回 id，列表需重新拉取才能拿到所有者/时间等完整字段 */
  async create(payload: { title: string; docType: string; content?: string }): Promise<string> {
    if (USE_MOCK) {
      await wait()
      return `local-${Date.now()}`
    }
    const id = await http.post<number | string>('/api/im/document/create', payload)
    return String(id)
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

function mapMail(raw: RawEmail): MailItem {
  const text = (raw.textContent ?? raw.content ?? raw.summary ?? '').trim()
  const paragraphs = text
    ? text
        .split(/\n+/)
        .map((s) => s.trim())
        .filter(Boolean)
    : []
  const folderRaw = String(raw.folder ?? '').toUpperCase()
  // 后端实际取值：INBOX / DRAFTS / TRASH（无 SENT）；漏映射会让垃圾箱与草稿箱在刷新后"复活"回收件箱
  const mailbox: MailItem['folder'] =
    folderRaw === 'TRASH'
      ? 'trash'
      : folderRaw === 'DRAFT' || folderRaw === 'DRAFTS'
        ? 'draft'
        : folderRaw === 'SENT'
          ? 'sent'
          : 'inbox'
  return {
    id: String(raw.id),
    from: raw.senderName || raw.senderEmail || '未知发件人',
    email: raw.senderEmail || raw.senderAddress || '',
    to: raw.receiverName || '我',
    subject: raw.subject || '（无主题）',
    summary: text.slice(0, 40),
    body: paragraphs.length ? paragraphs : ['（无正文）'],
    time: shortStamp(raw.receiveTime ?? raw.sentAt ?? raw.sendTime ?? raw.createTime),
    unread: !raw.isRead,
    starred: Boolean(raw.isStarred ?? raw.starred),
    folder: mailbox,
    attachments: raw.attachmentCount
      ? [{ name: `附件 × ${raw.attachmentCount}`, size: '' }]
      : [],
    ccs: raw.cc ? [raw.cc] : [],
  }
}

export const mailApi = {
  /** 页面用的 MailItem[]：mock 直接返回常量，真实模式把邮件列表映射成阅读区结构 */
  async page(): Promise<MailItem[]> {
    if (USE_MOCK) {
      await wait()
      return MAILS.map((m) => ({ ...m }))
    }
    // 列表接口按 folder 过滤且默认 INBOX：只拉一次会让草稿箱 / 垃圾箱永远为空。三档并行拉全后本地分组
    const [inbox, drafts, trash] = await Promise.all([
      http.get<ListResult<RawEmail>>('/api/im/email/list', { folder: 'INBOX' }),
      http.get<ListResult<RawEmail>>('/api/im/email/list', { folder: 'DRAFTS' }),
      http.get<ListResult<RawEmail>>('/api/im/email/list', { folder: 'TRASH' }),
    ])
    return [
      ...listOf<RawEmail>(inbox),
      ...listOf<RawEmail>(drafts),
      ...listOf<RawEmail>(trash),
    ].map(mapMail)
  },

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

  async star(id: string, starred = true): Promise<void> {
    if (USE_MOCK) {
      await wait()
      return
    }
    // 后端该接口 starred 是必填 query 参数，不传会 500
    await http.put(`/api/im/email/${id}/star`, undefined, { starred })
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

export interface SendDingInput {
  /** 发往哪个会话；目标用户为空时后端发给会话全部成员 */
  conversationId: string | number
  content: string
  dingType?: 'APP' | 'SMS' | 'CALL'
  priority?: 'NORMAL' | 'URGENT'
  targetUsers?: Array<string | number>
  expireHours?: number
  receiptRequired?: boolean
}

/** 后端 DING 实体 → 页面统一结构；收发方向由调用方传 mine */
function mapDing(raw: RawDing, mine: boolean): DingItem {
  const senderName =
    raw.senderName || raw.sender?.nickName || raw.sender?.userName || raw.fromName || (mine ? '我' : '同事')
  return {
    id: String(raw.id ?? ''),
    conversationId: String(raw.conversationId ?? ''),
    content: String(raw.content ?? raw.title ?? ''),
    senderName,
    dingType: String(raw.dingType ?? 'APP'),
    priority: String(raw.priority ?? 'NORMAL'),
    status: Number(raw.confirmed) === 1 ? 'CONFIRMED' : String(raw.status ?? 'SENT'),
    isRead: Boolean(raw.isRead),
    createTime: String(raw.createTime ?? raw.createdAt ?? ''),
    mine,
  }
}

/** mock 下的 DING 收发记录，发送后能立刻在「我发出」里看到 */
let mockDings: DingItem[] = [
  {
    id: 'mock-ding-1',
    conversationId: 's-1',
    content: '下午 4 点前把评审结论同步到群里',
    senderName: '李四',
    dingType: 'APP',
    priority: 'URGENT',
    status: 'SENT',
    isRead: false,
    createTime: new Date(Date.now() - 25 * 60 * 1000).toISOString(),
    mine: false,
  },
  {
    id: 'mock-ding-2',
    conversationId: 's-2',
    content: '部署架构图已更新，请确认',
    senderName: '王五',
    dingType: 'APP',
    priority: 'NORMAL',
    status: 'SENT',
    isRead: false,
    createTime: new Date(Date.now() - 3 * 60 * 60 * 1000).toISOString(),
    mine: false,
  },
]

export const dingApi = {
  async received(): Promise<DingItem[]> {
    if (USE_MOCK) {
      await wait()
      return mockDings.filter((d) => !d.mine)
    }
    return listOf<RawDing>(await http.get<ListResult<RawDing>>('/api/im/ding/received')).map((d) => mapDing(d, false))
  },

  async sent(): Promise<DingItem[]> {
    if (USE_MOCK) {
      await wait()
      return mockDings.filter((d) => d.mine)
    }
    return listOf<RawDing>(await http.get<ListResult<RawDing>>('/api/im/ding/sent')).map((d) => mapDing(d, true))
  },

  async send(input: SendDingInput): Promise<string> {
    if (USE_MOCK) {
      await wait()
      const id = `mock-ding-${Date.now()}`
      mockDings = [
        {
          id,
          conversationId: String(input.conversationId),
          content: input.content.trim(),
          senderName: '我',
          dingType: input.dingType ?? 'APP',
          priority: input.priority ?? 'NORMAL',
          status: 'SENT',
          isRead: true,
          createTime: new Date().toISOString(),
          mine: true,
        },
        ...mockDings,
      ]
      return id
    }
    const conversationId = Number(input.conversationId)
    if (!Number.isFinite(conversationId) || conversationId <= 0) throw new ApiError('当前会话缺少有效 ID，无法发送 DING')
    const targetUsers = (input.targetUsers ?? [])
      .map((id) => Number(id))
      .filter((id) => Number.isFinite(id) && id > 0)
    const id = await http.post<number>('/api/im/ding/send', {
      conversationId,
      content: input.content.trim(),
      dingType: input.dingType ?? 'APP',
      priority: input.priority ?? 'NORMAL',
      // 空数组会被后端当成“指定了 0 个接收人”，不传才是“会话全员”
      ...(targetUsers.length ? { targetUsers } : {}),
      expireHours: input.expireHours ?? 24,
      receiptRequired: input.receiptRequired ?? true,
    })
    return String(id)
  },

  async markRead(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      const item = mockDings.find((d) => d.id === id)
      if (item) item.isRead = true
      return
    }
    await http.put(`/api/im/ding/${id}/read`)
  },

  async confirm(id: string): Promise<void> {
    if (USE_MOCK) {
      await wait()
      const item = mockDings.find((d) => d.id === id)
      if (item) {
        item.status = 'CONFIRMED'
        item.isRead = true
      }
      return
    }
    await http.put(`/api/im/ding/${id}/confirm`)
  },
}

// ---------------- 考勤打卡 ----------------

/** mock 打卡状态：只用于本地演示，真实模式走后端 /api/im/attendance */
let mockToday: AttendanceToday = {
  attendanceDate: new Date().toISOString().slice(0, 10),
  checkInTime: `${new Date().toISOString().slice(0, 10)}T09:02:00`,
  checkInStatus: 'NORMAL',
  checkInLocation: ATTENDANCE.location,
}
const mockAttStats: AttendanceStats = { attendanceDays: 20, lateCount: ATTENDANCE.late, earlyCount: ATTENDANCE.early, workDays: 22 }

export const attendanceApi = {
  async today(): Promise<AttendanceToday> {
    if (USE_MOCK) {
      await wait()
      return { ...mockToday }
    }
    return http.get<AttendanceToday>('/api/im/attendance/today')
  },

  async stats(year: number, month: number): Promise<AttendanceStats> {
    if (USE_MOCK) {
      await wait()
      return { ...mockAttStats }
    }
    return http.get<AttendanceStats>('/api/im/attendance/statistics', { year, month })
  },

  /** clock 为 'HH:mm' 的当前时间，仅用于本地 mock 展示 */
  async punch(kind: 'in' | 'out', location?: string): Promise<AttendanceToday> {
    if (USE_MOCK) {
      await wait()
      const now = new Date()
      const time = `${now.toISOString().slice(0, 10)}T${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:00`
      if (kind === 'in') mockToday = { ...mockToday, checkInTime: time, checkInStatus: 'NORMAL', checkInLocation: location || ATTENDANCE.location }
      else mockToday = { ...mockToday, checkOutTime: time, checkOutStatus: 'NORMAL', checkOutLocation: location || ATTENDANCE.location }
      return { ...mockToday }
    }
    const url = kind === 'in' ? '/api/im/attendance/checkIn' : '/api/im/attendance/checkOut'
    return http.post<AttendanceToday>(url, undefined, { location, deviceInfo: 'desktop' })
  },
}

// ---------------- 工作台 ----------------
/** 工作台页面直用数据：mock 直接给常量，真实模式拼真实接口 */
export interface WorkbenchPage {
  meName: string
  dept: string
  stats: {
    todayMessages: number
    unread: number
    todoCount: number
    approvalCount: number
    conversations: number
    ding: number
    online: boolean
  }
  todos: TodoItem[]
  approvals: WbApprovalItem[]
  recents: RecentItem[]
  entries: WorkbenchEntry[]
}

/** 工作台个性化布局：入口池的显示子集与顺序；空数组表示全部显示 */
export interface WorkbenchLayout {
  entries: string[]
}

/* v2：v1 的 { shortcuts, apps } 双数组口径作废，旧 localStorage 数据直接忽略 */
const LAYOUT_KEY = 'itxinfei-im.workbench.layout.v2'

const WORKBENCH_ICONS: IconName[] = ['grid', 'docs', 'file', 'calendar', 'message', 'clock', 'briefcase', 'users', 'star', 'checkCircle']
const WORKBENCH_TONES: WorkbenchEntry['tone'][] = ['brand', 'warning', 'purple', 'success', 'pink', 'brown']

/** 'yyyy-MM-dd' → 相对日文案：今天 / 明天 / M/D（过期标红靠 tone 表达） */
function dueOf(raw?: string): { dueShort: string; overdue: boolean } {
  if (!raw) return { dueShort: '', overdue: false }
  const iso = raw.slice(0, 10)
  const today = new Date()
  const todayIso = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
  const diff = Math.round((new Date(`${iso}T00:00:00`).getTime() - new Date(`${todayIso}T00:00:00`).getTime()) / 86400000)
  if (diff === 0) return { dueShort: '今天', overdue: false }
  if (diff === 1) return { dueShort: '明天', overdue: false }
  return { dueShort: `${Number(iso.slice(5, 7))}/${Number(iso.slice(8, 10))}`, overdue: diff < 0 }
}

const DOC_ICON: Record<string, IconName> = { doc: 'docs', sheet: 'grid', slide: 'video', pdf: 'file', mind: 'star' }
const DOC_TONE: Record<string, RecentItem['tone']> = { doc: 'warning', sheet: 'success', slide: 'purple', pdf: 'brand', mind: 'brown' }

export const workbenchApi = {
  async overview(): Promise<RawWorkbenchOverview> {
    if (USE_MOCK) {
      await wait()
      return { todos: TODOS, approvals: APPROVALS, recents: RECENTS, entries: WORKBENCH_ENTRIES, attendance: { ...ATTENDANCE } }
    }
    return http.get<RawWorkbenchOverview>('/api/im/workbench/overview')
  },

  /** 页面直用数据：概览统计 + 真实待办/待审/最近文档/应用 */
  async page(): Promise<WorkbenchPage> {
    if (USE_MOCK) {
      await wait()
      return {
        meName: me.name,
        dept: '心飞科技 · 产品设计部',
        stats: {
          todayMessages: 0,
          unread: 0,
          todoCount: TODOS.length,
          approvalCount: APPROVALS.length,
          conversations: 0,
          ding: 0,
          online: true,
        },
        todos: [...TODOS],
        approvals: [...APPROVALS],
        recents: [...RECENTS],
        entries: [...WORKBENCH_ENTRIES],
      }
    }

    const [overview, rawTodos, rawApps, info, approvals, docs] = await Promise.all([
      http.get<RawWorkbenchOverview>('/api/im/workbench/overview').catch(() => ({}) as RawWorkbenchOverview),
      http.get<ListResult<RawTodo>>('/api/im/workbench/todos').catch(() => [] as RawTodo[]),
      http.get<ListResult<RawApp>>('/api/im/workbench/apps').catch(() => [] as RawApp[]),
      http.get<{ user?: RawUser } & RawUser>('/getInfo').catch(() => null),
      approvalApi.list().catch(() => [] as ApprovalItem[]),
      docsApi.page().catch(() => [] as DocItem[]),
    ])

    const todoList = listOf<RawTodo>(rawTodos)
      .filter((t) => String(t.status ?? '').toUpperCase() !== 'COMPLETED')
      .map<WorkbenchPage['todos'][number]>((t) => {
        const { dueShort, overdue } = dueOf(t.dueDate)
        const p = Number(t.priority ?? 2)
        return {
          id: String(t.id),
          title: t.title || '未命名待办',
          due: t.dueDate ? `截止: ${t.dueDate}` : (t.description || ''),
          dueShort,
          tone: overdue || p >= 3 ? 'danger' : p === 2 ? 'warning' : 'brand',
        }
      })

    const approvalList = approvals
      .filter((a) => !a.mine)
      .slice(0, 4)
      .map<WorkbenchPage['approvals'][number]>((a) => ({
        id: a.id,
        title: a.title,
        from: a.dept ? `${a.dept} · ${a.applicant}` : a.applicant,
        ago: a.submittedAt,
        agoShort: a.submittedAt.slice(0, 5),
        status: 'pending',
      }))

    const recentList = docs.slice(0, 4).map<WorkbenchPage['recents'][number]>((d) => ({
      id: d.id,
      name: d.name,
      icon: DOC_ICON[d.type] ?? 'docs',
      tone: DOC_TONE[d.type] ?? 'brand',
      time: d.updated,
    }))

    const entryList = listOf<RawApp>(rawApps).map<WorkbenchPage['entries'][number]>((a, i) => ({
      key: a.code || String(a.id),
      label: a.name || '应用',
      icon: WORKBENCH_ICONS[i % WORKBENCH_ICONS.length],
      tone: WORKBENCH_TONES[i % WORKBENCH_TONES.length],
      kind: 'app' as const,
    }))

    const user = (info as { user?: RawUser } | null)?.user ?? (info as RawUser | null)
    const meName = user?.nickName || user?.userName || '我'
    const dept = (user as RawUser | null)?.departmentName

    return {
      meName,
      dept: dept ? `心飞科技 · ${dept}` : '心飞科技',
      stats: {
        todayMessages: Number(overview.todayMessageCount ?? 0),
        unread: Number(overview.unreadMessageCount ?? 0),
        todoCount: Number(overview.todoCount ?? todoList.length),
        approvalCount: Number(overview.approvalCount ?? approvalList.length),
        conversations: Number(overview.conversationCount ?? 0),
        ding: Number(overview.dingCount ?? 0),
        online: Boolean(overview.isOnline),
      },
      todos: todoList,
      approvals: approvalList,
      recents: recentList,
      entries: entryList,
    }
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

  /** 新建待办：后端只收标题/描述/优先级，截止日期暂无入参 */
  async createTodo(payload: { title: string; description?: string; priority?: number }): Promise<string> {
    if (USE_MOCK) {
      await wait()
      return `local-todo-${Date.now()}`
    }
    const id = await http.post<string | number>('/api/im/workbench/todos', payload)
    return String(id)
  },

  /** 工作台布局：后端存 JSON 字符串，mock 落 localStorage */
  async layout(): Promise<WorkbenchLayout | null> {
    if (USE_MOCK) {
      await wait()
      try {
        const raw = localStorage.getItem(LAYOUT_KEY)
        return raw ? (JSON.parse(raw) as WorkbenchLayout) : null
      } catch {
        return null
      }
    }
    const raw = await http.get<string | null>('/api/im/workbench/layout')
    if (!raw) return null
    try {
      return JSON.parse(raw) as WorkbenchLayout
    } catch {
      return null
    }
  },

  async saveLayout(layout: WorkbenchLayout): Promise<void> {
    if (USE_MOCK) {
      await wait()
      localStorage.setItem(LAYOUT_KEY, JSON.stringify(layout))
      return
    }
    await http.postText<void>('/api/im/workbench/layout', JSON.stringify(layout))
  },

  async resetLayout(): Promise<void> {
    if (USE_MOCK) {
      await wait()
      localStorage.removeItem(LAYOUT_KEY)
      return
    }
    await http.del<void>('/api/im/workbench/layout')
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
