/**
 * 工作台通知中心。mock 数据同样是普通数组，页面要能"点一条就变已读、红点跟着少"，
 * 所以用 reactive 包一层，首页铃铛和通知页共用同一份，跨页才算数。
 */
import { computed, reactive } from 'vue'
import { NOTICES, type Notice } from '@/mock'

export const notices = reactive<Notice[]>(NOTICES.map((n) => ({ ...n })))

export const unreadCount = computed(() => notices.filter((n) => !n.read).length)

export function readOne(id: number) {
  const n = notices.find((x) => x.id === id)
  if (n) n.read = true
}

export function readAll() {
  for (const n of notices) n.read = true
}
