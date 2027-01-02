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
import type { ConfigSaveResult, LoginResult, MessageRow, SystemConfigData } from './types'
import { DEFAULT_SYSTEM_CONFIG } from './types'

const clone = <T>(rows: T[]): T[] => rows.map((r) => ({ ...(r as object) })) as T[]

/**
 * 默认走真实后端。mock 只服务 docs/demo 演示站与后端未就绪时的本地预览，不进默认运行路径。
 * 演示时可在 .env.local 写 VITE_USE_MOCK=true，界面顶部会出现常驻「演示数据」横幅。
 */
export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'false') === 'true'

const BASE_DELAY = 160
const wait = (ms = BASE_DELAY) => new Promise<void>((r) => setTimeout(r, ms))

/** 系统配置在 mock 里存一份内存态，保存后刷新页面仍在（仅当前标签页） */
let systemConfig: SystemConfigData = JSON.parse(JSON.stringify(DEFAULT_SYSTEM_CONFIG))

/* 演示模式的假配置集中在这里；真实基线 DEFAULT_SYSTEM_CONFIG 保持干净，不被污染 */
if (USE_MOCK) {
  systemConfig.notice = {
    title: '11 月版本升级维护通知',
    content: '11 月 28 日 22:00–24:00 进行消息存储升级，期间客户端可正常收发，管理后台只读。',
    scope: 'all',
    active: true,
    publishAt: '',
  }
  systemConfig.meta = { updatedBy: '张启明', updatedAt: '2026-11-22 10:24', version: 'v2.7' }
  systemConfig.ai.apiKey = 'sk-••••••••3f9a'
}

function stamp(): string {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

function bumpVersion(v: string): string {
  const m = v.match(/(\d+)\.(\d+)/)
  return m ? `v${m[1]}.${Number(m[2]) + 1}` : 'v1.0'
}

/** 组织成员。mock 里按部门 id 稳定生成一份，缓存进 store，岗位与负责人的改动都落在这份缓存上 */
export type DeptStaff = { id: string; name: string; post: string; phone: string; at: string; state: string }

const STAFF_NAMES = ['李雯', '何雨', '王琳', '孙皓', '赵敏', '林深', '郭启', '周扬', '陈曦', '郑霖', '夏野', '苏禾', '程亦', '唐棠']

/** 部门名关键词 → 岗位序列，越靠前越先命中；「门店」放在「运营」前面，免得被运营抢走 */
const STAFF_POSTS: Record<string, string[]> = {
  架构: ['技术专家', '架构师', '资深工程师'],
  平台: ['工程师', '高级工程师', '技术专家', 'IM 后端工程师'],
  移动: ['工程师', '高级工程师', 'Flutter 工程师'],
  质量: ['测试工程师', '自动化工程师', '质量主管'],
  运维: ['运维工程师', 'SRE', '值班主管'],
  技术: ['高级工程师', '工程师', '资深工程师', '技术专家'],
  产品: ['产品经理', '高级产品经理', '产品专家'],
  设计: ['设计师', '高级设计师', '交互设计师'],
  用研: ['用户研究员', '体验分析师'],
  门店: ['门店运营', '区域主管', '督导'],
  客服: ['客服专员', '客服主管'],
  内容: ['内容运营', '编辑'],
  实施: ['实施顾问', '实施主管'],
  培训: ['培训讲师', '培训主管'],
  人力: ['HRBP', '招聘专员', '行政专员'],
  财务: ['会计', '财务主管'],
  法务: ['法务专员', '合规经理'],
  运营: ['运营专员', '高级运营', '数据运营'],
}

const postsOfDept = (dept: DeptNode): string[] => {
  const key = Object.keys(STAFF_POSTS).find((k) => dept.name.includes(k))
  return key ? STAFF_POSTS[key] : ['专员']
}

const fnv = (s: string) => {
  let h = 0x811c9dc5
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i)
    h = Math.imul(h, 0x01000193)
  }
  return Math.abs(h)
}

function makeStaff(dept: DeptNode): DeptStaff[] {
  /* 新建部门还没有人，成员表就该是空的 */
  if (!dept.staff) return []
  const h = fnv(dept.id)
  const posts = postsOfDept(dept)
  const total = Math.min(12, Math.max(5, Math.round(dept.staff / 14)))
  const pool = STAFF_NAMES.filter((n) => n !== dept.head)
  const list: DeptStaff[] = [
    {
      id: `XF${1000 + (h % 8000)}`,
      name: dept.head,
      post: '部门负责人',
      phone: `139****${String(1000 + (h % 9000)).slice(-4)}`,
      at: '2021-04-12',
      state: '在职',
    },
  ]
  for (let i = 1; i < total; i++) {
    list.push({
      id: `XF${1000 + ((h + i * 137) % 8000)}`,
      name: pool[(h + i * 3) % pool.length],
      post: posts[(i - 1) % posts.length],
      phone: `138****${String(1000 + ((h + i * 41) % 9000)).slice(-4)}`,
      at: `202${(h + i) % 4}-0${1 + ((h + i) % 9)}-1${(h + i) % 9}`,
      state: i === total - 1 ? '试用' : '在职',
    })
  }
  const uniq = new Map<string, DeptStaff>()
  list.forEach((m) => uniq.set(m.name, m))
  return [...uniq.values()]
}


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
  /** 部门成员缓存：按部门 id 存，岗位与负责人改动落在这里 */
  deptStaff: {} as Record<string, DeptStaff[]>,
  /** 群成员缓存：按群 id 存，成员增删落在这里 */
  groupStaff: {} as Record<string, GroupMem[]>,
  /** 当前登录的人：登录时按账号对到通讯录里的某一条，上传等操作记在谁名下靠它 */
  me: users[0] as { id: string; name: string },
}

const uid = (p: string) => `${p}-${Date.now().toString(36).slice(-5)}`

/** 列表返回副本，页面改动不会污染 store */
const out = <T>(rows: T[]): T[] => clone(rows)
const find = <T extends { id: string }>(rows: T[], id: string) => rows.find((r) => r.id === id)

/** 库里用户的手机号是脱敏的（138****2201），导入去重要按「前 3 后 4」比对 */
function phoneLike(masked: string, phone: string): boolean {
  if (!masked || masked === '—') return false
  if (!masked.includes('*')) return masked === phone
  const [pre, post] = masked.split('****')
  return phone.startsWith(pre) && phone.endsWith(post)
}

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

/** 群成员：库里按群缓存，成员增删都改这份 */
export type GroupMem = { id: string; name: string; dept: string; role: string; at: string }

const GROUP_MEM_POOL: GroupMem[] = [
  { id: 'U10242', name: '李雯', dept: '产品与设计', role: '成员', at: '2025-03-12' },
  { id: 'U10318', name: '王琳', dept: '职能中心', role: '成员', at: '2025-04-02' },
  { id: 'U10407', name: '陈亦然', dept: '技术中心', role: '成员', at: '2025-04-18' },
  { id: 'U10536', name: '孙皓', dept: '技术中心', role: '成员', at: '2025-05-06' },
  { id: 'U10611', name: '周瑾', dept: '职能中心', role: '成员', at: '2025-05-21' },
  { id: 'U10729', name: '何雨', dept: '运营中心', role: '成员', at: '2025-06-09' },
  { id: 'U10834', name: '郭启', dept: '技术中心', role: '成员', at: '2025-06-25' },
  { id: 'U10902', name: '林致远', dept: '技术中心', role: '成员', at: '2025-07-14' },
  { id: 'U11015', name: '赵敏', dept: '产品与设计', role: '成员', at: '2025-08-01' },
  { id: 'U11127', name: '吴忧', dept: '交付中心', role: '成员', at: '2025-08-19' },
  { id: 'U11203', name: '郑凯', dept: '运营中心', role: '成员', at: '2025-09-02' },
  { id: 'U11349', name: '钱多多', dept: '产品与设计', role: '成员', at: '2025-09-23' },
]

/** 群成员示例：群主 + 至多 11 个成员，够说明结构，不是全量 */
function makeGroupMembers(g: { id: string; owner: string; members: number; createdAt?: string }): GroupMem[] {
  const head: GroupMem = {
    id: `U${g.id.slice(-5)}`,
    name: g.owner,
    dept:
      GROUP_MEM_POOL.find((m) => m.name === g.owner)?.dept ??
      store.users.find((u) => u.name === g.owner)?.dept ??
      (/系统|值班|机器人|秘书|中心/.test(g.owner) ? '系统账号' : '产品与设计'),
    role: '群主',
    at: g.createdAt || '2025-01-08',
  }
  const n = Math.max(0, Math.min((g.members ?? 1) - 1, 11))
  const seed = Number(g.id.slice(-1)) || 0
  const rest: GroupMem[] = Array.from({ length: n }, (_, i) => ({
    ...GROUP_MEM_POOL[(seed + i) % GROUP_MEM_POOL.length],
    role: i === 0 ? '管理员' : '成员',
  }))
  const uniq = new Map<string, GroupMem>()
  ;[head, ...rest].forEach((m) => {
    if (!uniq.has(m.name)) uniq.set(m.name, m)
  })
  return [...uniq.values()]
}


/** 某群的成员：首次访问时生成并缓存 */
function groupMemOf(g: { id: string; owner: string; members: number; createdAt?: string }): GroupMem[] {
  const cur = store.groupStaff[g.id]
  if (cur) return cur
  store.groupStaff[g.id] = makeGroupMembers(g)
  return store.groupStaff[g.id]
}

/** 某部门的成员：首次访问时生成并缓存，之后岗位改动都读这份 */
function staffOf(dept: DeptNode): DeptStaff[] {
  const cur = store.deptStaff[dept.id]
  if (cur) return cur
  store.deptStaff[dept.id] = makeStaff(dept)
  return store.deptStaff[dept.id]
}

const mockApiRaw = {
  async login(body: { username: string; password: string }): Promise<LoginResult> {
    await wait(320)
    if (!body.username.trim()) throw new Error('请输入账号')
    if (body.password.length < 6) throw new Error('密码至少 6 位')
    // 账号能对上通讯录里的姓名或工号就认这个人，对不上按超级管理员处理
    const name = body.username.trim()
    const hit = store.users.find((u) => u.name === name || u.id === name)
    store.me = hit || store.users[0]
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

  /** 批量导入：手机号按「前 3 后 4」与现有脱敏号码比对，重复的跳过而不是整批失败 */
  async userImport(rows: { name: string; dept: string; role: string; phone: string }[]) {
    await wait(240)
    if (!rows.length) throw new Error('没有可导入的数据')
    const skipped: { phone: string; reason: string }[] = []
    let added = 0
    const today = new Date().toISOString().slice(0, 10)
    rows.forEach((r) => {
      if (store.users.some((u) => phoneLike(u.phone, r.phone))) {
        skipped.push({ phone: r.phone, reason: '手机号已存在' })
        return
      }
      store.users.unshift({
        id: uid('U'),
        name: r.name,
        dept: r.dept,
        role: r.role,
        phone: r.phone,
        status: 'pending',
        joined: today,
      } as unknown as (typeof store.users)[number])
      added++
    })
    return { added, skipped: skipped.length, reasons: skipped.map((s) => s.reason) }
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
    delete store.groupStaff[id]
    return true
  },

  async groupMembers(id: string) {
    await wait()
    const g = find(store.groups, id)
    if (!g) throw new Error('群组不存在')
    return { total: g.members, members: clone(groupMemOf(g)) }
  },

  async groupMemberAdd(body: { groupId: string; userIds: string[] }) {
    await wait(180)
    const g = find(store.groups, body.groupId)
    if (!g) throw new Error('群组不存在')
    if (!body.userIds?.length) throw new Error('没有选择成员')
    const list = groupMemOf(g)
    body.userIds.forEach((id) => {
      const u = find(store.users, id)
      if (!u) throw new Error('用户不存在')
      if (list.some((m) => m.name === u.name)) return
      list.push({ id: u.id, name: u.name, dept: u.dept, role: '成员', at: new Date().toISOString().slice(0, 10) })
      g.members += 1
    })
    return { total: g.members, members: clone(list) }
  },

  async groupMemberRemove(body: { groupId: string; userIds: string[] }) {
    await wait(180)
    const g = find(store.groups, body.groupId)
    if (!g) throw new Error('群组不存在')
    if (!body.userIds?.length) throw new Error('没有选择成员')
    const list = groupMemOf(g)
    body.userIds.forEach((id) => {
      const idx = list.findIndex((m) => m.id === id)
      if (idx < 0) return
      if (list[idx].role === '群主') throw new Error('群主不能移出，先转让群主')
      list.splice(idx, 1)
      g.members = Math.max(1, g.members - 1)
    })
    return { total: g.members, members: clone(list) }
  },

  /* ---------- 云盘 ---------- */
  async fileUpload(input: { name: string; size: number; where: string; groupId?: string }) {
    await wait(320)
    const name = (input.name || '').trim()
    if (!name) throw new Error('没选到文件')
    if (!input.size) throw new Error('空文件传不了')
    if (input.size > 200 * 1024 * 1024) throw new Error('单文件不能超过 200 MB')

    const ext = (name.split('.').pop() || '').toLowerCase()
    const type = ['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'pdf', 'md', 'txt'].includes(ext)
      ? 'doc'
      : ['png', 'jpg', 'jpeg', 'gif', 'webp', 'svg'].includes(ext)
        ? 'img'
        : ['mp4', 'mov', 'avi', 'mkv'].includes(ext)
          ? 'video'
          : ['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)
            ? 'zip'
            : 'other'

    const g = input.where === 'group' ? store.groups.find((x) => x.id === input.groupId) : null
    if (input.where === 'group' && !g) throw new Error('先选一个群')

    const d = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const prefix = `F-${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}-`
    const seq = store.files
      .filter((f) => f.id.startsWith(prefix))
      .reduce((m, f) => Math.max(m, Number(f.id.slice(prefix.length)) || 0), 0)
    const size = input.size >= 1024 * 1024 ? `${(input.size / 1024 / 1024).toFixed(1)} MB` : `${Math.max(1, Math.round(input.size / 1024))} KB`
    const md5 = Math.random().toString(16).slice(2, 10).padEnd(8, '0') + Math.random().toString(16).slice(2, 10).padEnd(8, '0')

    const row = {
      id: `${prefix}${String(seq + 1).padStart(3, '0')}`,
      name,
      where: g ? `群 · ${g.name}` : '个人空间',
      by: store.me.name,
      size,
      type,
      at: `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`,
      status: 'normal',
      path: g ? `/groups/${g.id}/files/` : `/user/${store.me.id}/files/`,
      md5,
    }
    store.files.unshift(row)
    return row
  },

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

  async fileDownload(id: string) {
    await wait(220)
    const f = find(store.files, id)
    if (!f) throw new Error('文件不存在')
    if (f.status === 'deleted') throw new Error('文件已删除，不能下载')
    if (f.status === 'expired') throw new Error('文件已过期，先清理或恢复')
    const text =
      `itxinfei-im 云盘演示文件\n` +
      `文件名：${f.name}\n` +
      `文件 ID：${f.id}\n` +
      `大小：${f.size}\n` +
      `所属：${f.where}\n` +
      `上传人：${f.by}（${f.at}）\n\n` +
      `mock 阶段没有真实文件内容，这里放的是一段说明文本，用来验证下载动作与文件名。\n` +
      `默认（VITE_USE_MOCK=false）这个请求会走 /im/cloudDrive/{id}/download 拿真实二进制。\n`
    return new Blob([text], { type: 'text/plain;charset=utf-8' })
  },

  async fileShare(id: string) {
    await wait(120)
    const f = find(store.files, id)
    if (!f) throw new Error('文件不存在')
    const d = new Date(Date.now() + 7 * 864e5)
    const pad = (n: number) => String(n).padStart(2, '0')
    const expireAt = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
    return { url: `https://itxinfei-im.example.com/s/${id}`, expireAt }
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
    const prevHead = node.head
    node.head = body.head?.trim() || node.head
    /* 负责人换了就让成员表重建，否则列表里会同时出现两个「部门负责人」 */
    if (node.head !== prevHead) delete store.deptStaff[node.id]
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
    delete store.deptStaff[node.id]
    return JSON.parse(JSON.stringify(store.depts))
  },

  async orgStaff(id: string) {
    await wait()
    const dept = findDept(id)
    if (!dept) throw new Error('部门不存在')
    return clone(staffOf(dept))
  },

  async deptMemberPost(body: { deptId: string; memberId: string; post: string }) {
    await wait()
    const dept = findDept(body.deptId)
    if (!dept) throw new Error('部门不存在')
    const post = body.post.trim()
    if (!post) throw new Error('请填写岗位名称')
    if (post.length > 20) throw new Error('岗位名称不超过 20 个字')
    const staff = staffOf(dept)
    const mem = staff.find((s) => s.id === body.memberId)
    if (!mem) throw new Error('成员不在该部门')
    if (mem.post === '部门负责人') throw new Error('部门负责人不能直接改岗位，先换负责人')
    mem.post = post
    return { tree: JSON.parse(JSON.stringify(store.depts)), staff: clone(staff) }
  },

  async deptLeader(body: { deptId: string; memberId: string }) {
    await wait()
    const dept = findDept(body.deptId)
    if (!dept) throw new Error('部门不存在')
    const staff = staffOf(dept)
    const mem = staff.find((s) => s.id === body.memberId)
    if (!mem) throw new Error('成员不在该部门')
    const prevHead = dept.head
    if (prevHead !== mem.name) {
      const old = staff.find((s) => s.name === prevHead)
      if (old) old.post = postsOfDept(dept)[0]
      dept.head = mem.name
      mem.post = '部门负责人'
    }
    return { tree: JSON.parse(JSON.stringify(store.depts)), staff: clone(staff), prevHead }
  },

  async systemConfig(): Promise<SystemConfigData> {
    await wait(220)
    return JSON.parse(JSON.stringify(systemConfig)) as SystemConfigData
  },

  async saveSystemConfig(cfg: SystemConfigData): Promise<ConfigSaveResult> {
    await wait(260)
    const next = JSON.parse(JSON.stringify(cfg)) as SystemConfigData
    next.meta = { updatedBy: '张启明', updatedAt: stamp(), version: bumpVersion(systemConfig.meta.version) }
    systemConfig = next
    return {
      saved: ['安全策略', '文件与存储', '消息', '群组', '功能开关', 'AI 助手', '系统公告'],
      skipped: [],
    }
  },

  async dashboardOverview() {
    await wait(220)
    return overview
  },
}

/* ---------------- 故障注入（仅开发环境生效） -------------
   验错误态用的开关：`localStorage.itxinfei_fail = 'all'` 或写具体方法名
   （如 `'userList,mailList'`），地址栏也认 `?itxinfei_fail=all`。
   命中的 mock 方法直接抛「接口异常」，页面必须给出错误态 + 重试，不许白屏。
   生产构建里 faultList() 恒为空，这段代码等于不存在。 */
function faultList(): string[] {
  if (!import.meta.env.DEV) return []
  const spec = new URLSearchParams(location.search).get('itxinfei_fail') ?? localStorage.getItem('itxinfei_fail') ?? ''
  return spec
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

/* 数据量注入（仅 DEV）：`localStorage.itxinfei_rows = 200` 就把列表类返回值撑到 200 条，
   用来验「超多数据」下表头吸顶、横向滚动、分页器页码折叠。
   克隆出来的行 id 加后缀，避免 Vue 的 key 重复；非数组或没有 id 的返回值原样放过。 */
function rowTarget(): number {
  if (!import.meta.env.DEV) return 0
  return Number(localStorage.getItem('itxinfei_rows') ?? 0) || 0
}

/** 只有「列表」类接口能被撑大；组织树（orgTree）被撑大只会长出重复的根部门 */
const INFLATABLE = /(List$|orgStaff)$/

function inflate(value: unknown, target: number): unknown {
  if (!target || !Array.isArray(value) || value.length === 0) return value
  const base = value as Array<Record<string, unknown>>
  if (typeof base[0]?.id !== 'string') return value
  const out: Array<Record<string, unknown>> = [...base]
  for (let i = 1; out.length < target; i++) {
    const src = base[i % base.length]
    out.push({ ...src, id: `${src.id}-${i}` })
  }
  return out.slice(0, target)
}

export const mockApi = new Proxy(mockApiRaw, {
  get(target, prop, receiver) {
    const fn = Reflect.get(target, prop, receiver)
    if (typeof fn !== 'function') return fn
    const name = String(prop)
    return async (...args: unknown[]) => {
      const list = faultList()
      if (list.includes('all') || list.includes(name)) {
        await wait(140)
        throw new Error(`接口异常（mock 注入故障：${name}）`)
      }
      // mock 方法都是 async，必须等落地后再看是不是数组，直接 Array.isArray(Promise) 恒为假
      const res = await (fn as (...a: unknown[]) => unknown).apply(target, args)
      const rows = INFLATABLE.test(name) ? rowTarget() : 0
      return rows ? inflate(res, rows) : res
    }
  },
})
