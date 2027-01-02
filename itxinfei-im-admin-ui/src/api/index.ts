import { clearToken, downloadFile, getToken, http, HttpError, setToken, upload } from './http'
import { mockApi, USE_MOCK } from './mock'

/** 演示模式开关统一从接口层出，页面与组件都不许各自读 env */
export { USE_MOCK } from './mock'
import type { ConfigSaveResult, LoginResult, MessageRow, SystemConfigData } from './types'
import { DEFAULT_SYSTEM_CONFIG } from './types'

/**
 * 接口层。页面只调这里，不直接碰 fetch / mock。
 *
 * 路径已按后端实际 @RequestMapping 对齐（2026-11-24 全量探测 200 通过）：
 *   - IM 管理端：/api/admin/users、/api/admin/groups、/api/admin/messages、/api/admin/stats/*、/api/admin/audit/*
 *   - IM 客户端：/api/im/conversation/*、/api/im/message/*、/api/im/ding/*、/api/im/email/*、/api/im/cloud/*
 *   - 若依原生：/system/user、/system/role、/system/dept、/monitor/online、/monitor/operlog
 *
 * 后端确实没有的接口用 notReady() 显式抛出，避免关掉 mock 后静默 404。
 * 前端不再剥 /api 前缀，vite proxy 只转发不改写。
 */

function notReady(what: string): never {
  throw new HttpError(`后端未提供「${what}」接口，需要先在 itxinfei-im-im 补 controller`, 501)
}

/** 后端三种列表包装：裸数组 / { list } / { rows }，统一取出 */
function listOf<T = Record<string, unknown>>(d: unknown): T[] {
  if (Array.isArray(d)) return d as T[]
  const o = d as { list?: T[]; rows?: T[] } | null
  if (o && Array.isArray(o.list)) return o.list
  if (o && Array.isArray(o.rows)) return o.rows
  return []
}

export const authApi = {
  login: async (username: string, password: string): Promise<LoginResult> => {
    if (USE_MOCK) return mockApi.login({ username, password })
    const raw = await http.post<{ token?: string }>('/login', { username, password })
    const token = raw?.token || (raw as unknown as { data?: { token?: string } })?.data?.token || ''
    if (!token) throw new HttpError('登录失败：后端未返回 token', 500)
    setToken(token)
    return { token, expiresIn: 12 * 3600 }
  },
  logout: async (): Promise<void> => {
    if (USE_MOCK) return mockApi.logout()
    try {
      await http.post<void>('/logout', undefined, true)
    } finally {
      clearToken()
    }
  },
  /** 当前用户资料与权限包（若依 /getInfo 把 user/roles/permissions 放在顶层） */
  info: async (): Promise<Record<string, unknown>> => {
    if (USE_MOCK) return {}
    return http.get<Record<string, unknown>>('/getInfo', undefined, true)
  },
}

export const messageApi = {
  /** 消息审计列表：GET /api/admin/messages?pageNum&pageSize */
  list: (params?: { pageNum?: number; pageSize?: number }) =>
    USE_MOCK
      ? mockApi.messageList()
      : http
          .get<unknown>('/api/admin/messages', params)
          .then((d) => listOf<Record<string, unknown>>(d).map(toMessageRow)),
  /** 标记风险：后端暂无该接口，只有删除/批量删除 */
  markRisk: (id: string): Promise<boolean> =>
    USE_MOCK ? mockApi.markMessageRisk(id) : notReady(`消息风险标记（id=${id}）`),
}

function toMessageRow(m: Record<string, unknown>): MessageRow {
  const type = String(m.msgType ?? m.type ?? '1')
  const map: Record<string, MessageRow['type']> = { '1': 'text', '2': 'image', '3': 'file', '4': 'voice' }
  return {
    id: String(m.id ?? m.clientMsgId ?? ''),
    text: String(m.content ?? ''),
    from: String(m.senderName ?? m.senderId ?? ''),
    conv: String(m.conversationName ?? m.conversationId ?? ''),
    type: m.recalled ? 'recalled' : (map[type] || 'text'),
    at: String(m.createTime ?? ''),
    status: m.riskFlag ? 'risk' : 'normal',
    size: String(m.size ?? m.fileSize ?? ''),
    ip: String(m.ip ?? ''),
    client: String(m.client ?? m.deviceType ?? ''),
  }
}

export const conversationApi = {
  /** GET /api/im/conversation/list */
  list: (params?: { pageNum?: number; pageSize?: number }) =>
    USE_MOCK ? mockApi.conversationList() : http.get<unknown>('/api/im/conversation/list', params).then((d) => listOf(d)),
  dissolve: (id: string): Promise<boolean> =>
    USE_MOCK ? mockApi.conversationDissolve(id) : notReady(`解散会话（id=${id}）`),
  create: (body: unknown) =>
    USE_MOCK
      ? mockApi.conversationCreate(body as { name: string; type?: string })
      : notReady('新建会话'),
}

export const userApi = {
  /** GET /api/admin/users?pageNum&pageSize —— 返回 { total, pages, pageSize, list } */
  list: (params?: { pageNum?: number; pageSize?: number; keyword?: string }) =>
    USE_MOCK ? mockApi.userList() : http.get<unknown>('/api/admin/users', params).then((d) => listOf(d)),
  save: (body: unknown) =>
    USE_MOCK ? mockApi.userSave(body as Record<string, unknown> & { id?: string }) : notReady('编辑用户资料'),
  /** PUT /api/admin/users/{id}/status */
  setStatus: (id: string, status: string) =>
    USE_MOCK ? mockApi.userSetStatus(id, status) : http.put<void>(`/api/admin/users/${id}/status`, { status }),
  resetPwd: (id: string) =>
    USE_MOCK ? mockApi.userResetPwd(id) : notReady(`重置密码（id=${id}）`),
  /** POST /api/admin/users/import */
  import: (rows: { name: string; dept: string; role: string; phone: string }[]) =>
    USE_MOCK
      ? mockApi.userImport(rows)
      : http.post<{ added: number; skipped: number }>('/api/admin/users/import', { rows }),
}

export const dingApi = {
  /** 后台看已发出的 DING：GET /api/im/ding/sent（received 是收件视角） */
  list: () => (USE_MOCK ? mockApi.dingList() : http.get<unknown>('/api/im/ding/sent').then((d) => listOf(d))),
  nudge: (id: string) =>
    USE_MOCK ? mockApi.dingNudge(id) : notReady(`DING 催办（id=${id}）`),
  /** PUT /api/im/ding/{id}/cancel */
  revoke: (id: string): Promise<void> =>
    USE_MOCK ? mockApi.dingRevoke(id).then(() => undefined) : http.put<void>(`/api/im/ding/${id}/cancel`),
  /** POST /api/im/ding/send */
  create: (body: unknown) =>
    USE_MOCK ? mockApi.dingCreate(body as Record<string, unknown>) : http.post<Record<string, unknown>>('/api/im/ding/send', body),
}

export const groupApi = {
  /** GET /api/admin/groups */
  list: (params?: { pageNum?: number; pageSize?: number; keyword?: string }) =>
    USE_MOCK ? mockApi.groupList() : http.get<unknown>('/api/admin/groups', params).then((d) => listOf(d)),
  /** POST /api/im/group/announcement */
  announce: (body: unknown) =>
    USE_MOCK
      ? mockApi.groupAnnounce(body as { groupId: string; title: string })
      : http.post<{ notified: number }>('/api/im/group/announcement', body),
  create: (body: unknown) =>
    USE_MOCK ? mockApi.groupCreate(body as Record<string, unknown>) : notReady('新建群'),
  /** DELETE /api/admin/groups/{id} */
  remove: (id: string) => (USE_MOCK ? mockApi.groupRemove(id) : http.del<void>(`/api/admin/groups/${id}`)),
  /** GET /api/admin/groups/{id}/members */
  members: (id: string) =>
    USE_MOCK ? mockApi.groupMembers(id) : http.get<unknown>(`/api/admin/groups/${id}/members`).then((d) => listOf(d)),
  memberAdd: (body: { groupId: string; userIds: string[] }) =>
    USE_MOCK ? mockApi.groupMemberAdd(body) : notReady('批量加群成员'),
  /** DELETE /api/admin/groups/{groupId}/members/{userId} */
  memberRemove: (body: { groupId: string; userIds: string[] }) =>
    USE_MOCK
      ? mockApi.groupMemberRemove(body)
      : Promise.all(body.userIds.map((uid) => http.del<void>(`/api/admin/groups/${body.groupId}/members/${uid}`))).then(
          () => ({ removed: body.userIds.length }),
        ),
}

export const fileApi = {
  /** GET /api/im/cloud/file/list?folderId=0 */
  list: (folderId = 0) =>
    USE_MOCK ? mockApi.fileList() : http.get<unknown>('/api/im/cloud/file/list', { folderId }).then((d) => listOf(d)),
  /** POST /api/im/cloud/file/upload（multipart） */
  upload: (
    file: { name: string; size: number },
    meta: { where: string; groupId?: string; folderId?: number },
    onProgress?: (pct: number) => void,
  ) => {
    if (USE_MOCK) return mockApi.fileUpload({ ...file, ...meta })
    const form = new FormData()
    form.append('folderId', String(meta.folderId ?? 0))
    form.append('where', meta.where)
    if (meta.groupId) form.append('groupId', meta.groupId)
    form.append('file', (file as { raw?: File }).raw as File)
    return upload<Record<string, unknown>>('/api/im/cloud/file/upload', form, onProgress)
  },
  /** DELETE /api/im/cloud/file/{id} */
  remove: (id: string) => (USE_MOCK ? mockApi.fileRemove(id) : http.del<void>(`/api/im/cloud/file/${id}`)),
  /** 后端没有单文件二进制下载接口，只有 file/list + 预览；需要新增 GET /cloud/file/{id}/download */
  download: (id: string): Promise<Blob> =>
    USE_MOCK ? mockApi.fileDownload(id) : notReady(`文件下载（id=${id}）`),
  /** POST /api/im/cloud/share/create */
  share: (id: string) =>
    USE_MOCK
      ? mockApi.fileShare(id)
      : http.post<{ url: string; expireAt: string }>('/api/im/cloud/share/create', { fileId: id }),
  cleanExpired: () => (USE_MOCK ? mockApi.fileCleanExpired() : notReady('清理过期文件')),
  quota: () =>
    USE_MOCK
      ? Promise.resolve({ used: 0, total: 0 })
      : http.get<Record<string, unknown>>('/api/im/cloud/quota'),
}

export const mailApi = {
  /** GET /api/im/email/list */
  list: () => (USE_MOCK ? mockApi.mailList() : http.get<unknown>('/api/im/email/list').then((d) => listOf(d))),
  resend: (id: string) =>
    USE_MOCK ? mockApi.mailResend(id) : notReady(`邮件重发（id=${id}）`),
}

export const roleApi = {
  /** GET /system/role/list → { rows } */
  list: () =>
    USE_MOCK
      ? mockApi.roleList()
      : http
          .get<unknown>('/system/role/list')
          .then((d) => ({ roles: listOf<Record<string, unknown>>(d), groups: [] as unknown[] })),
  setStatus: (id: string, status: string) =>
    USE_MOCK ? mockApi.roleSetStatus(id, status) : notReady(`角色启停（id=${id}）`),
  /** POST /system/role */
  create: (body: unknown) =>
    USE_MOCK ? mockApi.roleCreate(body as Record<string, unknown>) : http.post<Record<string, unknown>>('/system/role', body),
}

export const onlineApi = {
  /** GET /monitor/online/list → { rows } */
  list: () => (USE_MOCK ? mockApi.onlineList() : http.get<unknown>('/monitor/online/list').then((d) => listOf(d))),
  /** DELETE /monitor/online/{tokenId} */
  kick: (tokenId: string) => (USE_MOCK ? mockApi.onlineKick(tokenId) : http.del<void>(`/monitor/online/${tokenId}`)),
  kickAll: () => (USE_MOCK ? mockApi.onlineKickAll() : notReady('强制全部下线')),
}

export const logApi = {
  /** GET /monitor/operlog/list → { rows } */
  list: () => (USE_MOCK ? mockApi.logList() : http.get<unknown>('/monitor/operlog/list').then((d) => listOf(d))),
}

export const orgApi = {
  /** GET /system/dept/list（若依返回带 children 的树） */
  tree: () => (USE_MOCK ? mockApi.orgTree() : http.get<unknown>('/system/dept/list').then((d) => listOf(d))),
  /** POST /system/dept */
  create: (body: { parentId: string; name: string; head?: string }) =>
    USE_MOCK ? mockApi.deptCreate(body) : http.post<Record<string, unknown>[]>('/system/dept', body),
  /** PUT /system/dept */
  update: (body: { id: string; name?: string; head?: string }) =>
    USE_MOCK ? mockApi.deptUpdate(body) : http.put<Record<string, unknown>[]>('/system/dept', body),
  /** DELETE /system/dept/{id} */
  remove: (id: string) => (USE_MOCK ? mockApi.deptRemove(id) : http.del<Record<string, unknown>[]>(`/system/dept/${id}`)),
  /** GET /system/user/list?deptId= */
  staff: (id: string) =>
    USE_MOCK ? mockApi.orgStaff(id) : http.get<unknown>('/system/user/list', { deptId: id }).then((d) => listOf(d)),
  memberPost: (body: { deptId: string; memberId: string; post: string }) =>
    USE_MOCK ? mockApi.deptMemberPost(body) : notReady('设置成员岗位'),
  leader: (body: { deptId: string; memberId: string }) =>
    USE_MOCK ? mockApi.deptLeader(body) : notReady('设置部门负责人'),
}

function cloneDefaults(): SystemConfigData {
  return JSON.parse(JSON.stringify(DEFAULT_SYSTEM_CONFIG)) as SystemConfigData
}

export const configApi = {
  /** GET /api/admin/system-config：后端只返回 6 个数值键，其余沿用前端基线 */
  get: async (): Promise<SystemConfigData> => {
    if (USE_MOCK) return mockApi.systemConfig()
    const raw = (await http.get<Record<string, unknown>>('/api/admin/system-config')) || {}
    const d = cloneDefaults()
    const num = (key: string, fallback: number) => {
      const v = Number(raw[key])
      return Number.isFinite(v) && v > 0 ? v : fallback
    }
    d.security.passwordLevel = num('password-complexity-level', d.security.passwordLevel)
    d.security.loginFailLimit = num('login-failure-threshold', d.security.loginFailLimit)
    d.security.sessionMinutes = num('session-expire-minutes', d.security.sessionMinutes)
    d.file.maxMb = num('upload-max-file-mb', d.file.maxMb)
    d.message.maxLength = num('max-message-length', d.message.maxLength)
    d.message.recallMinutes = num('recall-time-limit', d.message.recallMinutes)
    d.meta.updatedBy = '后端实时值'
    d.meta.updatedAt = '仅 6 项可读，其余为默认基线'
    return d
  },
  /**
   * 保存。后端当前只接受 6 个键，其余配置原样留在前端并列为「未提交」，
   * 不做假成功，等 itxinfei-im-im 补接口后再接。
   */
  save: async (cfg: SystemConfigData): Promise<ConfigSaveResult> => {
    if (USE_MOCK) return mockApi.saveSystemConfig(cfg)
    const items = [
      { key: 'password-complexity-level', label: '密码复杂度', value: cfg.security.passwordLevel },
      { key: 'login-failure-threshold', label: '登录失败锁定', value: cfg.security.loginFailLimit },
      { key: 'session-expire-minutes', label: '会话有效期', value: cfg.security.sessionMinutes },
      { key: 'upload-max-file-mb', label: '单文件上限', value: cfg.file.maxMb },
      { key: 'max-message-length', label: '消息长度上限', value: cfg.message.maxLength },
    ]
    await Promise.all(
      items.map((i) => http.put<void>(`/api/admin/system-config/${i.key}`, i.value)),
    )
    await http.put<void>(
      `/api/admin/system-config/recall-time-limit?minutes=${encodeURIComponent(cfg.message.recallMinutes)}`,
    )
    return {
      saved: [...items.map((i) => i.label), '消息撤回时限'],
      skipped: ['文件格式白名单', '存储配额', '图片大小上限', '群组上限与权限', '功能开关', 'AI 配置', '系统公告'],
    }
  },
}

export const dashboardApi = {
  /** GET /api/admin/stats/overview */
  overview: () =>
    USE_MOCK ? mockApi.dashboardOverview() : http.get<Record<string, unknown>>('/api/admin/stats/overview'),
  /** 额外的真实统计口，页面按需接：/api/admin/stats/users/active、/groups/active、/messages */
  activeUsers: () => (USE_MOCK ? Promise.resolve([]) : http.get<unknown>('/api/admin/stats/users/active')),
  activeGroups: () => (USE_MOCK ? Promise.resolve([]) : http.get<unknown>('/api/admin/stats/groups/active')),
  messageTrend: () => (USE_MOCK ? Promise.resolve([]) : http.get<unknown>('/api/admin/stats/messages')),
}

export { HttpError, getToken, setToken, clearToken, downloadFile }
export type { ApiResult, PageResult, LoginResult, MessageRow } from './types'
