/**
 * DING 收发列表。确认动作要落到接口上，本地先改状态让徽标立刻减一。
 */
import { reactive } from 'vue'
import { DINGS_IN, DINGS_OUT, type DingItem } from '@/mock'
import { dingApi, USE_MOCK } from '@/api'

function withIds(list: DingItem[], prefix: string): DingItem[] {
  return list.map((d, i) => ({ ...d, id: `${prefix}-${i + 1}` }))
}

/* 真实模式初值为空，接口回来再填；mock 才用本地种子 */
export const dingsIn = reactive<DingItem[]>(USE_MOCK ? withIds(DINGS_IN, 'in') : [])
export const dingsOut = reactive<DingItem[]>(USE_MOCK ? withIds(DINGS_OUT, 'out') : [])

let loading: Promise<void> | null = null

export function loadDings(): Promise<void> {
  if (loading) return loading
  loading = Promise.all([dingApi.inbox(), dingApi.outbox()])
    .then(([inbox, outbox]) => {
      if (Array.isArray(inbox) && inbox.length) dingsIn.splice(0, dingsIn.length, ...inbox)
      if (Array.isArray(outbox) && outbox.length) dingsOut.splice(0, dingsOut.length, ...outbox)
    })
    .catch(() => {
      /* 离线时保留种子 */
    })
    .finally(() => {
      loading = null
    })
  return loading
}

export async function confirmDing(id?: string | number) {
  const d = dingsIn.find((x) => String(x.id) === String(id))
  if (d) {
    d.status = 'done'
    d.statusText = '已确认'
  }
  if (id !== undefined) await dingApi.confirm(id).catch(() => {})
}
