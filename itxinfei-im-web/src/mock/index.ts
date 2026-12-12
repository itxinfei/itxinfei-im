/**
 * 原型期 Mock 数据
 * 约定：所有页面共用同一份数据源，日期/未读/计数只从这里取，页面内不再写死。
 */
import reviewBoard from '@/assets/mock/review-board.jpg'
import avatarZhang from '@/assets/avatars/zhang-san.jpg'
import avatarLi from '@/assets/avatars/li-si.jpg'
import avatarWang from '@/assets/avatars/wang-wu.jpg'
import avatarZhao from '@/assets/avatars/zhao-liu.jpg'
import avatarChen from '@/assets/avatars/chen-qi.jpg'
import avatarZhou from '@/assets/avatars/zhou-ba.jpg'
import avatarSelf from '@/assets/avatars/self.jpg'

export type MessageKind = 'text' | 'image' | 'file' | 'system'

export interface ChatMessage {
  id: string
  sessionId: string
  /** 会话内单调递增序号，断线补消息的游标（后端 im_message.seq） */
  seq?: number
  author: string
  role?: string
  self?: boolean
  kind: MessageKind
  text?: string
  time: string
  /** 发送时间（毫秒），撤回时限按它判断；老数据可能没有 */
  sentAt?: number
  /** 发送者头像；没有时回退首字 */
  avatar?: string
  read?: string
  edited?: boolean
  fileName?: string
  fileSize?: string
  fileType?: 'pdf' | 'doc' | 'xls' | 'zip' | 'other'
  /** 文件资产ID：真实模式下图片/文件消息靠它现签访问地址 */
  fileId?: string
  /** 服务端现签的可访问地址（预签名 GET，带时效，过期需重新获取） */
  fileUrl?: string
  /** 图片缩略图地址 */
  thumbUrl?: string
  /** 引用回复的原消息（摘要形式，点击可跳转到原消息） */
  replyTo?: { id: string; author: string; summary: string }
  /** 上传中占位：上传完成前不显示下载/放大入口 */
  uploading?: boolean
  /** 上传百分比 0–100；没有进度事件时保持 undefined，文案退回「上传中…」 */
  uploadProgress?: number
  /** 图片占位比例，用于本地生成缩略图，不依赖外链 */
  imageRatio?: string
  imageHue?: number
}

export interface Session {
  id: string
  name: string
  group: boolean
  members?: number
  online?: boolean
  subtitle: string
  preview: string
  time: string
  /** 最后一条消息的完整时间戳（毫秒），用于左栏按自然日分组；老数据可能没有 */
  lastAt?: number
  unread?: number
  at?: boolean
  pinned?: boolean
  muted?: boolean
  draft?: boolean
  /** 草稿正文，切回会话时回填输入框 */
  draftText?: string
  /** 稍后处理到期时间（毫秒），到期自动回列表并保留未读 */
  snoozeUntil?: number
  /** 单聊头像 */
  avatar?: string
  /** 群头像拼图：取 2–4 个成员头像 */
  faces?: string[]
  /** 系统账号固定图标 */
  icon?: 'bell' | 'heart'
}

/** 统一的「今天」，页面只引用这里，避免多页日期打架；按运行时的系统日期算，不写死 */
function pad2(n: number) {
  return String(n).padStart(2, '0')
}

const WEEK_CN = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const now = new Date()

export const TODAY = {
  date: `${now.getFullYear()}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())}`,
  label: `${now.getMonth() + 1}月${now.getDate()}日`,
  weekday: WEEK_CN[now.getDay()] as string,
}

export const sessions: Session[] = [
  {
    id: 's-1',
    name: '产品需求评审群',
    group: true,
    members: 8,
    subtitle: '群聊 · 8人 · 3人在线',
    preview: '张三: 交互稿已更新',
    time: '14:35',
    unread: 3,
    at: true,
    pinned: true,
    draft: true,
    faces: [avatarZhang, avatarLi, avatarWang, avatarZhao],
  },
  {
    id: 's-2',
    name: '技术架构组',
    group: true,
    members: 12,
    subtitle: '群聊 · 12人',
    preview: '[图片] 部署架构图',
    time: '13:10',
    unread: 12,
    muted: true,
    pinned: true,
    faces: [avatarWang, avatarChen, avatarZhang, avatarZhou],
  },
  {
    id: 's-3',
    name: '李四',
    group: false,
    subtitle: '单聊',
    preview: '今天下午开会记得带电脑',
    time: '14:20',
    unread: 1,
    pinned: true,
    avatar: avatarLi,
  },
  {
    id: 's-4',
    name: '王五',
    group: false,
    subtitle: '单聊',
    preview: '好的，没问题',
    time: '12:05',
    avatar: avatarWang,
  },
  {
    id: 's-5',
    name: 'DING 助手',
    group: false,
    subtitle: '系统账号',
    preview: '你有 3 条未确认的 DING',
    time: '昨天',
    unread: 3,
    icon: 'bell',
  },
  {
    id: 's-6',
    name: '前端开发小组',
    group: true,
    members: 9,
    subtitle: '群聊 · 9人',
    preview: '[待办] 修复 iOS 兼容性',
    time: '昨天',
    unread: 5,
    faces: [avatarChen, avatarZhao, avatarZhou, avatarZhang],
  },
  {
    id: 's-7',
    name: '赵六',
    group: false,
    subtitle: '单聊',
    preview: '[视频] 3分28秒视频',
    time: '昨天',
    avatar: avatarZhao,
  },
  {
    id: 's-8',
    name: '心飞服务通知',
    group: false,
    subtitle: '系统账号',
    preview: '你的请假申请已通过',
    time: '周一',
    icon: 'heart',
  },
]

export const messages: ChatMessage[] = [
  {
    id: 'm-1',
    sessionId: 's-1',
    author: '系统',
    kind: 'system',
    text: '李四撤回了一条消息',
    time: '14:00',
  },
  {
    id: 'm-2',
    sessionId: 's-1',
    author: '张三',
    role: '产品经理',
    avatar: avatarZhang,
    kind: 'text',
    text: '需求文档更新了，增加了三个核心场景的交互细节。大家看一下有没有问题，下午 4 点前给出反馈～',
    time: '14:01',
    read: '已读 6/8',
  },
  {
    id: 'm-3',
    sessionId: 's-1',
    author: '我',
    self: true,
    avatar: avatarSelf,
    kind: 'text',
    text: '收到，准备好交互稿午餐前发群里',
    time: '14:05',
    read: '已读 3/8',
    edited: true,
  },
  {
    id: 'm-4',
    sessionId: 's-1',
    author: '张三',
    role: '产品经理',
    avatar: avatarZhang,
    kind: 'file',
    fileName: '需求文档 v3.2.pdf',
    fileSize: '2.3 MB',
    fileType: 'pdf',
    time: '14:10',
  },
  {
    id: 'm-5',
    sessionId: 's-1',
    author: '我',
    self: true,
    avatar: avatarSelf,
    kind: 'image',
    imageRatio: '16 / 10',
    thumbUrl: reviewBoard,
    imageHue: 210,
    time: '14:12',
    read: '已读 2/8',
  },
  {
    id: 'm-6',
    sessionId: 's-1',
    author: '王五',
    role: '后端工程师',
    avatar: avatarWang,
    kind: 'text',
    text: '@我 接口文档第 7 页的分页参数改成了 page/size，前端记得同步。',
    time: '14:20',
  },
  {
    id: 'm-7',
    sessionId: 's-1',
    author: '李四',
    role: 'UI 设计师',
    avatar: avatarLi,
    kind: 'text',
    text: '@我 你看下第 7 页那个按钮的样式，我按 new token 调整过了，蓝色用的是 brand 主色。',
    time: '14:33',
  },
  {
    id: 'm-8',
    sessionId: 's-2',
    author: '王五',
    role: '后端工程师',
    avatar: avatarWang,
    kind: 'text',
    text: '网关升到 4.1.2 之后，WebSocket 心跳要改成 30s，不然会被 LB 掐断。',
    time: '13:02',
  },
  {
    id: 'm-9',
    sessionId: 's-2',
    author: '我',
    self: true,
    avatar: avatarSelf,
    kind: 'text',
    text: '收到，我这边把前端重连退避改成 1s/2s/4s。',
    time: '13:08',
  },
]

/** 按会话取消息 */
export function messagesOf(sessionId: string): ChatMessage[] {
  return messages.filter((m) => m.sessionId === sessionId)
}

/** 当前登录人 */
export const me = {
  name: '架构师',
  role: '前端工程师',
  account: 'me',
  avatar: avatarSelf,
}
