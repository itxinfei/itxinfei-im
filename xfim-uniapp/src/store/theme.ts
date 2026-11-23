/**
 * 主题状态。暗色令牌在 global.scss 的 `.xf-app--dark` 块里，
 * 页面根节点用 `:class="{ 'xf-app--dark': isDark }"` 挂上去即可全局生效。
 * 只做一件事：把用户选择持久化，冷启动时读回来。
 */
import { ref } from 'vue'

const KEY = 'xf-theme-dark'

export const isDark = ref(false)

try {
  isDark.value = uni.getStorageSync(KEY) === '1'
} catch {
  isDark.value = false
}

export function setDark(v: boolean) {
  isDark.value = v
  try {
    uni.setStorageSync(KEY, v ? '1' : '0')
  } catch {
    /* 存储不可用时仅当前会话生效 */
  }
}
