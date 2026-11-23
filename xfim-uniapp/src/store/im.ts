/**
 * 会话列表状态。mock 数据是普通数组，跨页面改不动渲染；
 * 这里用 reactive 包一层，让"进会话后未读清零"这类跨页动作能真实反映到列表上。
 */
import { reactive } from 'vue'
import { SESSIONS, type Session } from '@/mock'

export const sessions = reactive<Session[]>(SESSIONS.map((s) => ({ ...s })))

/** 进入会话即视为已读 */
export function markRead(id: number) {
  const s = sessions.find((x) => x.id === id)
  if (s) s.unread = 0
}

/** 列表上直接点未读徽标清红点：未读和 @我 一起清，否则徽标没了 @ 还挂着更费解 */
export function clearUnread(id: number) {
  const s = sessions.find((x) => x.id === id)
  if (!s) return
  s.unread = 0
  s.atMe = false
}
