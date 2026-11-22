import { http } from './http'
import { mockApi, USE_MOCK } from './mock'
import type { LoginResult, MessageRow } from './types'

/**
 * 接口层。页面只调这里，不直接碰 fetch / mock。
 * 路径按若依风格，与 xfim-admin 的控制器方法名对齐；改后端路径只改这个文件。
 */

export const authApi = {
  login: (username: string, password: string): Promise<LoginResult> =>
    USE_MOCK ? mockApi.login({ username, password }) : http.post<LoginResult>('/login', { username, password }),
  logout: (): Promise<void> => (USE_MOCK ? mockApi.logout() : http.post<void>('/logout')),
}

export const messageApi = {
  /** 消息列表。后端应按 pageNum/pageSize + 筛选条件返回 PageResult，前端先用全量。 */
  list: (): Promise<MessageRow[]> =>
    USE_MOCK ? mockApi.messageList() : http.get<MessageRow[]>('/im/message/list'),
  /** 标记风险：POST /im/message/risk { id } */
  markRisk: (id: string): Promise<boolean> =>
    USE_MOCK ? mockApi.markMessageRisk() : http.post<boolean>('/im/message/risk', { id }),
}

export { HttpError, getToken, setToken, clearToken } from './http'
export type { ApiResult, PageResult, LoginResult, MessageRow } from './types'
