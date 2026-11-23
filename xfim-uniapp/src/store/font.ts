import { computed, ref } from 'vue'

/**
 * 字体大小：只改 :root 上的 --fs-scale，全站字号令牌（--fs-11 ~ --fs-20）都乘这个倍率。
 * 不做整页 transform / zoom —— 那会让 12px 间距一起变形，不符合尺寸规范。
 */
export type FontLevel = 'standard' | 'large' | 'xlarge'

const KEY = 'xf-font-size'
const RATIO: Record<FontLevel, number> = { standard: 1, large: 1.08, xlarge: 1.16 }
export const FONT_LEVELS: FontLevel[] = ['standard', 'large', 'xlarge']
export const FONT_LABEL: Record<FontLevel, string> = {
  standard: '标准',
  large: '大',
  xlarge: '特大',
}

/* 历史版本可能写进去的是 JSON 或带引号的字符串，读的时候一并剥掉 */
function unwrap(raw: unknown): string {
  if (typeof raw !== 'string') return ''
  let s = raw.trim()
  for (let i = 0; i < 3; i++) {
    if (/^["'].*["']$/.test(s)) s = s.slice(1, -1)
    else if (/^\{.*\}$/.test(s)) s = s.slice(1, -1)
    else break
  }
  return s.trim()
}

function read(): FontLevel {
  try {
    const v = unwrap(uni.getStorageSync(KEY))
    return (FONT_LEVELS as string[]).includes(v) ? (v as FontLevel) : 'standard'
  } catch {
    return 'standard'
  }
}

export const fontLevel = ref<FontLevel>(read())
export const fontLabel = computed(() => FONT_LABEL[fontLevel.value])

/** 把当前档位写到 :root，之后页面里所有 var(--fs-*) 自动跟着变 */
export function applyFontScale() {
  if (typeof document === 'undefined') return
  document.documentElement.style.setProperty('--fs-scale', String(RATIO[fontLevel.value]))
}

export function setFontLevel(l: FontLevel) {
  fontLevel.value = l
  try {
    uni.setStorageSync(KEY, l)
  } catch {
    // 存储失败不影响本次生效
  }
  applyFontScale()
}
