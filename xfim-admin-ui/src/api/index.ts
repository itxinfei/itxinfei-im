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

export const conversationApi = {
  list: () => (USE_MOCK ? mockApi.conversationList() : http.get<Record<string, unknown>[]>('/im/conversation/list')),
  dissolve: (id: string) => http.put<void>('/im/conversation/dissolve', { id }),
  create: (body: unknown) => http.post<Record<string, unknown>>('/im/conversation', body),
}

export const userApi = {
  list: () => (USE_MOCK ? mockApi.userList() : http.get<Record<string, unknown>[]>('/system/user/list')),
  save: (body: unknown) => http.put<void>('/system/user', body),
  setStatus: (id: string, status: string) => http.put<void>('/system/user/status', { id, status }),
  resetPwd: (id: string) => http.post<{ expireHours: number }>('/system/user/resetPwd', { id }),
}

export const dingApi = {
  list: () => (USE_MOCK ? mockApi.dingList() : http.get<Record<string, unknown>[]>('/im/ding/list')),
  nudge: (id: string) => http.post<{ nudgeCount: number }>('/im/ding/nudge', { id }),
  revoke: (id: string) => http.post<void>('/im/ding/revoke', { id }),
  create: (body: unknown) => http.post<Record<string, unknown>>('/im/ding', body),
}

export const groupApi = {
  list: () => (USE_MOCK ? mockApi.groupList() : http.get<Record<string, unknown>[]>('/im/group/list')),
  announce: (body: unknown) => http.post<{ notified: number }>('/im/group/announcement', body),
  create: (body: unknown) => http.post<Record<string, unknown>>('/im/group', body),
  remove: (id: string) => http.del<void>(`/im/group/${id}`),
}

export const fileApi = {
  list: () => (USE_MOCK ? mockApi.fileList() : http.get<Record<string, unknown>[]>('/im/cloudDrive/list')),
  remove: (id: string) => http.del<void>(`/im/cloudDrive/${id}`),
  share: (id: string) => http.post<{ url: string; expireAt: string }>('/im/cloudDrive/share', { id }),
  cleanExpired: () => http.post<{ cleaned: number }>('/im/cloudDrive/cleanExpired'),
}

export const mailApi = {
  list: () => (USE_MOCK ? mockApi.mailList() : http.get<Record<string, unknown>[]>('/im/email/list')),
  resend: (id: string) => http.post<void>('/im/email/resend', { id }),
}

export const roleApi = {
  list: () =>
    USE_MOCK
      ? mockApi.roleList()
      : http.get<{ roles: Record<string, unknown>[]; groups: unknown[] }>('/system/role/list'),
  setStatus: (id: string, status: string) => http.put<void>('/system/role/status', { id, status }),
  create: (body: unknown) => http.post<Record<string, unknown>>('/system/role', body),
}

export const onlineApi = {
  list: () => (USE_MOCK ? mockApi.onlineList() : http.get<Record<string, unknown>[]>('/monitor/online/list')),
  kick: (tokenId: string) => http.del<void>(`/monitor/online/${tokenId}`),
  kickAll: () => http.del<void>('/monitor/online/all'),
}

export const logApi = {
  list: () => (USE_MOCK ? mockApi.logList() : http.get<Record<string, unknown>[]>('/monitor/operlog/list')),
}

export const orgApi = {
  tree: () => (USE_MOCK ? mockApi.orgTree() : http.get<Record<string, unknown>[]>('/system/dept/tree')),
}

export const dashboardApi = {
  overview: () => (USE_MOCK ? mockApi.dashboardOverview() : http.get<Record<string, unknown>>('/im/dashboard/overview')),
}

export { HttpError, getToken, setToken, clearToken } from './http'
export type { ApiResult, PageResult, LoginResult, MessageRow } from './types'
