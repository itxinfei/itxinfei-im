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

const KEY = 'itxinfei-theme-mode'

/** 旧版本只有「深色模式」一个布尔开关，读写的是 '1' / '0' */
const LEGACY_KEY = 'itxinfei-theme-dark'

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

/**
 * 各端 uni storage 的返回形态不统一：H5 是明文，App / 小程序可能给带引号的字符串
 * 甚至 {"type":"string","data":"dark"} 这种包装，布尔值也可能原样回来。
 * 统一剥成裸值再比较，否则一旦哪端包装了就会被当成「没存过」，用户的选择每
 * 次冷启动都被静默重置回跟随系统。
 */
function unwrap(v: any): any {
  if (typeof v !== 'string') return v
  const s = v.trim()
  if (s === '') return ''
  if (s[0] === '{' || s[0] === '"') {
    try {
      const parsed = JSON.parse(s)
      if (typeof parsed === 'string') return parsed
      if (parsed && typeof parsed === 'object' && 'data' in parsed) return (parsed as any).data
    } catch {
      /* 不是 JSON 就按普通字符串处理 */
    }
  }
  return s
}

/**
 * 旧键迁移：老用户手动开/关过深色，升级后要原样延续，不能被「跟随系统」吞掉。
 * 迁移完立刻删旧键，只留一个真相来源；旧值不是 1/0 的当脏数据清掉，不猜意图。
 */
function migrateLegacy(): ThemeMode | null {
  let raw: any = ''
  try {
    raw = unwrap(uni.getStorageSync(LEGACY_KEY))
  } catch {
    return null
  }

  const flag =
    raw === '1' || raw === 1 || raw === true
      ? '1'
      : raw === '0' || raw === 0 || raw === false
        ? '0'
        : ''

  if (!flag) {
    if (raw !== '' && raw !== null && raw !== undefined) {
      try {
        uni.removeStorageSync(LEGACY_KEY)
      } catch {
        /* 清不掉也不影响，反正新代码只认新键 */
      }
    }
    return null
  }

  const next: ThemeMode = flag === '1' ? 'dark' : 'light'
  try {
    uni.setStorageSync(KEY, next)
  } catch {
    /* 写不进去就不删旧键，保住用户原来的选择 */
    return next
  }
  try {
    uni.removeStorageSync(LEGACY_KEY)
  } catch {
    /* 旧键残留无害：新键一旦有效就不再读旧键 */
  }
  return next
}

let savedMode: any = ''
try {
  savedMode = unwrap(uni.getStorageSync(KEY))
} catch {
  savedMode = ''
}

if (savedMode === 'light' || savedMode === 'dark' || savedMode === 'system') {
  mode.value = savedMode
} else {
  const migrated = migrateLegacy()
  if (migrated) mode.value = migrated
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
