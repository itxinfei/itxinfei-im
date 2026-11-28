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

/** 会话里嵌的"最后一条消息"（后端直接返回完整消息对象） */
export interface RawLastMessage {
  id?: string | number
  content?: string
  type?: string
  sendTime?: string
  senderName?: string | null
  fileName?: string
  isRevoked?: number | boolean
}

/** 会话（对应 /api/im/conversation/list） */
export interface ConversationMember {
  userId: string
  name: string
  avatar?: string
}

export interface RawConversation {
  id: string | number
  name?: string
  title?: string
  type?: string
  isGroup?: boolean | number
  memberCount?: number
  /** 可能是纯文本，也可能是完整消息对象 */
  lastMessage?: string | RawLastMessage | null
  lastMessageTime?: string
  lastMessageType?: string
  unreadCount?: number
  pinned?: boolean | number
  muted?: boolean | number
  isPinned?: boolean | number
  isMuted?: boolean | number
  hasDraft?: boolean | number
  /** 草稿正文，后端 ImConversationVO.draft */
  draft?: string | null
  hasMention?: boolean | number
  peerName?: string
  peerAvatar?: string
  peerOnline?: boolean | number
  avatar?: string
}

/** 消息（对应 /api/im/message/list/{conversationId}） */
export interface RawMessage {
  id: string | number
  conversationId?: string | number
  /** 会话内递增序号，断线增量同步用 */
  seq?: number | string
  senderId?: string | number
  senderName?: string | null
  senderAvatar?: string
  content?: string
  contentType?: string
  type?: string
  isSelf?: boolean | number
  createdAt?: string
  sendTime?: string
  /** 服务端给的毫秒时间戳（撤回时限、排序都用它） */
  timestamp?: number | string
  isEdited?: boolean | number
  readCount?: number
  memberCount?: number
  fileName?: string
  fileSize?: number | string
  isRevoked?: boolean | number
  /** 文件资产ID：文件/图片消息以它为准，服务端据此反查文件名与访问地址 */
  fileId?: string | number | null
  /** 文件大类：image/video/audio/document/other */
  fileType?: string | null
  /** 服务端现签的可访问地址（预签名 GET，带时效） */
  fileUrl?: string | null
  /** 图片缩略图地址，同为预签名地址 */
  thumbUrl?: string | null
  /** 引用回复的原消息 id */
  replyToMessageId?: string | number | null
  /** 被引用消息的摘要（后端 QuotedMessageVO，已做撤回遮蔽） */
  quotedMessage?: {
    id?: string | number
    senderName?: string | null
    content?: string | null
    type?: string | null
    sendTime?: string | null
    isFile?: boolean | number | null
  } | null
}

export interface RawUser {
  userId: string | number
  /** 部门成员记录 id（成员接口返回） */
  id?: string | number
  nickName?: string
  nickname?: string
  userName?: string
  username?: string
  deptName?: string
  departmentName?: string
  departmentId?: string | number
  postName?: string
  position?: string
  phone?: string | null
  mobile?: string | null
  email?: string | null
  avatar?: string | null
  online?: boolean
  status?: string | number
  signature?: string | null
  lastOnlineTime?: string
}

export interface RawDeptNode {
  id: string | number
  deptName?: string
  name?: string
  parentId?: string | number
  ancestors?: string
  leaderId?: string | number
  leaderName?: string | null
  memberCount?: number
  email?: string
  phone?: string
  orderNum?: number
  status?: number
  children?: RawDeptNode[] | string
}

export interface RawScheduleEvent {
  id: string | number
  title?: string
  startTime?: string
  endTime?: string
  allDay?: boolean | number
  /** 后端实际字段 */
  isAllDay?: boolean | number
  location?: string
  color?: string
  status?: string
  statusName?: string
  visibility?: string
  reminderMinutes?: number
  userName?: string
  userId?: string | number
  description?: string
  recurrenceTypeName?: string
  participants?: RawUser[]
}

export interface RawApproval {
  id: string | number
  title?: string
  type?: string
  templateId?: string | number
  applicantId?: string | number
  applicantName?: string
  deptName?: string
  status?: string
  urgent?: boolean | number
  amount?: number | string
  /** 申请时间 */
  applyTime?: string
  submitTime?: string
  /** 后端动态表单字段 */
  params?: Record<string, unknown>
  formData?: Record<string, unknown>
}

/** 审批模板（/api/im/approval/templates） */
export interface RawApprovalTemplate {
  id: string | number
  name?: string
  code?: string
  category?: string
  description?: string
  formSchema?: string
  flowConfig?: string
  status?: string
}

export interface RawDocument {
  id: string | number
  title?: string
  docType?: string
  ownerName?: string
  ownerId?: string | number
  updatedAt?: string
  lastModifiedTime?: string
  createTime?: string
  content?: string
  version?: number
  status?: string
  starred?: boolean | number
  isStarred?: boolean | number
  size?: number | string
  cover?: string
}

export interface RawEmail {
  id: string | number
  subject?: string
  senderName?: string
  senderAddress?: string
  /** 后端实际字段 */
  senderEmail?: string
  receiverAddress?: string
  receiverName?: string
  cc?: string
  summary?: string
  content?: string
  /** 后端实际字段：纯文本 / HTML 正文 */
  textContent?: string
  htmlContent?: string
  sentAt?: string
  /** 后端实际字段：收发时间 */
  receiveTime?: string
  sendTime?: string
  createTime?: string
  isRead?: boolean | number
  starred?: boolean | number
  isStarred?: boolean | number
  attachmentCount?: number
  folder?: string
  isDeleted?: boolean | number
}

export interface RawDing {
  id: string | number
  conversationId?: string | number
  senderId?: string | number
  senderName?: string
  sender?: { nickName?: string; userName?: string }
  content?: string
  dingType?: string
  priority?: string
  status?: string
  isRead?: boolean | number
  confirmed?: boolean | number
  createTime?: string
  readCount?: number
  sendCount?: number
  /** 旧接口字段，保留兼容 */
  title?: string
  fromName?: string
  createdAt?: string
  statusText?: string
}

/** DING 列表统一结构：收发共用，页面只关心 mine 区分 */
export interface DingItem {
  id: string
  conversationId: string
  content: string
  senderName: string
  dingType: string
  priority: string
  status: string
  isRead: boolean
  createTime: string
  mine: boolean
}

export interface RawWorkbenchOverview {
  todos?: unknown[]
  approvals?: unknown[]
  recents?: unknown[]
  /** 工作台统一入口池（原「快捷操作 + 常用应用」去重后的唯一一份） */
  entries?: unknown[]
  attendance?: Record<string, unknown>
  statistics?: Record<string, unknown>
  /** 后端实际返回的统计字段 */
  todayMessageCount?: number
  conversationCount?: number
  noticeCount?: number
  unreadMessageCount?: number
  dingCount?: number
  todoCount?: number
  approvalCount?: number
  isOnline?: boolean
}

export interface AttendanceToday {
  id?: string | number
  attendanceDate?: string
  checkInTime?: string
  checkOutTime?: string
  checkInStatus?: string
  checkOutStatus?: string
  workMinutes?: number
  checkInLocation?: string
  checkOutLocation?: string
}

export interface AttendanceStats {
  workDays?: number
  totalDays?: number
  attendanceDays?: number
  lateCount?: number
  earlyCount?: number
  absentCount?: number
  totalWorkMinutes?: number
}

export interface RawTodo {
  id: string | number
  title?: string
  description?: string
  dueDate?: string
  priority?: number
  status?: string
  completedTime?: string
}

export interface RawApp {
  id: string | number
  name?: string
  code?: string
  icon?: string
  category?: string
  appUrl?: string
  description?: string
  sortOrder?: number
}
