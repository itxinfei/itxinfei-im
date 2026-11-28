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
    /** 当前选中态：无照片时实心品牌蓝；有照片时只加品牌描边 */
    selected?: boolean
    /** 个人头像图；没有时回退首字 */
    src?: string
    /** 群头像拼图：传 2–4 个成员头像，按 2×2 铺满方形 */
    faces?: string[]
    /** 系统账号用固定图标，不再拿首字凑头像 */
    icon?: 'bell' | 'heart'
  }>(),
  { size: 'md', square: false, online: false, ring: false, selected: false },
)

const mosaic = computed(() => props.square && Boolean(props.faces?.length))
const hasPhoto = computed(() => Boolean(props.src) || mosaic.value)
const selectedSolid = computed(() => props.selected && !hasPhoto.value && !props.icon)

const bg = computed(() => {
  if (props.icon) return 'var(--dt-brand-light)'
  if (selectedSolid.value) return 'var(--dt-brand)'
  if (props.color) return props.color
  // 群/组织保留品牌浅底，个人头像统一中性灰：身份靠照片/首字区分，不再用 8 色筹码抢焦点
  if (props.square) return 'var(--dt-brand-light)'
  return 'var(--dt-bg-hover)'
})

const fg = computed(() => {
  if (props.icon) return 'var(--dt-brand)'
  if (selectedSolid.value) return 'var(--dt-text-inverse)'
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
    :class="{ square, ring, selected, 'has-photo': hasPhoto, mosaic }"
    :style="{ width: sizePx, height: sizePx, background: bg, color: fg, fontSize }"
    :title="name"
  >
    <span v-if="mosaic" class="d-avatar__faces" aria-hidden="true">
      <img v-for="(face, i) in (faces ?? []).slice(0, 4)" :key="i" :src="face" alt="" />
    </span>
    <span v-else-if="icon" class="d-avatar__icon" aria-hidden="true">
      <svg v-if="icon === 'bell'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
        <path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
        <path d="M10 21a2 2 0 0 0 4 0" />
      </svg>
      <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
        <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z" />
      </svg>
    </span>
    <img v-else-if="src" class="d-avatar__photo" :src="src" :alt="name" />
    <span v-else class="d-avatar__txt">{{ initial }}</span>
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
.d-avatar.ring::after {
  content: '';
  position: absolute;
  inset: 0;
  border: 1px solid var(--dt-border);
  border-radius: inherit;
  pointer-events: none;
}

/* 选中态不涂掉真实头像：有照片/拼图时只描品牌色边框；没照片才退回实心蓝 + 白字 */
.d-avatar.selected.has-photo::after {
  border: 2px solid var(--dt-brand);
}

.d-avatar.selected:not(.has-photo)::after {
  border-color: var(--dt-brand-hover);
}

.d-avatar__photo,
.d-avatar__faces {
  width: 100%;
  height: 100%;
  border-radius: inherit;
}

.d-avatar__photo {
  display: block;
  object-fit: cover;
}

/* 系统账号：品牌蓝方块 + 白色线性图标，和真人头像、群拼图明确区分 */
.d-avatar__icon {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
}

.d-avatar__icon svg {
  width: 52%;
  height: 52%;
}

/* 钉钉式群头像：4 个成员头像铺 2×2，方形圆角裁切，不再用一个“产/技”字代替一个群 */
.d-avatar__faces {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-auto-rows: minmax(0, 1fr);
  gap: 1px;
  overflow: hidden;
  background: var(--dt-bg-card);
}

.d-avatar__faces img {
  display: block;
  width: 100%;
  height: 100%;
  min-width: 0;
  object-fit: cover;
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
