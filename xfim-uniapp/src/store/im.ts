/**
 * 会话列表状态。首屏先用本地种子渲染，接口回来再整体替换：
 * 页面永远只读这份 reactive，不再直接 import @/mock 的常量。
 */
import { reactive } from 'vue'
import { SESSIONS, type Session } from '@/mock'
import { sessionApi } from '@/api'

export const sessions = reactive<Session[]>(SESSIONS.map((s) => ({ ...s })))

let loading: Promise<void> | null = null

/** 拉真实会话列表。失败保留种子数据，页面不至于空白 */
export function loadSessions(force = false): Promise<void> {
  if (loading && !force) return loading
  // 拉列表前先记下本地草稿：接口不返回草稿时不能把用户没发出去的字冲掉
  const draftById = new Map(
    sessions.filter((s) => s.draftText).map((s) => [s.id, { draft: s.draft, draftText: s.draftText }]),
  )
  loading = sessionApi
    .list()
    .then((list) => {
      if (Array.isArray(list) && list.length) {
        sessions.splice(
          0,
          sessions.length,
          ...list.map((s) => ({ ...s, ...(draftById.get(s.id) ?? {}) })),
        )
      }
    })
    .catch(() => {
      /* 离线时保留种子 */
    })
    .finally(() => {
      loading = null
    })
  return loading
}

/** 进入会话即视为已读，并回写后端（失败不回滚本地，下次刷新会纠正） */
export function markRead(id: number) {
  const s = sessions.find((x) => x.id === id)
  if (s) s.unread = 0
  void sessionApi.markRead(id).catch(() => {})
}

/** 列表上直接点未读徽标清红点：未读和 @我 一起清，否则徽标没了 @ 还挂着更费解 */
export function clearUnread(id: number) {
  const s = sessions.find((x) => x.id === id)
  if (!s) return
  s.unread = 0
  s.atMe = false
  void sessionApi.markRead(id).catch(() => {})
}

/** 手动标未读：至少 1 条，失败回滚，和桌面端同一接口 */
export function markUnread(id: number) {
  const s = sessions.find((x) => x.id === id)
  if (!s || s.unread) return
  s.unread = 1
  void sessionApi.markUnread(id).catch(() => {
    if (s.unread === 1) s.unread = 0
  })
}

/** 改会话摘要/时间：发消息、转发后列表要立刻变，不依赖下一次刷新 */
export function touchSession(id: number, summary: string, time: string) {
  const s = sessions.find((x) => x.id === id)
  if (!s) return
  s.summary = summary
  s.time = time
}

const draftTimers = new Map<number, ReturnType<typeof setTimeout>>()

/** 输入即记草稿：会话行立刻出现 [草稿]，接口 600ms 防抖落库，不每敲一个字打一次后端 */
export function saveDraft(id: number, text: string) {
  const s = sessions.find((x) => x.id === id)
  if (!s) return
  s.draftText = text
  s.draft = text.trim().length > 0

  const old = draftTimers.get(id)
  if (old) clearTimeout(old)
  draftTimers.set(
    id,
    setTimeout(() => {
      draftTimers.delete(id)
      void sessionApi.saveDraft(id, text).catch(() => {})
    }, 600),
  )
}
