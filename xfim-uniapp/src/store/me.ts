/**
 * 当前登录用户。种子是本地身份，登录/启动后由 /getInfo 覆盖。
 * 页面读 me，不读 @/mock 的 ME 常量。
 */
import { reactive } from 'vue'
import { ME } from '@/mock'
import { authApi } from '@/api'

export const me = reactive({ ...ME })

export async function loadMe() {
  try {
    const p = await authApi.profile()
    me.name = p.nickname || me.name
    me.dept = p.dept || me.dept
    me.title = p.title || me.title
    me.account = p.email || me.account
    me.avatar = p.avatar || me.avatar
  } catch {
    /* 未登录或离线时保留种子身份 */
  }
}
