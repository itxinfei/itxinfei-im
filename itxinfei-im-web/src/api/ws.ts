/**
 * IM 实时通道客户端
 *
 * 后端端点是 /ws/im（jakarta @ServerEndpoint），协议为 JSON 文本帧：
 *   客户端上行  { type: 'auth'|'message'|'typing'|'read'|'delivered'|'call'|'ping', data: {...} }
 *   服务端下行  { type: 'connected'|'pong'|'auth_response'|'message'|'message_recall'
 *                       |'message_update'|'typing'|'read'|'reaction'|'online'|'offline'|'call'|'ding', ... }
 *
 * 浏览器 WebSocket 不能自定义请求头，所以 token 走 query（后端 extractTokenFromRequest 支持 query token）。
 * 断线按指数退避重连（1s→2s→…→30s），重连成功后由调用方重新拉一次会话列表补齐漏掉的增量。
 */

export type RealtimeStatus = 'connecting' | 'open' | 'closed'

type Handler = (payload: Record<string, unknown>) => void

/** VITE_API_BASE 形如 https://host:port 时，WS 沿用同一 host；为空则用当前页面 host（dev 走 vite proxy） */
function resolveWsBase(): string {
  const apiBase = (import.meta.env.VITE_API_BASE as string | undefined) ?? ''
  const explicit = import.meta.env.VITE_WS_BASE as string | undefined
  if (explicit) return explicit.replace(/^http/, 'ws')
  // Electron 里 HTTP 走 app:// 同源代理，WebSocket 不能走代理，必须直连 preload 暴露的后端地址
  const desktopBase = (
    window as Window & { electronAPI?: { apiBase?: string } }
  ).electronAPI?.apiBase
  if (desktopBase) {
    try {
      const u = new URL(desktopBase)
      return `${u.protocol === 'https:' ? 'wss' : 'ws'}://${u.host}`
    } catch {
      /* 非法地址退回后续逻辑 */
    }
  }
  if (apiBase) {
    try {
      const u = new URL(apiBase)
      return `${u.protocol === 'https:' ? 'wss' : 'ws'}://${u.host}`
    } catch {
      /* 非法 URL 退回当前 host */
    }
  }
  const proto = location.protocol === 'https:' ? 'wss' : 'ws'
  return `${proto}://${location.host}`
}

const HEARTBEAT_MS = 25000
const MAX_BACKOFF_MS = 30000

export class ImRealtime {
  private ws: WebSocket | null = null
  private readonly handlers = new Map<string, Set<Handler>>()
  private heartbeat: number | undefined
  private retryTimer: number | undefined
  private backoff = 1000
  private disposed = false
  private token = ''
  private status: RealtimeStatus = 'closed'

  /** 建立连接；重复调用会先断开旧连接 */
  connect(token: string): void {
    this.token = token
    this.disposed = false
    this.open()
  }

  /** 全局唯一连接：同一 token 已在连接中/已连上时直接复用，避免切页把连接打断 */
  ensure(token: string): void {
    if (!token) return
    if (!this.disposed && this.token === token && (this.ws || this.retryTimer !== undefined)) return
    this.connect(token)
  }

  get currentStatus(): RealtimeStatus {
    return this.status
  }

  on(event: string, handler: Handler): () => void {
    let set = this.handlers.get(event)
    if (!set) {
      set = new Set()
      this.handlers.set(event, set)
    }
    set.add(handler)
    return () => {
      set?.delete(handler)
    }
  }

  send(type: string, data?: unknown): boolean {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return false
    this.ws.send(JSON.stringify(data === undefined ? { type } : { type, data }))
    return true
  }

  close(): void {
    this.disposed = true
    this.stopHeartbeat()
    window.clearTimeout(this.retryTimer)
    if (this.ws) {
      this.ws.onclose = null
      this.ws.close()
      this.ws = null
    }
    this.emit('status', { status: 'closed' })
  }

  private open(): void {
    if (this.disposed) return
    if (!this.token) {
      this.emit('status', { status: 'closed', reason: 'no-token' })
      return
    }

    this.emit('status', { status: 'connecting' })

    const url = `${resolveWsBase()}/ws/im?token=${encodeURIComponent(this.token)}`
    let ws: WebSocket
    try {
      ws = new WebSocket(url)
    } catch {
      this.scheduleReconnect()
      return
    }
    this.ws = ws

    ws.onopen = () => {
      this.backoff = 1000
      this.startHeartbeat()
      this.emit('status', { status: 'open' })
    }

    ws.onmessage = (ev: MessageEvent<string>) => {
      let frame: Record<string, unknown> | null = null
      try {
        frame = JSON.parse(ev.data) as Record<string, unknown>
      } catch {
        return
      }
      const type = String(frame.type ?? '')
      if (!type) return

      switch (type) {
        case 'connected':
        case 'pong':
        case 'auth_response':
          // 连接级回执：只用于维持链路判断，不往上抛
          if (type !== 'pong') this.emit('ready', frame)
          return
        case 'message':
          this.emit('message', (frame.data ?? frame) as Record<string, unknown>)
          return
        case 'message_recall':
          this.emit('recall', (frame.data ?? frame) as Record<string, unknown>)
          return
        case 'message_update':
          this.emit('update', (frame.data ?? frame) as Record<string, unknown>)
          return
        default:
          // read / typing / reaction / online / offline / call / ding 原样抛出，调用方按需订阅
          this.emit(type, frame)
      }
    }

    ws.onclose = () => {
      this.stopHeartbeat()
      this.ws = null
      this.emit('status', { status: 'closed' })
      this.scheduleReconnect()
    }

    ws.onerror = () => {
      // onerror 之后必然触发 onclose，重连逻辑统一在 onclose 处理
    }
  }

  private scheduleReconnect(): void {
    if (this.disposed) return
    window.clearTimeout(this.retryTimer)
    const delay = this.backoff
    this.backoff = Math.min(this.backoff * 2, MAX_BACKOFF_MS)
    this.emit('status', { status: 'closed', retryIn: delay })
    this.retryTimer = window.setTimeout(() => this.open(), delay)
  }

  private startHeartbeat(): void {
    this.stopHeartbeat()
    this.heartbeat = window.setInterval(() => this.send('ping'), HEARTBEAT_MS)
  }

  private stopHeartbeat(): void {
    if (this.heartbeat !== undefined) {
      window.clearInterval(this.heartbeat)
      this.heartbeat = undefined
    }
  }

  private emit(event: string, payload: Record<string, unknown>): void {
    if (event === 'status') this.status = String(payload.status ?? 'closed') as RealtimeStatus
    const set = this.handlers.get(event)
    if (!set) return
    for (const handler of set) {
      try {
        handler(payload)
      } catch (e) {
        console.warn(`[realtime] ${event} 处理异常`, e)
      }
    }
  }
}

export const realtime = new ImRealtime()
