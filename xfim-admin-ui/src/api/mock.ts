import { messages } from '@/mock'
import type { LoginResult, MessageRow } from './types'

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
}
