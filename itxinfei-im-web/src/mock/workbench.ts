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

/** 入口色调与种类：action 为页内动作，app 为功能入口 */
export type EntryTone = 'warning' | 'brand' | 'success' | 'purple' | 'brown' | 'pink'
export type EntryKind = 'action' | 'app'

export interface WorkbenchEntry {
  key: string
  label: string
  icon: IconName
  tone: EntryTone
  kind: EntryKind
  badge?: number
}

/**
 * 工作台统一入口池：原「快捷操作 + 常用应用」去重后的唯一一份。
 * 同义项只保留一条（文档/云文档、日历/日程、审批、考勤/打卡、日志/汇报），
 * 自指的「工作台」项删除（就在本页），渲染与自定义都以此为准。
 */
export const WORKBENCH_ENTRIES: WorkbenchEntry[] = [
  { key: 'todo', label: '待办', icon: 'check', tone: 'warning', kind: 'action', badge: 2 },
  { key: 'approval', label: '审批', icon: 'checkCircle', tone: 'warning', kind: 'action' },
  { key: 'log', label: '日志', icon: 'edit', tone: 'brand', kind: 'action' },
  { key: 'attendance', label: '打卡', icon: 'clock', tone: 'brown', kind: 'action' },
  { key: 'docs', label: '云文档', icon: 'docs', tone: 'success', kind: 'app' },
  { key: 'calendar', label: '日程', icon: 'calendar', tone: 'success', kind: 'app' },
  { key: 'contacts', label: '通讯录', icon: 'users', tone: 'pink', kind: 'app' },
  { key: 'meeting', label: '视频会议', icon: 'video', tone: 'pink', kind: 'app' },
  { key: 'hire', label: '智能人事', icon: 'users', tone: 'success', kind: 'app' },
  { key: 'okr', label: 'OKR', icon: 'star', tone: 'brand', kind: 'app' },
  { key: 'expense', label: '报销', icon: 'file', tone: 'warning', kind: 'app' },
  { key: 'crm', label: '客户管理', icon: 'briefcase', tone: 'purple', kind: 'app' },
  { key: 'announce', label: '公告', icon: 'bell', tone: 'pink', kind: 'app' },
  { key: 'more', label: '应用中心', icon: 'grid', tone: 'brown', kind: 'app' },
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
  tone: EntryTone
  time: string
}

export const RECENTS: RecentItem[] = [
  { id: 'r1', name: '项目周报模板.docx', icon: 'docs', tone: 'warning', time: '10 分钟前' },
  { id: 'r2', name: 'Q4 OKR 团队对齐表', icon: 'grid', tone: 'success', time: '今天 09:30' },
  { id: 'r3', name: '审批：张三的请假申请', icon: 'checkCircle', tone: 'brand', time: '昨天 14:20' },
  { id: 'r4', name: '产品需求评审会议日程', icon: 'clock', tone: 'brown', time: '昨天 10:00' },
]
