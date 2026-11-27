<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    name: string
    /** 尺寸：预设名或像素值 */
    size?: 'sm' | 'md' | 'lg' | 'chat' | 'xl' | number
    /** 群/组织用方形 */
    square?: boolean
    /** 覆盖自动配色 */
    color?: string
    /** 右下角在线点 */
    online?: boolean
  }>(),
  { size: 'md', square: false, online: false },
)

/** 8 色板：同名固定色，避免同列表五颜六色 */
const PALETTE = [
  'var(--dt-av-1)',
  'var(--dt-av-2)',
  'var(--dt-av-3)',
  'var(--dt-av-4)',
  'var(--dt-av-5)',
  'var(--dt-av-6)',
  'var(--dt-av-7)',
  'var(--dt-av-8)',
]

function hashColor(seed: string): string {
  let sum = 0
  for (let i = 0; i < seed.length; i++) sum += seed.charCodeAt(i) * (i + 1)
  return PALETTE[sum % PALETTE.length]
}

const bg = computed(() => {
  if (props.color) return props.color
  // 群/组织统一用品牌浅底，避免会话列表出现棕、橙、青等高饱和杂色
  if (props.square) return 'var(--dt-brand-light)'
  return hashColor(props.name)
})

const fg = computed(() => {
  if (props.square && !props.color) return 'var(--dt-brand)'
  // 个人头像底色保留身份色，但盖一层浅白，字改用正文色：既有区分，又不让整列头像抢焦点
  return 'var(--dt-text-regular)'
})

const initial = computed(() => {
  const trimmed = props.name.trim()
  const latin = /[a-zA-Z]/.exec(trimmed)
  if (latin) return latin[0].toUpperCase()
  return trimmed.charAt(0) || '?'
})

const sizePx = computed(() => {
  if (typeof props.size === 'number') return `${props.size}px`
  return {
    sm: 'var(--dt-avatar-sm)',
    md: 'var(--dt-avatar-md)',
    lg: 'var(--dt-avatar-lg)',
    chat: 'var(--dt-avatar-chat)',
    xl: 'var(--dt-avatar-xl)',
  }[props.size]
})

const fontSize = computed(() => {
  const n =
    typeof props.size === 'number'
      ? props.size
      : { sm: 24, md: 32, lg: 40, chat: 36, xl: 56 }[props.size]
  return `${Math.round(n * 0.42)}px`
})
</script>

<template>
  <span
    class="d-avatar"
    :class="{ square }"
    :style="{ width: sizePx, height: sizePx, background: bg, color: fg, fontSize }"
    :title="name"
  >
    <span class="d-avatar__txt">{{ initial }}</span>
    <span v-if="online" class="online-dot" aria-label="在线" />
  </span>
</template>

<style scoped>
.d-avatar {
  position: relative;
  display: inline-grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: var(--dt-radius-full);
  color: var(--dt-text-inverse);
  font-weight: var(--dt-fw-medium);
  line-height: 1;
  user-select: none;
}

/* 个人头像的饱和度压到 1/5：底色仍能对应身份，但不再像彩色筹码一样抢视线。
   群头像保持品牌浅底 + 品牌字，形状和颜色一起做“群/人”区分。 */
.d-avatar::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: var(--dt-bg-card);
  opacity: 0.84;
}

.d-avatar.square::before {
  content: none;
}

.d-avatar__txt {
  position: relative;
  z-index: 1;
}

.d-avatar.square {
  border-radius: var(--dt-radius-lg);
}

.online-dot {
  position: absolute;
  z-index: 2;
  right: -1px;
  bottom: -1px;
  width: 8px;
  height: 8px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-success);
  box-shadow: 0 0 0 1.5px var(--dt-bg-card);
}
</style>
