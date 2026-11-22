import { reactive } from 'vue'

export type ToastTone = 'success' | 'warn' | 'danger' | 'info'

export type ToastItem = {
  id: number
  text: string
  tone: ToastTone
}

export const toastState = reactive<{ items: ToastItem[] }>({ items: [] })

let seq = 0

/** 轻提示，2.6s 自动消失；同时最多保留 3 条 */
export function toast(text: string, tone: ToastTone = 'success', duration = 2600) {
  const id = ++seq
  toastState.items.push({ id, text, tone })
  if (toastState.items.length > 3) toastState.items.shift()
  window.setTimeout(() => {
    const i = toastState.items.findIndex((t) => t.id === id)
    if (i > -1) toastState.items.splice(i, 1)
  }, duration)
  return id
}
