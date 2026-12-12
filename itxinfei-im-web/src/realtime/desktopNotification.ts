/**
 * 桌面端系统通知
 *
 * 只在 Electron 壳里生效：网页端 electronAPI 不存在，所有调用直接跳过。
 * 实时连接由 App 全局持有，所以不管当前停在聊天、日历还是邮箱，都能收到新消息提醒。
 */
import { ref } from 'vue'

interface DesktopBridge {
  notify?: (title: string, body: string, data?: { conversationId?: string }) => Promise<unknown>
  onNotificationClick?: (callback: (payload: Record<string, unknown>) => void) => () => void
}

interface SessionMeta {
  name: string
  group: boolean
}

const sessions = new Map<string, SessionMeta>()
let currentUserId = ''

function bridge(): DesktopBridge | undefined {
  return (window as Window & { electronAPI?: DesktopBridge }).electronAPI
}

/** 缓存会话标题：通知里显示群名/对方名，点开时也能按 id 回到对应会话 */
export function rememberSessionMeta(list: Array<{ id: string; name: string; group?: boolean }>): void {
  for (const session of list) {
    sessions.set(String(session.id), { name: session.name, group: Boolean(session.group) })
  }
}

export function setCurrentUserId(id: string): void {
  currentUserId = id
}

/** 窗口在前台时不打扰；最小化到托盘、切到别的应用时才弹系统通知 */
function shouldNotify(): boolean {
  return document.visibilityState !== 'visible' || !document.hasFocus()
}

function previewOf(raw: Record<string, unknown>): string {
  const type = String(raw.type ?? 'TEXT').toUpperCase()
  if (type.includes('IMAGE')) return '[图片]'
  if (type.includes('FILE')) {
    const name = String(raw.fileName ?? '')
    return name ? `[文件] ${name}` : '[文件]'
  }
  return String(raw.content ?? '').trim() || '[新消息]'
}

type NotificationInput = {
  conversationId: string
  title: string
  body: string
}

const NOTIFY_KEY = 'itxinfei-im.notify.desktop'

function readNotifyEnabled(): boolean {
  try {
    return localStorage.getItem(NOTIFY_KEY) !== '0'
  } catch {
    return true
  }
}

/** 桌面通知总开关：设置页修改后立即生效，无需重启客户端 */
export const notifyEnabled = ref(readNotifyEnabled())

export function setNotifyEnabled(enabled: boolean): void {
  notifyEnabled.value = enabled
  try {
    localStorage.setItem(NOTIFY_KEY, enabled ? '1' : '0')
  } catch {
    /* 隐私模式下写入失败不影响当前会话 */
  }
}

function push(input: NotificationInput): void {
  const api = bridge()
  if (!api?.notify || !notifyEnabled.value || !shouldNotify()) return
  void api
    .notify(input.title, input.body, { conversationId: input.conversationId })
    .catch((e) => console.warn('[desktop] 系统通知发送失败', e))
}

/** 普通聊天消息：群聊标题用群名、正文带发送人；单聊标题用发送人 */
export function notifyIncomingMessage(raw: Record<string, unknown>): void {
  const conversationId = String(raw.conversationId ?? '')
  const senderId = String(raw.senderId ?? '')
  if (!conversationId) return
  // 后端会把消息推给所有在线端；自己发的消息不提醒
  if (currentUserId && senderId === currentUserId) return

  const preview = previewOf(raw)
  const senderName = String(raw.senderName ?? '').trim()
  const meta = sessions.get(conversationId)
  const title = meta?.group ? meta.name : senderName || meta?.name || '新消息'
  const body = meta?.group && senderName ? `${senderName}：${preview}` : preview
  push({ conversationId, title, body })
}

/** DING 提醒：比普通消息更急，窗口失焦/收起时必弹 */
export function notifyDing(raw: Record<string, unknown>): void {
  const payload = (raw.payload ?? raw) as Record<string, unknown>
  const conversationId = String(payload.conversationId ?? '')
  const senderId = String(payload.senderId ?? '')
  if (currentUserId && senderId === currentUserId) return
  const senderName = String(payload.senderName ?? '').trim() || '同事'
  const content = String(payload.content ?? '').trim() || '请尽快查看'
  push({
    conversationId,
    title: `DING · ${senderName}`,
    body: content,
  })
}

/** 主进程唤起窗口后把通知上的会话 id 发回来 */
export function onNotificationClick(callback: (conversationId: string) => void): () => void {
  const api = bridge()
  if (!api?.onNotificationClick) return () => undefined
  return api.onNotificationClick((payload) => {
    const id = String(payload.conversationId ?? '')
    if (id) callback(id)
  })
}

/**
 * 通知点击要打开的会话。
 * 不用路由 query 传：聊天页可能还没挂载，query 清理和首次加载容易打架；
 * 这里用一个全局 ref，App 写入、聊天页消费后清空。
 */
export const pendingSessionId = ref('')

export function requestSession(id: string): void {
  pendingSessionId.value = id
}

