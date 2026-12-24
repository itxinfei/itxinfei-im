import { ElMessage } from 'element-plus'

export type ToastTone = 'success' | 'warn' | 'danger' | 'info'

let seq = 0

/** 轻提示：统一走 Element Plus ElMessage，自动消失 */
export function toast(text: string, tone: ToastTone = 'success', duration = 2600): number {
  const id = ++seq
  ElMessage({
    message: text,
    type: tone === 'warn' ? 'warning' : tone === 'danger' ? 'error' : tone,
    duration,
  })
  return id
}
