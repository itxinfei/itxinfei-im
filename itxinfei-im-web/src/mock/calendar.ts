/**
 * 日历事实源：以「今天」为基准生成当周（周一至周日），避免硬编码日期漂移。
 * 事件以「天序号 + 小时（可含小数）」描述，与像素无关，方便换行高。
 */
import { TODAY } from './index'

export interface WeekDay {
  iso: string
  /** 月/日，如 11/16 */
  label: string
  weekday: string
  isToday: boolean
}

function pad(n: number) {
  return String(n).padStart(2, '0')
}

function isoOf(d: Date) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

const WEEK_CN = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

const base = new Date(`${TODAY.date}T00:00:00`)
const monday = new Date(base)
// getDay(): 0=周日；换算成「距本周一几天」
monday.setDate(base.getDate() - ((base.getDay() + 6) % 7))

export const WEEK: WeekDay[] = Array.from({ length: 7 }, (_, i) => {
  const d = new Date(monday)
  d.setDate(monday.getDate() + i)
  return {
    iso: isoOf(d),
    label: `${d.getMonth() + 1}/${d.getDate()}`,
    weekday: WEEK_CN[i],
    isToday: isoOf(d) === TODAY.date,
  }
})

const sunday = WEEK[6] ? new Date(`${WEEK[6].iso}T00:00:00`) : base
export const WEEK_TITLE = `${monday.getFullYear()}年${monday.getMonth() + 1}月${monday.getDate()}日 - ${sunday.getMonth() + 1}月${sunday.getDate()}日`

export type EventTone = 'brand' | 'success' | 'warning' | 'purple' | 'pink'

export interface CalEvent {
  id: string
  /** 0=周一 … 6=周日 */
  day: number
  /** 开始小时，9.5 = 09:30 */
  start: number
  end: number
  title: string
  tone: EventTone
  place?: string
  owner?: string
}

export const EVENTS: CalEvent[] = [
  { id: 'e1', day: 0, start: 9.5, end: 10, title: '每日站会', tone: 'success', place: '会议室 3F-A', owner: '技术研发部' },
  { id: 'e2', day: 1, start: 14, end: 15.5, title: '产品需求评审', tone: 'brand', place: '线上 · 飞书会议', owner: '产品设计部' },
  { id: 'e3', day: 1, start: 16.5, end: 17, title: '1v1 沟通 · 李四', tone: 'purple', place: '3F 小会议室', owner: '张三' },
  { id: 'e4', day: 2, start: 10, end: 11, title: '交互方案走查', tone: 'warning', place: '设计工位区', owner: '郑冬' },
  { id: 'e5', day: 3, start: 9, end: 10, title: '迭代计划会', tone: 'brand', place: '大会议室', owner: '全组' },
  { id: 'e6', day: 3, start: 15, end: 16, title: '技术方案评审', tone: 'success', place: '线上', owner: '何敏' },
  { id: 'e7', day: 4, start: 11, end: 12, title: '跨部门对齐', tone: 'purple', place: '会议室 3F-C', owner: '冯刚' },
  { id: 'e8', day: 4, start: 16, end: 17, title: '周会 · 本周复盘', tone: 'brand', place: '大会议室', owner: '全组' },
  { id: 'e9', day: 5, start: 10, end: 12, title: '版本发布值守', tone: 'warning', place: '线上', owner: '高翔' },
  { id: 'e10', day: 6, start: 11, end: 13, title: '家庭聚餐', tone: 'pink', place: '光谷天地', owner: '个人日程' },
]

export function eventsOn(list: CalEvent[], day: number): CalEvent[] {
  return list.filter((e) => e.day === day).sort((a, b) => a.start - b.start)
}

/** 小时 → HH:mm */
export function fmtHour(h: number): string {
  const hh = Math.floor(h)
  const mm = Math.round((h - hh) * 60)
  return `${pad(hh)}:${pad(mm)}`
}
