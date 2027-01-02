/**
 * 当前登录用户。真实模式初值为空，登录/启动后由 /getInfo 填充；失败就空着，不拿演示身份冒充。
 * 页面读 me，不读 @/mock 的 ME 常量。
 */
import { reactive } from 'vue'
import { ME } from '@/mock'
import { authApi, USE_MOCK } from '@/api'

const EMPTY_ME = { name: '', dept: '', title: '', account: '', vip: '', avatar: '' }

/** 演示模式才预置本地身份，避免 mock 姓名在真实模式下被当成登录人 */
export const me = reactive(USE_MOCK ? { ...ME } : { ...EMPTY_ME })

export async function loadMe() {
  try {
    const p = await authApi.profile()
    me.name = p.nickname || me.name
    me.dept = p.dept || me.dept
    me.title = p.title || me.title
    me.account = p.email || me.account
    me.avatar = p.avatar || me.avatar
  } catch {
    /* 未登录或离线：保持空身份，不回落到演示数据 */
  }
}
