/**
 * 请求层：全端唯一出口。页面与 store 只通过 @/api 调用，不直接碰 uni.request。
 *
 * 约定（对齐 itxinfei-im-im 后端 com.itxinfei.im.controller）：
 *  - 业务前缀统一是 /api/im/*，认证接口是 /login、/logout、/getInfo
 *  - 响应体 { code, msg, data }；登录成功额外返回顶层 token
 *  - 鉴权走 Authorization: Bearer <token>
 *
 * 线程安全前提：token 只在这里读写，页面不缓存 token。
 */

const BASE_URL = (import.meta.env.VITE_API_BASE as string | undefined) || 'http://127.0.0.1:8080'
/** 上传等非 http.request 通道也要拼同一个后端地址，避免两处 base 漂移 */
export const API_BASE_URL = BASE_URL
const TOKEN_KEY = 'itxinfei-im.token'
const TIMEOUT = 15000

export class ApiError extends Error {
  code: number
  constructor(message: string, code = -1) {
    super(message)
    this.code = code
  }
}

export function getToken(): string {
  try {
    return (uni.getStorageSync(TOKEN_KEY) as string) || ''
  } catch {
    return ''
  }
}

export function setToken(token: string) {
  uni.setStorageSync(TOKEN_KEY, token)
}

export function clearToken() {
  uni.removeStorageSync(TOKEN_KEY)
}

interface BackendResult<T> {
  code?: number
  msg?: string
  message?: string
  data?: T
  token?: string
}

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'

function request<T>(method: Method, url: string, data?: unknown, query?: Record<string, unknown>): Promise<T> {
  const qs = query
    ? '?' +
      Object.entries(query)
        .filter(([, v]) => v !== undefined && v !== null && v !== '')
        .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
        .join('&')
    : ''

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url: BASE_URL + url + qs,
      method,
      data: data as any,
      timeout: TIMEOUT,
      header: {
        'Content-Type': 'application/json',
        ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
      },
      success: (res) => {
        const status = res.statusCode || 0
        const body = (res.data || {}) as BackendResult<T>

        if (status === 401) {
          clearToken()
          reject(new ApiError('登录已失效，请重新登录', 401))
          return
        }
        if (status < 200 || status >= 300) {
          reject(new ApiError(body.msg || body.message || `请求失败（${status}）`, status))
          return
        }
        // 二进制下载不走这里，见 downloadFile
        if (body.code !== undefined && body.code !== 200) {
          reject(new ApiError(body.msg || '操作失败', body.code))
          return
        }
        // 登录接口把 token 放在顶层；若依 /getInfo 直接返回 { user, roles }，没有 data 壳
        const payload =
          body.data !== undefined ? body.data : body.token !== undefined ? body.token : body
        resolve(payload as T)
      },
      fail: (err) => {
        const msg = (err && (err as any).errMsg) || '网络异常，请检查服务是否可用'
        reject(new ApiError(String(msg)))
      },
    })
  })
}

export const http = {
  get: <T>(url: string, query?: Record<string, unknown>) => request<T>('GET', url, undefined, query),
  post: <T>(url: string, data?: unknown) => request<T>('POST', url, data),
  put: <T>(url: string, data?: unknown) => request<T>('PUT', url, data),
  del: <T>(url: string, data?: unknown) => request<T>('DELETE', url, data),
}

/** 文件下载：H5 端直接返回 blob url，App 端走 uni.downloadFile 后再保存 */
export function downloadFile(url: string): Promise<string> {
  return new Promise((resolve, reject) => {
    uni.downloadFile({
      url: BASE_URL + url,
      header: getToken() ? { Authorization: `Bearer ${getToken()}` } : {},
      success: (res) => {
        if (res.statusCode === 200) resolve(res.tempFilePath)
        else reject(new ApiError(`下载失败（${res.statusCode}）`, res.statusCode))
      },
      fail: () => reject(new ApiError('下载失败')),
    })
  })
}
