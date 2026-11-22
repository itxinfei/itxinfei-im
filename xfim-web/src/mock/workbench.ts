/**
 * 工作台数据：考勤、快捷入口、待办、审批、最近使用、常用应用。
 * 数字与需求文档 09/10 的演示口径一致。
 */
import type { IconName } from '@/components/base/icons'

export interface Attendance {
  checkIn: string
  checkOut: string | null
  date: string
  weekday: string
  late: number
  early: number
  leaveDays: number
  location: string
}

export const ATTENDANCE: Attendance = {
  checkIn: '09:02',
  checkOut: null,
  date: '11月22日',
  weekday: '周日',
  late: 1,
  early: 0,
  leaveDays: 2,
  location: '武汉 · 光谷软件园 A 座',
}

export interface Shortcut {
  key: string
  label: string
  icon: IconName
  tone: 'warning' | 'brand' | 'success' | 'purple' | 'brown' | 'pink'
  badge?: number
}

export const SHORTCUTS: Shortcut[] = [
  { key: 'todo', label: '待办', icon: 'check', tone: 'warning', badge: 2 },
  { key: 'approval', label: '审批', icon: 'checkCircle', tone: 'warning' },
  { key: 'log', label: '日志', icon: 'edit', tone: 'brand' },
  { key: 'doc', label: '文档', icon: 'docs', tone: 'success' },
  { key: 'attendance', label: '打卡', icon: 'clock', tone: 'brown' },
  { key: 'contacts', label: '通讯录', icon: 'users', tone: 'pink' },
  { key: 'calendar', label: '日历', icon: 'calendar', tone: 'success' },
  { key: 'apps', label: '工作台', icon: 'grid', tone: 'purple' },
]

export interface TodoItem {
  id: string
  title: string
  due: string
  dueShort: string
  tone: 'warning' | 'danger' | 'brand'
}

export const TODOS: TodoItem[] = [
  { id: 't1', title: '完成交互稿终稿', due: '截止: 今天 18:00', dueShort: '今天', tone: 'warning' },
  { id: 't2', title: 'Q4 OKR 确认', due: '截止: 明天 12:00', dueShort: '明天', tone: 'danger' },
  { id: 't3', title: '提交本周团队周报', due: '截止: 周五 17:00', dueShort: '周五', tone: 'brand' },
]

export interface ApprovalItem {
  id: string
  title: string
  from: string
  /** 相对时间 */
  ago: string
  agoShort: string
  status: 'pending' | 'done'
}

export const APPROVALS: ApprovalItem[] = [
  { id: 'a1', title: '请假申请 - 李四', from: '产品设计部 · 2 天', ago: '2 天前', agoShort: '2天', status: 'pending' },
  { id: 'a2', title: '出差申请 - 王五', from: '技术研发部 · 3 天', ago: '3 天前', agoShort: '3天', status: 'pending' },
  { id: 'a3', title: '报销申请 - 张三', from: '产品设计部 · ¥1,280', ago: '已通过', agoShort: '5天', status: 'done' },
]

export interface RecentItem {
  id: string
  name: string
  icon: IconName
  tone: Shortcut['tone']
  time: string
}

export const RECENTS: RecentItem[] = [
  { id: 'r1', name: '项目周报模板.docx', icon: 'docs', tone: 'warning', time: '10 分钟前' },
  { id: 'r2', name: 'Q4 OKR 团队对齐表', icon: 'grid', tone: 'success', time: '今天 09:30' },
  { id: 'r3', name: '审批：张三的请假申请', icon: 'checkCircle', tone: 'brand', time: '昨天 14:20' },
  { id: 'r4', name: '产品需求评审会议日程', icon: 'clock', tone: 'brown', time: '昨天 10:00' },
]

export interface AppItem {
  key: string
  name: string
  icon: IconName
  tone: Shortcut['tone']
}

export const APPS: AppItem[] = [
  { key: 'attendance', name: '考勤打卡', icon: 'clock', tone: 'brand' },
  { key: 'approval', name: '审批', icon: 'checkCircle', tone: 'warning' },
  { key: 'docs', name: '云文档', icon: 'docs', tone: 'purple' },
  { key: 'calendar', name: '日程', icon: 'calendar', tone: 'success' },
  { key: 'meeting', name: '视频会议', icon: 'video', tone: 'pink' },
  { key: 'report', name: '日志汇报', icon: 'edit', tone: 'brown' },
  { key: 'okr', name: 'OKR', icon: 'star', tone: 'brand' },
  { key: 'hire', name: '智能人事', icon: 'users', tone: 'success' },
  { key: 'expense', name: '报销', icon: 'file', tone: 'warning' },
  { key: 'crm', name: '客户管理', icon: 'briefcase', tone: 'purple' },
  { key: 'announce', name: '公告', icon: 'bell', tone: 'pink' },
  { key: 'more', name: '应用中心', icon: 'grid', tone: 'brown' },
]
