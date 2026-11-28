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
    /** 浅色描边：让中性头像在白底上仍有边界 */
    ring?: boolean
    /** 当前选中态：实心品牌蓝 + 白字 */
    selected?: boolean
  }>(),
  { size: 'md', square: false, online: false, ring: false, selected: false },
)

const bg = computed(() => {
  if (props.selected) return 'var(--dt-brand)'
  if (props.color) return props.color
  // 群/组织保留品牌浅底，个人头像统一中性灰：身份靠首字区分，不再用 8 色筹码抢焦点
  if (props.square) return 'var(--dt-brand-light)'
  return 'var(--dt-bg-hover)'
})

const fg = computed(() => {
  if (props.selected) return 'var(--dt-text-inverse)'
  if (props.square && !props.color) return 'var(--dt-brand)'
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
    :class="{ square, ring, selected }"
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

/* 个人头像用中性灰底 + 深灰首字，群头像才是品牌浅底；
   会话列表里只留“选中蓝 / 未读红”，头像不再自成一套彩色体系。 */
.d-avatar.square {
  border-radius: var(--dt-radius-lg);
}

/* 内描边不占布局尺寸：中性头像在白底/浅灰底上不会糊成一团 */
.d-avatar.ring {
  box-shadow: inset 0 0 0 1px var(--dt-border);
}

.d-avatar.selected {
  box-shadow: inset 0 0 0 1px var(--dt-brand-hover);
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
