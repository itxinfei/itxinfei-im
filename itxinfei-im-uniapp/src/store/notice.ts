/**
 * 工作台通知中心。种子先渲染，接口回来再替换；
 * "点一条就变已读、红点跟着少"仍然靠这份 reactive 跨页生效。
 */
import { computed, reactive } from 'vue'
import { NOTICES, type Notice } from '@/mock'
import { noticeApi, USE_MOCK } from '@/api'

/* 真实模式初值为空，接口回来再填；mock 才用本地种子 */
export const notices = reactive<Notice[]>(USE_MOCK ? NOTICES.map((n) => ({ ...n })) : [])

export const unreadCount = computed(() => notices.filter((n) => !n.read).length)

let loading: Promise<void> | null = null

export function loadNotices(): Promise<void> {
  if (loading) return loading
  loading = noticeApi
    .list()
    .then((list) => {
      if (Array.isArray(list) && list.length) notices.splice(0, notices.length, ...list)
    })
    .catch(() => {
      /* 离线时保留种子 */
    })
    .finally(() => {
      loading = null
    })
  return loading
}

export function readOne(id: number) {
  const n = notices.find((x) => x.id === id)
  if (n) n.read = true
}

export function readAll() {
  for (const n of notices) n.read = true
  void noticeApi.readAll().catch(() => {})
}
