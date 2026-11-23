import {
  conversations,
  deptTree,
  dings,
  files,
  groups,
  logs,
  mails,
  messages,
  onlineUsers,
  overview,
  permGroups,
  roles,
  users,
} from '@/mock'
import type { DeptNode } from '@/mock'
import type { LoginResult, MessageRow } from './types'

const clone = <T>(rows: T[]): T[] => rows.map((r) => ({ ...(r as object) })) as T[]

/**
 * 默认走 mock，方便后端没起时也能点。
 * 关掉：在 .env.local 里写 VITE_USE_MOCK=false
 */
export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false'

const BASE_DELAY = 160
const wait = (ms = BASE_DELAY) => new Promise<void>((r) => setTimeout(r, ms))

/**
 * mock 的「库」。读写都在这份内存副本上，页面里点删除、撤回、停用都能看到真实变化；
 * 刷新浏览器就回到初始数据，不会把假数据写进任何存储。
 */
const store = {
  messages: messages.map((m) => ({ ...m })) as MessageRow[],
  conversations: clone(conversations),
  users: clone(users),
  dings: clone(dings).map((d) => ({ ...d, nudges: 0 })),
  groups: clone(groups),
  files: clone(files),
  mails: clone(mails),
  roles: clone(roles),
  online: clone(onlineUsers),
  logs: clone(logs),
  /** 部门树唯一副本：增删改都在这里，读取一律深拷贝出去 */
  depts: JSON.parse(JSON.stringify(deptTree)) as typeof deptTree,
}

const uid = (p: string) => `${p}-${Date.now().toString(36).slice(-5)}`

/** 列表返回副本，页面改动不会污染 store */
const out = <T>(rows: T[]): T[] => clone(rows)
const find = <T extends { id: string }>(rows: T[], id: string) => rows.find((r) => r.id === id)

/** 按 id 找部门节点（返回 store 里的引用，改它等于改库） */
function findDept(id: string, nodes: DeptNode[] = store.depts): DeptNode | null {
  for (const n of nodes) {
    if (n.id === id) return n
    if (n.children) {
      const hit = findDept(id, n.children)
      if (hit) return hit
    }
  }
  return null
}

/** 找部门并带回上级与「不含根」的路径，改名时用来同步用户身上的文本 */
type DeptHit = { node: DeptNode; parent: DeptNode | null; path: string[] }

function findDeptPath(
  nodes: DeptNode[],
  id: string,
  trail: string[] = [],
  parent: DeptNode | null = null,
): DeptHit | null {
  for (const n of nodes) {
    const path = [...trail, n.name]
    if (n.id === id) return { node: n, parent, path: path.slice(1) }
    if (n.children) {
      const hit: DeptHit | null = findDeptPath(n.children, id, path, n)
      if (hit) return hit
    }
  }
  return null
}

export const mockApi = {
  async login(body: { username: string; password: string }): Promise<LoginResult> {
    await wait(320)
    if (!body.username.trim()) throw new Error('请输入账号')
    if (body.password.length < 6) throw new Error('密码至少 6 位')
    return { token: `mock-${Date.now()}`, expiresIn: 7200 }
  },

  async logout(): Promise<void> {
    await wait(80)
  },

  /* ---------- 消息审计 ---------- */
  async messageList(): Promise<MessageRow[]> {
    await wait()
    return out(store.messages)
  },

  async markMessageRisk(id: string): Promise<boolean> {
    await wait(120)
    const m = find(store.messages, id)
    if (!m) throw new Error('消息不存在或已过期')
    m.status = 'risk'
    return true
  },

  /* ---------- 会话 ---------- */
  async conversationList() {
    await wait()
    return out(store.conversations)
  },

  async conversationDissolve(id: string) {
    await wait()
    const c = find(store.conversations, id)
    if (!c) throw new Error('会话不存在')
    c.status = 'dissolved'
    return true
  },

  async conversationCreate(body: { name: string; type?: string; members?: number }) {
    await wait()
    if (!body.name?.trim()) throw new Error('会话名称不能为空')
    if (body.members !== undefined && (!Number.isFinite(body.members) || body.members < 2 || body.members > 500))
      throw new Error('成员数写 2 到 500 之间')
    const row = {
      id: uid('C'),
      name: body.name.trim(),
      type: body.type ?? 'group',
      members: body.members ?? 0,
      messages: 0,
      owner: '张启明',
      last: '刚刚',
      status: 'active',
    }
    store.conversations.unshift(row as unknown as (typeof store.conversations)[number])
    return row
  },

  /* ---------- 用户 ---------- */
  async userList() {
    await wait()
    return out(store.users)
  },

  async userSave(body: Record<string, unknown> & { id?: string }) {
    await wait()
    const id = body.id as string | undefined
    if (id) {
      const u = find(store.users, id)
      if (!u) throw new Error('用户不存在')
      Object.assign(u, body)
      return u
    }
    const row = { ...body, id: uid('U'), status: body.status ?? 'pending', joined: body.joined ?? '2026-11-22' }
    store.users.unshift(row as unknown as (typeof store.users)[number])
    return row
  },

  async userSetStatus(id: string, status: string) {
    await wait(120)
    const u = find(store.users, id)
    if (!u) throw new Error('用户不存在')
    u.status = status
    return true
  },

  async userResetPwd(id: string) {
    await wait(200)
    const u = find(store.users, id)
    if (!u) throw new Error('用户不存在')
    return { expireHours: 24 }
  },

  /* ---------- DING ---------- */
  async dingList() {
    await wait()
    return out(store.dings)
  },

  async dingNudge(id: string) {
    await wait(120)
    const d = find(store.dings, id)
    if (!d) throw new Error('DING 不存在')
    if (d.status === 'revoked') throw new Error('该条已撤回，不能再催办')
    d.nudges += 1
    return { nudgeCount: d.nudges }
  },

  async dingRevoke(id: string) {
    await wait(120)
    const d = find(store.dings, id)
    if (!d) throw new Error('DING 不存在')
    d.status = 'revoked'
    return true
  },

  async dingCreate(body: Record<string, unknown>) {
    await wait(200)
    if (!(body.title as string)?.trim()) throw new Error('事项不能为空')
    const row = {
      id: uid('D'),
      level: 'P2',
      channel: '应用内',
      status: 'pending',
      sentAt: '刚刚',
      confirmed: 0,
      escalate: '30 分钟未确认 → 部门负责人',
      nudges: 0,
      ...body,
    }
    store.dings.unshift(row as unknown as (typeof store.dings)[number])
    return row
  },

  /* ---------- 群组 ---------- */
  async groupList() {
    await wait()
    return out(store.groups)
  },

  async groupAnnounce(body: { groupId: string; title: string; content?: string }) {
    await wait(200)
    const g = find(store.groups, body.groupId)
    if (!g) throw new Error('群组不存在')
    if (!body.title?.trim()) throw new Error('公告标题不能为空')
    if (!body.content?.trim()) throw new Error('公告内容不能为空')
    g.announcements = (g.announcements ?? 0) + 1
    return { notified: g.members }
  },

  async groupCreate(body: Record<string, unknown>) {
    await wait(200)
    if (!(body.name as string)?.trim()) throw new Error('群名称不能为空')
    const row = {
      id: uid('G'),
      members: 1,
      type: 'dept',
      announcements: 0,
      policy: '未禁言',
      bots: 0,
      createdAt: '2026-11-22',
      desc: '',
      ...body,
    }
    store.groups.unshift(row as unknown as (typeof store.groups)[number])
    return row
  },

  async groupRemove(id: string) {
    await wait(200)
    const i = store.groups.findIndex((g) => g.id === id)
    if (i < 0) throw new Error('群组不存在')
    store.groups.splice(i, 1)
    return true
  },

  /* ---------- 云盘 ---------- */
  async fileList() {
    await wait()
    return out(store.files)
  },

  async fileRemove(id: string) {
    await wait(160)
    const f = find(store.files, id)
    if (!f) throw new Error('文件不存在')
    f.status = 'deleted'
    return true
  },

  async fileShare(id: string) {
    await wait(120)
    const f = find(store.files, id)
    if (!f) throw new Error('文件不存在')
    const d = new Date(Date.now() + 7 * 864e5)
    const pad = (n: number) => String(n).padStart(2, '0')
    const expireAt = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
    return { url: `https://xfim.example.com/s/${id}`, expireAt }
  },

  async fileCleanExpired() {
    await wait(260)
    const expired = store.files.filter((f) => f.status === 'expired')
    expired.forEach((f) => (f.status = 'deleted'))
    return { cleaned: expired.length }
  },

  /* ---------- 邮件 ---------- */
  async mailList() {
    await wait()
    return out(store.mails)
  },

  async mailResend(id: string) {
    await wait(200)
    const m = find(store.mails, id)
    if (!m) throw new Error('邮件不存在')
    m.status = 'delivered'
    return true
  },

  /* ---------- 角色 ---------- */
  async roleList() {
    await wait()
    return { roles: out(store.roles), groups: permGroups }
  },

  async roleSetStatus(id: string, status: string) {
    await wait(120)
    const r = find(store.roles, id)
    if (!r) throw new Error('角色不存在')
    r.status = status
    return true
  },

  async roleCreate(body: Record<string, unknown>) {
    await wait(200)
    if (!(body.name as string)?.trim()) throw new Error('角色名称不能为空')
    const row = {
      id: uid('R'),
      members: 0,
      perms: 0,
      status: 'on',
      builtin: false,
      at: '2026-11-22 10:00',
      by: '张启明',
      note: '',
      ...body,
    }
    store.roles.unshift(row as unknown as (typeof store.roles)[number])
    return row
  },

  /* ---------- 在线用户 ---------- */
  async onlineList() {
    await wait()
    return out(store.online)
  },

  async onlineKick(tokenId: string) {
    await wait(160)
    const i = store.online.findIndex((o) => o.id === tokenId)
    if (i < 0) throw new Error('该会话已下线')
    store.online.splice(i, 1)
    return true
  },

  async onlineKickAll() {
    await wait(220)
    const n = store.online.length
    store.online = []
    return { kicked: n }
  },

  /* ---------- 日志 ---------- */
  async logList() {
    await wait()
    return out(store.logs)
  },

  /* ---------- 组织 ---------- */
  async orgTree() {
    await wait()
    return JSON.parse(JSON.stringify(store.depts))
  },

  async deptCreate(body: { parentId: string; name: string; head?: string }) {
    await wait()
    const name = body.name.trim()
    if (!name) throw new Error('请填写部门名称')
    if (name.length > 20) throw new Error('部门名称不超过 20 个字')
    const parent = findDept(body.parentId)
    if (!parent) throw new Error('上级部门不存在')
    if ((parent.children ?? []).some((c) => c.name === name)) throw new Error(`「${parent.name}」下已有同名部门`)
    parent.children = [...(parent.children ?? []), { id: uid('D'), name, head: body.head?.trim() || '待指定', staff: 0 }]
    return JSON.parse(JSON.stringify(store.depts))
  },

  async deptUpdate(body: { id: string; name?: string; head?: string }) {
    await wait()
    const hit = findDeptPath(store.depts, body.id)
    if (!hit) throw new Error('部门不存在')
    const { node, parent, path } = hit
    const name = body.name?.trim() ?? node.name
    if (!name) throw new Error('请填写部门名称')
    if (name.length > 20) throw new Error('部门名称不超过 20 个字')
    if (parent && (parent.children ?? []).some((c) => c.id !== node.id && c.name === name)) {
      throw new Error(`「${parent.name}」下已有同名部门`)
    }
    /* 改名要顺带改用户身上的部门文本，否则用户管理页按部门筛不到人 */
    const renaming = name !== node.name && path.length > 1
    const oldPath = path.join(' / ')
    node.name = name
    if (renaming) {
      const newPath = [...path.slice(0, -1), name].join(' / ')
      store.users.forEach((u) => {
        if (u.dept.startsWith(oldPath)) u.dept = newPath + u.dept.slice(oldPath.length)
      })
    }
    node.head = body.head?.trim() || node.head
    return JSON.parse(JSON.stringify(store.depts))
  },

  async deptRemove(id: string) {
    await wait()
    const root = store.depts[0]
    if (root && root.id === id) throw new Error('根部门不能删除')
    const hit = findDeptPath(store.depts, id)
    if (!hit) throw new Error('部门不存在')
    const { node, parent } = hit
    if (node.children?.length) throw new Error(`「${node.name}」下还有 ${node.children.length} 个下级部门，先删下级`)
    const holders = store.users.filter((u) => u.dept.split(' / ').pop() === node.name)
    if (holders.length) throw new Error(`「${node.name}」还有 ${holders.length} 名成员，先调岗再删除`)
    if (parent?.children) {
      const idx = parent.children.findIndex((c) => c.id === node.id)
      if (idx >= 0) parent.children.splice(idx, 1)
    }
    return JSON.parse(JSON.stringify(store.depts))
  },

  async dashboardOverview() {
    await wait(220)
    return overview
  },
}
