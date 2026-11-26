/**
 * 全局轻提示与确认弹窗。
 * 背景：原来直接用 uni.showToast / uni.showModal，H5 端要盖住 uni 的默认皮肤只能靠一段
 * `!important` 硬压（global.scss 末尾的豁免区），既是样式债，也在 App 端完全失效。
 * 这里自绘一层，API 形状与 uni 对齐（showToast / showModal），页面只要换个 import。
 */
import { reactive } from 'vue'

export interface ToastOptions {
  title: string
  icon?: 'none' | 'success'
  duration?: number
}

export interface ModalOptions {
  title: string
  content?: string
  /** 与 uni 语义一致：显式传 false 表示只有「确定」一个按钮 */
  showCancel?: boolean
  cancelText?: string
  confirmText?: string
  /** 只是取色，用来判断是不是危险操作，不再把颜色写进样式 */
  confirmColor?: string
  success?: (res: { confirm: boolean; cancel: boolean }) => void
}

export const feedback = reactive({
  toast: { show: false, text: '', icon: 'none' as 'none' | 'success' },
  modal: {
    show: false,
    title: '',
    content: '',
    cancelText: '取消',
    confirmText: '确定',
    danger: false,
    cb: null as null | ((res: { confirm: boolean; cancel: boolean }) => void),
  },
})

let toastTimer: ReturnType<typeof setTimeout> | null = null
let toastSeq = 0

export function showToast(o: ToastOptions) {
  const seq = ++toastSeq
  feedback.toast.text = o.title
  feedback.toast.icon = o.icon ?? 'none'
  feedback.toast.show = true
  if (toastTimer) clearTimeout(toastTimer)
  // 连续弹两条时只留最后一条，计时器也跟着重置，避免第一条的定时器提前关掉第二条
  toastTimer = setTimeout(() => {
    if (seq === toastSeq) feedback.toast.show = false
  }, o.duration ?? 2000)
}

export function showModal(o: ModalOptions) {
  feedback.modal.title = o.title
  feedback.modal.content = o.content ?? ''
  feedback.modal.cancelText = o.showCancel === false ? '' : o.cancelText ?? '取消'
  feedback.modal.confirmText = o.confirmText ?? '确定'
  feedback.modal.danger = /danger|f53f3f/i.test(o.confirmColor ?? '')
  feedback.modal.cb = o.success ?? null
  feedback.modal.show = true
}

/** 投递给 showModal 的回调，语义与 uni 一致：confirm 为真表示点了确认 */
export function answerModal(confirm: boolean) {
  const cb = feedback.modal.cb
  feedback.modal.show = false
  feedback.modal.cb = null
  cb?.({ confirm, cancel: !confirm })
}
