import { toast } from '@/components/toast'
import type { ApiResult } from './types'

/* 后端前缀不统一（/api/admin/*、/api/im/*、/system/*、/monitor/*），
   BASE 留空，路径一律写全量真路径，由 vite proxy 按前缀转发。 */
const BASE = (import.meta.env.VITE_API_BASE as string) || ''
const TOKEN_KEY = 'itxinfei-im-admin.token'
const TIMEOUT = 15000

export class HttpError extends Error {
  code: number
  constructor(msg: string, code = -1) {
    super(msg)
    this.code = code
  }
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}
export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}
export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'

interface Options {
  method?: Method
  params?: Record<string, unknown>
  body?: unknown
  /** 静默：不弹 toast，由调用方自己处理错误 */
  silent?: boolean
}

function qs(params?: Record<string, unknown>) {
  if (!params) return ''
  const sp = new URLSearchParams()
  for (const [k, v] of Object.entries(params)) {
    if (v === undefined || v === null || v === '') continue
    sp.append(k, String(v))
  }
  const s = sp.toString()
  return s ? `?${s}` : ''
}

/**
 * 统一请求入口。约定后端返回 { code, msg, data }，code === 200 视为成功。
 * 401 直接清 token 并回登录页，其它错误抛 HttpError，默认弹一次 toast。
 */
export async function request<T>(path: string, opts: Options = {}): Promise<T> {
  const { method = 'GET', params, body, silent = false } = opts
  const url = BASE + path + qs(params)
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), TIMEOUT)
  const token = getToken()

  try {
    const res = await fetch(url, {
      method,
      signal: ctrl.signal,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })

    if (res.status === 401) {
      clearToken()
      window.location.href = '/login'
      throw new HttpError('登录已过期，请重新登录', 401)
    }
    if (!res.ok) throw new HttpError(`请求失败（HTTP ${res.status}）`, res.status)

    const json = (await res.json()) as ApiResult<T>
    if (json.code !== 200) {
      if (!silent) toast(json.msg || '操作没成功', 'danger')
      throw new HttpError(json.msg || '操作没成功', json.code)
    }
    /* 大多数接口把业务数据放 data；/login、/getInfo 直接放顶层，此时回整包 */
    const payload = json as unknown as Record<string, unknown>
    return (payload.data !== undefined ? payload.data : payload) as T
  } catch (e) {
    const err = e as Error
    if (err instanceof HttpError) throw err
    if (err.name === 'AbortError') {
      if (!silent) toast('请求超时，稍后再试', 'danger')
      throw new HttpError('请求超时', 408)
    }
    if (!silent) toast('连不上后端，确认服务是否启动', 'danger')
    throw new HttpError(err.message || '网络异常', -1)
  } finally {
    clearTimeout(timer)
  }
}

export const http = {
  get: <T>(path: string, params?: Record<string, unknown>, silent?: boolean) =>
    request<T>(path, { params, silent }),
  post: <T>(path: string, body?: unknown, silent?: boolean) =>
    request<T>(path, { method: 'POST', body, silent }),
  put: <T>(path: string, body?: unknown, silent?: boolean) =>
    request<T>(path, { method: 'PUT', body, silent }),
  del: <T>(path: string, params?: Record<string, unknown>, silent?: boolean) =>
    request<T>(path, { method: 'DELETE', params, silent }),
}

/**
 * 下载文件：后端直接回二进制流，不走 { code, msg, data } 包装。
 */
export async function downloadFile(path: string): Promise<Blob> {
  const token = getToken()
  const res = await fetch(BASE + path, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (res.status === 401) {
    clearToken()
    window.location.href = '/login'
    throw new HttpError('登录已过期，请重新登录', 401)
  }
  if (!res.ok) {
    toast('下载失败，稍后再试', 'danger')
    throw new HttpError(`下载失败（HTTP ${res.status}）`, res.status)
  }
  return res.blob()
}

/**
 * 文件上传。用 XHR 是为了拿到真实上传进度（fetch 没有上传进度）。
 * 后端同样返回 { code, msg, data }。
 */
export function upload<T>(path: string, form: FormData, onProgress?: (pct: number) => void): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', BASE + path)
    const token = getToken()
    if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`)
    xhr.timeout = 60000
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable && onProgress) onProgress(Math.round((e.loaded / e.total) * 100))
    }
    xhr.onload = () => {
      if (xhr.status === 401) {
        clearToken()
        window.location.href = '/login'
        reject(new HttpError('登录已过期，请重新登录', 401))
        return
      }
      try {
        const json = JSON.parse(xhr.responseText) as ApiResult<T>
        if (json.code !== 200) {
          toast(json.msg || '上传没成功', 'danger')
          reject(new HttpError(json.msg || '上传没成功', json.code))
          return
        }
        if (onProgress) onProgress(100)
        resolve(json.data)
      } catch {
        reject(new HttpError(`上传失败（HTTP ${xhr.status}）`, xhr.status))
      }
    }
    xhr.onerror = () => {
      toast('连不上后端，确认服务是否启动', 'danger')
      reject(new HttpError('网络异常', -1))
    }
    xhr.ontimeout = () => {
      toast('上传超时，稍后再试', 'danger')
      reject(new HttpError('上传超时', 408))
    }
    xhr.send(form)
  })
}
