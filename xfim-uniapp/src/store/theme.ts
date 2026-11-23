/**
 * 主题：浅色 / 深色 / 跟随系统。
 * 暗色令牌在 global.scss 的 `.xf-app--dark` 块里，页面根节点用
 * `:class="{ 'xf-app--dark': isDark }"` 挂上去即全局生效。
 *
 * 跟随系统同时监听两条通道：H5 用 prefers-color-scheme，
 * App/小程序用 uni.onThemeChange（拿不到就退回开机时读一次）。
 */
import { computed, ref } from 'vue'

export type ThemeMode = 'light' | 'dark' | 'system'

const KEY = 'xf-theme-mode'

/** 用户选择，默认跟随系统 */
export const mode = ref<ThemeMode>('system')

/** 系统当前是否深色 */
const sysDark = ref(false)

function readSystem() {
  let dark = false

  let info: any = null
  try {
    info = uni.getSystemInfoSync()
  } catch {
    info = null
  }
  if (info) {
    if (typeof info.hostTheme === 'string' && info.hostTheme) dark = info.hostTheme === 'dark'
    else if (typeof info.theme === 'string') dark = info.theme === 'dark'
  }

  // H5 / 浏览器最准的是 matchMedia，覆盖上面读到的值
  if (typeof window !== 'undefined' && typeof window.matchMedia === 'function') {
    dark = window.matchMedia('(prefers-color-scheme: dark)').matches
  }

  sysDark.value = dark
}

try {
  const saved = uni.getStorageSync(KEY)
  if (saved === 'light' || saved === 'dark' || saved === 'system') mode.value = saved
} catch {
  /* 存储不可用时用默认值 */
}

readSystem()

if (typeof window !== 'undefined' && typeof window.matchMedia === 'function') {
  const mq = window.matchMedia('(prefers-color-scheme: dark)')
  const onChange = () => readSystem()
  if (typeof mq.addEventListener === 'function') mq.addEventListener('change', onChange)
  else if (typeof (mq as any).addListener === 'function') (mq as any).addListener(onChange)
}

try {
  uni.onThemeChange((res: any) => {
    if (res && typeof res.theme === 'string') sysDark.value = res.theme === 'dark'
    else readSystem()
  })
} catch {
  /* 端上不支持时仅靠启动时读一次 */
}

/** 当前是否应渲染暗色 */
export const isDark = computed(() =>
  mode.value === 'system' ? sysDark.value : mode.value === 'dark',
)

/** 是否正在跟随系统（此时手动开关应禁用） */
export const followSystem = computed(() => mode.value === 'system')

export function setMode(next: ThemeMode) {
  mode.value = next
  try {
    uni.setStorageSync(KEY, next)
  } catch {
    /* 存储不可用时仅当前会话生效 */
  }
}
