/**
 * 桌面端统一请求层
 *
 * 路径约定：后端 IM 接口自带 /api 前缀（/api/im/*），若依原生接口无前缀（/login、/system/*）。
 * dev 阶段由 vite.config.ts 的 proxy 转发到 http://localhost:8080，因此 BASE 默认留空；
 * 打包进 Electron 或独立部署时，用 VITE_API_BASE 指向服务端地址。
 */

export class ApiError extends Error {
  readonly code: number

  constructor(message: string, code = -1) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

const BASE = (import.meta.env.VITE_API_BASE as string | undefined) ?? ''
const TOKEN_KEY = 'xfim.token'
const TIMEOUT = 15000

export class TimeoutError extends Error {
  constructor() {
    super('请求超时，请检查网络或服务端状态')
    this.name = 'TimeoutError'
  }
}

export function getToken(): string {
  try {
    return localStorage.getItem(TOKEN_KEY) ?? ''
  } catch {
    return ''
  }
}

export function setToken(token: string): void {
  try {
    localStorage.setItem(TOKEN_KEY, token)
  } catch {
    /* 隐私模式下写入失败不影响使用 */
  }
}

export function clearToken(): void {
  try {
    localStorage.removeItem(TOKEN_KEY)
  } catch {
    /* 隐私模式下删除失败可忽略 */
  }
}

type Query = Record<string, string | number | boolean | null | undefined>

interface Envelope<T> {
  code?: number
  msg?: string
  message?: string
  data?: T
  token?: string
  [key: string]: unknown
}

function buildUrl(url: string, query?: Query): string {
  if (!query) return BASE + url
  const parts: string[] = []
  for (const [k, v] of Object.entries(query)) {
    if (v === undefined || v === null || v === '') continue
    parts.push(`${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
  }
  return BASE + url + (parts.length ? `?${parts.join('&')}` : '')
}

async function request<T>(
  method: string,
  url: string,
  body?: unknown,
  query?: Query,
  rawText = false,
): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': rawText ? 'text/plain;charset=UTF-8' : 'application/json' }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), TIMEOUT)

  let res: Response
  try {
    res = await fetch(buildUrl(url, query), {
      method,
      headers,
      body: body === undefined ? undefined : rawText ? String(body) : JSON.stringify(body),
      signal: controller.signal,
    })
  } catch (e) {
    if (e instanceof DOMException && e.name === 'AbortError') throw new TimeoutError()
    throw new ApiError('网络请求失败，服务端可能未启动')
  } finally {
    clearTimeout(timer)
  }

  if (res.status === 401) {
    clearToken()
    throw new ApiError('登录状态已失效，请重新登录', 401)
  }

  let json: Envelope<T> | T | null = null
  try {
    json = (await res.json()) as Envelope<T> | T
  } catch {
    throw new ApiError(`响应解析失败（HTTP ${res.status}）`, res.status)
  }

  if (!res.ok) {
    const msg = (json as Envelope<T> | null)?.msg ?? (json as Envelope<T> | null)?.message
    throw new ApiError(msg || `请求失败（HTTP ${res.status}）`, res.status)
  }

  const env = json as Envelope<T>
  // 若依统一包体：{ code, msg, data }；登录/用户信息接口把 token、user 放顶层
  if (typeof env?.code === 'number' && env.code !== 200) {
    throw new ApiError(env.msg ?? '请求失败', env.code)
  }
  if (env && 'data' in env && env.data !== undefined) return env.data as T
  return json as T
}

export const http = {
  get: <T>(url: string, query?: Query) => request<T>('GET', url, undefined, query),
  post: <T>(url: string, body?: unknown, query?: Query) => request<T>('POST', url, body, query),
  /** POST 原始文本（后端 @RequestBody String 的布局配置等，避免被再包一层 JSON 引号） */
  postText: <T>(url: string, body: string) => request<T>('POST', url, body, undefined, true),
  put: <T>(url: string, body?: unknown, query?: Query) => request<T>('PUT', url, body, query),
  del: <T>(url: string, body?: unknown, query?: Query) => request<T>('DELETE', url, body, query),

  /**
   * 表单上传（multipart/form-data）。
   * 不能手写 Content-Type，boundary 必须由浏览器自己加，否则后端解析失败直接 400。
   * 超时比普通请求长：图片/文件上传受上行带宽影响，15s 对 20MB 文件不够用。
   */
  async upload<T>(url: string, form: FormData, timeout = 120000): Promise<T> {
    const headers: Record<string, string> = {}
    const token = getToken()
    if (token) headers.Authorization = `Bearer ${token}`

    const controller = new AbortController()
    const timer = setTimeout(() => controller.abort(), timeout)

    let res: Response
    try {
      res = await fetch(BASE + url, { method: 'POST', headers, body: form, signal: controller.signal })
    } catch (e) {
      if (e instanceof DOMException && e.name === 'AbortError') throw new TimeoutError()
      throw new ApiError('上传失败，服务端可能未启动')
    } finally {
      clearTimeout(timer)
    }

    if (res.status === 401) {
      clearToken()
      throw new ApiError('登录状态已失效，请重新登录', 401)
    }

    let json: Envelope<T> | null = null
    try {
      json = (await res.json()) as Envelope<T>
    } catch {
      throw new ApiError(`响应解析失败（HTTP ${res.status}）`, res.status)
    }
    if (!res.ok) {
      throw new ApiError(json?.msg ?? json?.message ?? `上传失败（HTTP ${res.status}）`, res.status)
    }
    if (typeof json?.code === 'number' && json.code !== 200) throw new ApiError(json.msg ?? '上传失败', json.code)
    return (json?.data ?? json) as T
  },
}
