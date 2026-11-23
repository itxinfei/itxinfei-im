import { downloadFile, http, upload } from './http'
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
    USE_MOCK ? mockApi.markMessageRisk(id) : http.post<boolean>('/im/message/risk', { id }),
}

export const conversationApi = {
  list: () => (USE_MOCK ? mockApi.conversationList() : http.get<Record<string, unknown>[]>('/im/conversation/list')),
  dissolve: (id: string) =>
    USE_MOCK ? mockApi.conversationDissolve(id) : http.put<boolean>('/im/conversation/dissolve', { id }),
  create: (body: unknown) =>
    USE_MOCK
      ? mockApi.conversationCreate(body as { name: string; type?: string })
      : http.post<Record<string, unknown>>('/im/conversation', body),
}

export const userApi = {
  list: () => (USE_MOCK ? mockApi.userList() : http.get<Record<string, unknown>[]>('/system/user/list')),
  save: (body: unknown) =>
    USE_MOCK ? mockApi.userSave(body as Record<string, unknown> & { id?: string }) : http.put<void>('/system/user', body),
  setStatus: (id: string, status: string) =>
    USE_MOCK ? mockApi.userSetStatus(id, status) : http.put<void>('/system/user/status', { id, status }),
  resetPwd: (id: string) =>
    USE_MOCK ? mockApi.userResetPwd(id) : http.post<{ expireHours: number }>('/system/user/resetPwd', { id }),
  import: (rows: { name: string; dept: string; role: string; phone: string }[]) =>
    USE_MOCK
      ? mockApi.userImport(rows)
      : http.post<{ added: number; skipped: number }>('/system/user/import', { rows }),
}

export const dingApi = {
  list: () => (USE_MOCK ? mockApi.dingList() : http.get<Record<string, unknown>[]>('/im/ding/list')),
  nudge: (id: string) =>
    USE_MOCK ? mockApi.dingNudge(id) : http.post<{ nudgeCount: number }>('/im/ding/nudge', { id }),
  revoke: (id: string) => (USE_MOCK ? mockApi.dingRevoke(id) : http.post<void>('/im/ding/revoke', { id })),
  create: (body: unknown) =>
    USE_MOCK ? mockApi.dingCreate(body as Record<string, unknown>) : http.post<Record<string, unknown>>('/im/ding', body),
}

export const groupApi = {
  list: () => (USE_MOCK ? mockApi.groupList() : http.get<Record<string, unknown>[]>('/im/group/list')),
  announce: (body: unknown) =>
    USE_MOCK
      ? mockApi.groupAnnounce(body as { groupId: string; title: string })
      : http.post<{ notified: number }>('/im/group/announcement', body),
  create: (body: unknown) =>
    USE_MOCK ? mockApi.groupCreate(body as Record<string, unknown>) : http.post<Record<string, unknown>>('/im/group', body),
  remove: (id: string) => (USE_MOCK ? mockApi.groupRemove(id) : http.del<void>(`/im/group/${id}`)),
  members: (id: string) => (USE_MOCK ? mockApi.groupMembers(id) : http.get<Record<string, unknown>>(`/im/group/${id}/members`)),
  memberAdd: (body: { groupId: string; userIds: string[] }) =>
    USE_MOCK ? mockApi.groupMemberAdd(body) : http.post<Record<string, unknown>>('/im/group/member/add', body),
  memberRemove: (body: { groupId: string; userIds: string[] }) =>
    USE_MOCK ? mockApi.groupMemberRemove(body) : http.post<Record<string, unknown>>('/im/group/member/remove', body),
}

export const fileApi = {
  list: () => (USE_MOCK ? mockApi.fileList() : http.get<Record<string, unknown>[]>('/im/cloudDrive/list')),
  upload: (
    file: { name: string; size: number },
    meta: { where: string; groupId?: string },
    onProgress?: (pct: number) => void,
  ) => {
    if (USE_MOCK) return mockApi.fileUpload({ ...file, ...meta })
    const form = new FormData()
    form.append('where', meta.where)
    if (meta.groupId) form.append('groupId', meta.groupId)
    form.append('file', (file as { raw?: File }).raw as File)
    return upload<Record<string, unknown>>('/im/cloudDrive/upload', form, onProgress)
  },
  remove: (id: string) => (USE_MOCK ? mockApi.fileRemove(id) : http.del<void>(`/im/cloudDrive/${id}`)),
  download: (id: string): Promise<Blob> =>
    USE_MOCK ? mockApi.fileDownload(id) : downloadFile(`/im/cloudDrive/${id}/download`),
  share: (id: string) =>
    USE_MOCK ? mockApi.fileShare(id) : http.post<{ url: string; expireAt: string }>('/im/cloudDrive/share', { id }),
  cleanExpired: () =>
    USE_MOCK ? mockApi.fileCleanExpired() : http.post<{ cleaned: number }>('/im/cloudDrive/cleanExpired'),
}

export const mailApi = {
  list: () => (USE_MOCK ? mockApi.mailList() : http.get<Record<string, unknown>[]>('/im/email/list')),
  resend: (id: string) => (USE_MOCK ? mockApi.mailResend(id) : http.post<void>('/im/email/resend', { id })),
}

export const roleApi = {
  list: () =>
    USE_MOCK
      ? mockApi.roleList()
      : http.get<{ roles: Record<string, unknown>[]; groups: unknown[] }>('/system/role/list'),
  setStatus: (id: string, status: string) =>
    USE_MOCK ? mockApi.roleSetStatus(id, status) : http.put<void>('/system/role/status', { id, status }),
  create: (body: unknown) =>
    USE_MOCK ? mockApi.roleCreate(body as Record<string, unknown>) : http.post<Record<string, unknown>>('/system/role', body),
}

export const onlineApi = {
  list: () => (USE_MOCK ? mockApi.onlineList() : http.get<Record<string, unknown>[]>('/monitor/online/list')),
  kick: (tokenId: string) => (USE_MOCK ? mockApi.onlineKick(tokenId) : http.del<void>(`/monitor/online/${tokenId}`)),
  kickAll: () => (USE_MOCK ? mockApi.onlineKickAll() : http.del<void>('/monitor/online/all')),
}

export const logApi = {
  list: () => (USE_MOCK ? mockApi.logList() : http.get<Record<string, unknown>[]>('/monitor/operlog/list')),
}

export const orgApi = {
  tree: () => (USE_MOCK ? mockApi.orgTree() : http.get<Record<string, unknown>[]>('/system/dept/tree')),
  create: (body: { parentId: string; name: string; head?: string }) =>
    USE_MOCK ? mockApi.deptCreate(body) : http.post<Record<string, unknown>[]>('/system/dept', body),
  update: (body: { id: string; name?: string; head?: string }) =>
    USE_MOCK ? mockApi.deptUpdate(body) : http.put<Record<string, unknown>[]>('/system/dept', body),
  remove: (id: string) =>
    USE_MOCK ? mockApi.deptRemove(id) : http.del<Record<string, unknown>[]>(`/system/dept/${id}`),
  staff: (id: string) => (USE_MOCK ? mockApi.orgStaff(id) : http.get<Record<string, unknown>[]>(`/system/dept/${id}/staff`)),
  memberPost: (body: { deptId: string; memberId: string; post: string }) =>
    USE_MOCK ? mockApi.deptMemberPost(body) : http.put<Record<string, unknown>>('/system/dept/member/post', body),
  leader: (body: { deptId: string; memberId: string }) =>
    USE_MOCK ? mockApi.deptLeader(body) : http.put<Record<string, unknown>>('/system/dept/leader', body),
}

export const dashboardApi = {
  overview: () => (USE_MOCK ? mockApi.dashboardOverview() : http.get<Record<string, unknown>>('/im/dashboard/overview')),
}

export { HttpError, getToken, setToken, clearToken } from './http'
export type { ApiResult, PageResult, LoginResult, MessageRow } from './types'
