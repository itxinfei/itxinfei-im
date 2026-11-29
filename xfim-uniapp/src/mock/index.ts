export interface Session {
  id: number
  name: string
  avatar: string
  group?: boolean
  online?: boolean
  /** 群成员数；没有真实计数时不要编，页面显示「群聊」 */
  memberCount?: number
  time: string
  summary: string
  unread?: number
  atMe?: boolean
  mute?: boolean
  tag?: string
  /** 未发送的草稿：会话行显示 [草稿]，再进来输入框能接着写 */
  draft?: boolean
  draftText?: string
  /** 稍后处理到期时间（毫秒）；到期后自动回到列表并保留未读 */
  snoozeUntil?: number
}

export const SESSIONS: Session[] = [
  {
    id: 0,
    name: '产品需求评审群',
    avatar: '产品需求评审群',
    group: true,
    online: true,
    time: '14:35',
    summary: '张三: 交互稿已更新',
    unread: 3,
    atMe: true,
  },
  {
    id: 1,
    name: '李四',
    avatar: '李四',
    online: true,
    time: '14:20',
    summary: '今天下午开会记得带电脑',
    unread: 1,
  },
  {
    id: 2,
    name: '技术架构组',
    avatar: '技术架构组',
    group: true,
    time: '13:10',
    summary: '[图片] 部署架构图',
    unread: 12,
    mute: true,
  },
  {
    id: 3,
    name: '王五',
    avatar: '王五',
    online: true,
    time: '12:05',
    summary: '好的，没问题',
  },
  {
    id: 4,
    name: 'DING助手',
    avatar: 'DING助手',
    time: '昨天',
    summary: '你有 3 条未确认的 DING',
    unread: 3,
  },
  {
    id: 5,
    name: '前端开发小组',
    avatar: '前端开发小组',
    group: true,
    time: '昨天',
    summary: '[待办] 修复 iOS 兼容性',
    unread: 5,
  },
  {
    id: 6,
    name: '赵六',
    avatar: '赵六',
    online: true,
    time: '昨天',
    summary: '视频.mp4',
  },
  {
    id: 7,
    name: '心飞服务通知',
    avatar: '心飞服务通知',
    time: '周一',
    summary: '你的请假申请已通过',
  },
  {
    id: 8,
    name: '产品设计部',
    avatar: '产品设计部',
    group: true,
    time: '周一',
    summary: '[周报] 交互稿 v3 已完成评审',
  },
]

export type MsgType = 'text' | 'image' | 'file' | 'system' | 'todo'

export interface Msg {
  id: number
  mine: boolean
  name?: string
  avatar?: string
  time?: string
  type: MsgType
  text?: string
  fileName?: string
  fileSize?: string
  /** 图片消息的本地演示图；真实接口按 URL 下发 */
  image?: string
  /** 图片/文件上传完成后的服务端地址，重签预览时用 */
  fileUrl?: string
  /** 本地先上屏的上传态：没有它就不显示百分比和取消 */
  uploading?: boolean
  progress?: number
  failed?: boolean
  read?: boolean
  readCount?: string
  /** 密聊消息，60 秒后销毁 */
  secret?: boolean
  /** 引用回复摘要：字段和桌面端同名，点击不再跳转（H5 直接定位已移除的消息会打断阅读） */
  replyTo?: { id: string; author: string; summary: string }
}

export const MESSAGES: Msg[] = [
  { id: 1, mine: false, name: '系统', type: 'system', text: '张三 邀请 李四、王五 加入群聊' },
  {
    id: 2,
    mine: false,
    name: '张三',
    time: '14:01',
    type: 'text',
    text: '需求文档更新了，增加了三个核心场景的交互细节，大家看一下有没有问题 🙏',
  },
  { id: 3, mine: false, name: '李四', time: '14:15', type: 'text', text: '收到，我看下第 7 页那个按钮样式' },
  {
    id: 4,
    mine: true,
    time: '14:30',
    type: 'text',
    text: '@李四 用的是品牌蓝，和白字对比 4.6:1，没问题',
    readCount: '2/8',
  },
  {
    id: 5,
    mine: false,
    name: '张三',
    time: '14:32',
    type: 'image',
    text: '交互稿 v3 - 消息页',
    image: '/static/mock/review-board.jpg',
  },
  { id: 6, mine: false, name: '王五', time: '14:34', type: 'file', fileName: '评审纪要-1122.docx', fileSize: '46 KB' },
  {
    id: 7,
    mine: false,
    name: '张三',
    time: '14:35',
    type: 'text',
    text: '交互稿已经更新完了，@李四 你看下有没有需要调整的～',
  },
  { id: 8, mine: true, time: '14:36', type: 'todo', text: '明天 10:00 需求评审会，记得带电脑', readCount: '3/8' },
]

export interface OrgMember {
  name: string
  title: string
  dept: string
  phone: string
  /** 真实头像地址；没有时 XAvatar 按姓名回退 */
  avatar?: string
}

export interface Dept {
  /** 真实部门 ID；mock 数据没有 */
  id?: number
  name: string
  leader: string
  count: number
  members: OrgMember[]
}

export const DEPTS: Dept[] = [
  {
    name: '产品设计部',
    leader: '徐静',
    count: 8,
    members: [
      { name: '张三', title: '产品经理', dept: '产品设计部', phone: '138****1024' },
      { name: '李四', title: 'UI 设计师', dept: '产品设计部', phone: '138****1025' },
      { name: '郑冬', title: '产品经理', dept: '产品设计部', phone: '138****1026' },
      { name: '刘梅', title: '交互设计师', dept: '产品设计部', phone: '138****1027' },
      { name: '陈曦', title: '视觉设计师', dept: '产品设计部', phone: '138****1028' },
      { name: '杨帆', title: '产品助理', dept: '产品设计部', phone: '138****1029' },
      { name: '黄磊', title: '用户研究员', dept: '产品设计部', phone: '138****1030' },
      { name: '徐静', title: '部门负责人', dept: '产品设计部', phone: '138****1031' },
    ],
  },
  {
    name: '技术研发部',
    leader: '何敏',
    count: 10,
    members: [
      { name: '王五', title: '前端负责人', dept: '技术研发部', phone: '138****1101' },
      { name: '赵六', title: '后端工程师', dept: '技术研发部', phone: '138****1102' },
      { name: '钱七', title: '测试工程师', dept: '技术研发部', phone: '138****1103' },
      { name: '何敏', title: '部门负责人', dept: '技术研发部', phone: '138****1104' },
    ],
  },
  {
    name: '市场运营部',
    leader: '冯刚',
    count: 6,
    members: [
      { name: '孙八', title: '市场经理', dept: '市场运营部', phone: '138****1201' },
      { name: '吴十', title: '活动运营', dept: '市场运营部', phone: '138****1202' },
      { name: '冯刚', title: '部门负责人', dept: '市场运营部', phone: '138****1203' },
    ],
  },
  {
    name: '人力资源部',
    leader: '周九',
    count: 5,
    members: [
      { name: '周九', title: '部门负责人', dept: '人力资源部', phone: '138****1301' },
      { name: '邓琪', title: '招聘专员', dept: '人力资源部', phone: '138****1302' },
    ],
  },
  {
    name: '财务法务部',
    leader: '邓艾',
    count: 3,
    members: [
      { name: '邓艾', title: '部门负责人', dept: '财务法务部', phone: '138****1401' },
      { name: '苏芮', title: '会计', dept: '财务法务部', phone: '138****1402' },
    ],
  },
]

export interface DingItem {
  /** 接口返回的稳定 id；本地种子数据也补一份，确认/回执要按 id 走 */
  id?: string | number
  title: string
  from: string
  time: string
  status: 'done' | 'pending'
  statusText: string
}

export const DINGS_IN: DingItem[] = [
  { title: '今天下午 3 点需求评审，请准时参加！', from: '张三', time: '14:30', status: 'done', statusText: '已确认' },
  { title: '代码提测前必须完成自测', from: '李四', time: '昨天 16:20', status: 'pending', statusText: '待确认' },
  { title: '周报提交提醒', from: '赵六', time: '周一 09:00', status: 'done', statusText: '已确认' },
]

export const DINGS_OUT: DingItem[] = [
  { title: '明天上午 10 点站会，请准时参加', from: '发给 前端开发小组 · 6 人', time: '昨天 16:40', status: 'done', statusText: '2/3 已确认' },
  { title: '本周五 18:00 前提交周报', from: '发给 产品设计部 · 23 人', time: '周一 09:10', status: 'pending', statusText: '1/3 已确认' },
]

export interface AppItem {
  label: string
  icon: string
  color: string
  bg: string
  badge?: number
}

/** 常用应用只放「快捷操作」里没有的入口，避免同一屏上下重复四遍 */
export const COMMON_APPS: AppItem[] = [
  { label: '邮箱', icon: 'mail', color: 'var(--c-danger)', bg: 'var(--bg-chip)', badge: 2 },
  { label: '日历', icon: 'calendar', color: 'var(--c-warning)', bg: 'var(--bg-chip)' },
  { label: '文档', icon: 'docs', color: 'var(--c-brand)', bg: 'var(--bg-chip)' },
  { label: '视频会议', icon: 'video', color: 'var(--c-cyan)', bg: 'var(--bg-chip)' },
  { label: '云盘', icon: 'folder', color: 'var(--c-brand)', bg: 'var(--bg-chip)' },
  { label: '公告', icon: 'megaphone', color: 'var(--c-pink)', bg: 'var(--bg-chip)' },
  { label: '工资条', icon: 'award', color: 'var(--c-gold)', bg: 'var(--bg-chip)' },
  { label: '知识库', icon: 'briefcase', color: 'var(--c-purple)', bg: 'var(--bg-chip)' },
]

/** 图标与标签必须对得上：考勤是时钟，待办是勾选 */
export const QUICK_ACTIONS: AppItem[] = [
  { label: '日志', icon: 'file', color: 'var(--c-brand)', bg: 'var(--bg-chip)' },
  { label: '考勤', icon: 'clock', color: 'var(--c-success)', bg: 'var(--bg-chip)' },
  { label: '审批', icon: 'edit', color: 'var(--c-warning)', bg: 'var(--bg-chip)' },
  { label: '待办', icon: 'checkCircle', color: 'var(--c-purple)', bg: 'var(--bg-chip)' },
]

export const ME = {
  name: '架构师',
  dept: '产品设计部',
  title: '产品经理',
  account: 'architect@xinfei.com',
  vip: '高级版',
  avatar: '架构师',
}

export type NoticeKind = 'approve' | 'todo' | 'meeting' | 'system' | 'security'

export interface Notice {
  id: number
  kind: NoticeKind
  title: string
  body: string
  time: string
  /** 今天 / 更早，决定分组 */
  group: 'today' | 'earlier'
  read: boolean
}

/** 通知中心：审批、待办、会议、系统各一条以上，未读留 3 条，红点才有意义 */
export const NOTICES: Notice[] = [
  {
    id: 1,
    kind: 'approve',
    title: '有一条审批待你处理',
    body:
      '王五 提交的「差旅报销 · 上海出差 3 天」金额 2,480 元，已等 6 小时。' +
      '附件包含高铁票 2 张、酒店发票 1 张，超出自付限额 180 元的部分需要你确认是否报销。' +
      '流程走到部门负责人这一签，超过 24 小时未处理会自动转给上级。',
    time: '10:24',
    group: 'today',
    read: false,
  },
  {
    id: 2,
    kind: 'todo',
    title: '待办今天到期',
    body:
      '评审纪要里的 3 条行动项约定今天下班前完成，还剩「登录态超时复测」。' +
      '另外两条「消息气泡间距回归」「暗色下徽标对比度」已经完成，可以直接关掉。' +
      '如果你今天不方便，建议把到期日改到明天下班，别让它一直挂在逾期里。',
    time: '09:12',
    group: 'today',
    read: false,
  },
  {
    id: 3,
    kind: 'meeting',
    title: '会议 15 分钟后开始',
    body:
      '产品需求评审 · 会议室 A301，参与人 8 位，议程已更新到第 3 版。' +
      '本次要过的是「消息模块」和「考勤打卡」两段交互，评审后当天出结论。' +
      '线上会议室已建好，如果来不及去 A301 可以直接从日历进会议。',
    time: '08:45',
    group: 'today',
    read: false,
  },
  {
    id: 4,
    kind: 'system',
    title: '客户端已升级到 8.2.0',
    body: '本次更新修复了群公告编辑不生效的问题，重启后生效。',
    time: '昨天 18:30',
    group: 'earlier',
    read: true,
  },
  {
    id: 5,
    kind: 'approve',
    title: '审批已通过',
    body: '你提交的「加班调休申请」已由 李四 通过，可在考勤页核对调休余额。',
    time: '昨天 15:02',
    group: 'earlier',
    read: true,
  },
  {
    id: 6,
    kind: 'security',
    title: '安全提醒：新设备登录',
    body:
      '有一台 iPhone 从武汉登录了你的账号，如非本人操作请到账号与安全里下线设备。' +
      '登录时间 20:38，IP 归属武汉电信，客户端版本 8.2.0。' +
      '最近 30 天你的账号共在 3 台设备上登录过，其中 1 台超过 60 天没有活跃。',
    time: '周一 20:41',
    group: 'earlier',
    read: true,
  },
]
