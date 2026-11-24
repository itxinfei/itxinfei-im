/**
 * 桌面端接口类型
 *
 * 页面侧继续用 mock 里定义的视图模型（Session / ChatMessage 等），
 * 这里补的是「后端返回结构」，以及登录态、分页包装等通用类型。
 */
export type { ChatMessage, MessageKind, Session } from '@/mock'

/** 后端列表常见三种包装：裸数组、{ list }、{ rows } */
export type ListResult<T> = T[] | { list?: T[]; rows?: T[]; total?: number }

export interface LoginResult {
  token: string
  user?: { userId?: string | number; userName?: string; nickName?: string }
}

export interface UserProfile {
  userId: string
  name: string
  dept?: string
  title?: string
  avatar?: string
}

/** 会话（对应 /api/im/conversation/list） */
export interface RawConversation {
  id: string | number
  name?: string
  title?: string
  type?: string
  isGroup?: boolean | number
  memberCount?: number
  lastMessage?: string
  lastMessageTime?: string
  unreadCount?: number
  isPinned?: boolean | number
  isMuted?: boolean | number
  hasDraft?: boolean | number
}

/** 消息（对应 /api/im/message/list/{conversationId}） */
export interface RawMessage {
  id: string | number
  conversationId?: string | number
  senderId?: string | number
  senderName?: string
  senderAvatar?: string
  content?: string
  contentType?: string
  type?: string
  createdAt?: string
  sendTime?: string
  isEdited?: boolean | number
  readCount?: number
  memberCount?: number
  fileName?: string
  fileSize?: number | string
}

export interface RawUser {
  userId: string | number
  nickName?: string
  userName?: string
  deptName?: string
  postName?: string
  phone?: string
  email?: string
  avatar?: string
  status?: string | number
}

export interface RawDeptNode {
  id: string | number
  deptName?: string
  name?: string
  memberCount?: number
  children?: RawDeptNode[]
}

export interface RawScheduleEvent {
  id: string | number
  title?: string
  startTime?: string
  endTime?: string
  allDay?: boolean | number
  location?: string
  color?: string
  participants?: RawUser[]
}

export interface RawApproval {
  id: string | number
  title?: string
  type?: string
  applicantId?: string | number
  applicantName?: string
  deptName?: string
  status?: string
  urgent?: boolean | number
  amount?: number | string
  submitTime?: string
  /** 后端动态表单字段，键值对形式 */
  formData?: Record<string, unknown>
}

export interface RawDocument {
  id: string | number
  title?: string
  docType?: string
  ownerName?: string
  updatedAt?: string
  starred?: boolean | number
  size?: number | string
  cover?: string
}

export interface RawEmail {
  id: string | number
  subject?: string
  senderName?: string
  senderAddress?: string
  receiverAddress?: string
  cc?: string
  summary?: string
  content?: string
  sentAt?: string
  isRead?: boolean | number
  starred?: boolean | number
  attachmentCount?: number
  folder?: string
}

export interface RawDing {
  id: string | number
  title?: string
  fromName?: string
  createdAt?: string
  status?: 'pending' | 'done' | string
  statusText?: string
}

export interface RawWorkbenchOverview {
  todos?: unknown[]
  approvals?: unknown[]
  recents?: unknown[]
  apps?: unknown[]
  attendance?: Record<string, unknown>
  statistics?: Record<string, unknown>
}
