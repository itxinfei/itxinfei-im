/**
 * 接口类型。页面只有两种来源：后端 /api/im/* 的真实结构，或 mock 里同形状的假数据。
 * 这里对外的类型一律以「页面能直接用」为准，真实实现负责把后端字段映射过来。
 */

export type { Session, Msg, OrgMember, Dept, DingItem, AppItem, Notice } from '@/mock'

export interface UserProfile {
  id: number | string
  nickname: string
  avatar: string
  dept?: string
  title?: string
  phone?: string
  email?: string
  signature?: string
}

export interface LoginResult {
  token: string
  user: UserProfile
}

export interface MessagePage {
  list: Msg[]
  hasMore: boolean
  total: number
}

export interface SendResult {
  id: string
  createTime: string
}

/** 后端会话原始结构，只在 api 层内部用 */
export interface RawConversation {
  id: number | string
  name?: string
  type?: number | string
  avatar?: string
  memberCount?: number
  /** 后端可能回消息对象而不是字符串，见 api/index.ts summaryOf */
  lastMessage?: string | Record<string, unknown>
  lastTime?: string
  unreadCount?: number
  createTime?: string
}

export interface RawMessage {
  id: number | string
  conversationId?: number | string
  senderId?: number | string
  senderName?: string
  senderAvatar?: string
  content?: string
  /** 后端字段是 messageType，取值 TEXT/IMAGE/FILE/VOICE/VIDEO */
  messageType?: string
  msgType?: number | string
  /** 发送/列表接口有时只回 type，和 messageType 同义 */
  type?: string
  /** 发送接口直接给「是否本人」，比 senderId 更可靠 */
  isSelf?: boolean
  sendTime?: string
  fileName?: string
  fileSize?: number | string
  fileUrl?: string
  /** 引用回复的原消息摘要，后端已遮蔽撤回内容 */
  quotedMessage?: {
    id?: number | string
    senderName?: string
    content?: string
    messageType?: string
    isFile?: boolean
    fileName?: string
  }
  createTime?: string
}
