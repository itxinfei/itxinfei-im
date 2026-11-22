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
 * mock 只模拟「后端会返回什么」，改数据请由页面本地改。
 * 这里不写库，免得刷新后数据被污染、回归脚本结果不稳定。
 */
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

  async messageList(): Promise<MessageRow[]> {
    await wait()
    return messages.map((m) => ({ ...m })) as MessageRow[]
  },

  async markMessageRisk(): Promise<boolean> {
    await wait(120)
    return true
  },

  async conversationList() {
    await wait()
    return clone(conversations)
  },

  async userList() {
    await wait()
    return clone(users)
  },

  async dingList() {
    await wait()
    return clone(dings).map((d) => ({ ...d, nudges: 0 }))
  },

  async groupList() {
    await wait()
    return clone(groups)
  },

  async fileList() {
    await wait()
    return clone(files)
  },

  async mailList() {
    await wait()
    return clone(mails)
  },

  async roleList() {
    await wait()
    return { roles: clone(roles), groups: permGroups }
  },

  async onlineList() {
    await wait()
    return clone(onlineUsers)
  },

  async logList() {
    await wait()
    return clone(logs)
  },

  async orgTree() {
    await wait()
    return JSON.parse(JSON.stringify(deptTree))
  },

  async dashboardOverview() {
    await wait(220)
    return overview
  },
}
