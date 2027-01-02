<script setup lang="ts">
import { computed } from 'vue'
import { USE_MOCK } from '@/api'
import { demoAvatar } from '@/mock/demoAvatars'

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

/* 演示头像只在 mock 模式出现；开关统一取接口层的 USE_MOCK，不在组件里再读 env */
const demo = computed(() => (USE_MOCK ? demoAvatar(props.name) : null))
const actualSrc = computed(() => props.src || demo.value?.src || '')
const actualFaces = computed(() => (props.faces?.length ? props.faces : demo.value?.faces) ?? [])
const actualIcon = computed(() => props.icon || demo.value?.icon)

const mosaic = computed(() => props.square && actualFaces.value.length > 0)
const hasPhoto = computed(() => Boolean(actualSrc.value) || mosaic.value)
const selectedSolid = computed(() => props.selected && !hasPhoto.value && !actualIcon.value)

const bg = computed(() => {
  if (actualIcon.value) return 'var(--dt-brand-light)'
  if (selectedSolid.value) return 'var(--dt-brand)'
  if (props.color) return props.color
  // 群/组织保留品牌浅底，个人头像统一中性灰：身份靠照片/首字区分，不再用 8 色筹码抢焦点
  if (props.square) return 'var(--dt-brand-light)'
  return 'var(--dt-bg-hover)'
})

const fg = computed(() => {
  if (actualIcon.value) return 'var(--dt-brand)'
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
      <img v-for="(face, i) in actualFaces.slice(0, 4)" :key="i" :src="face" alt="" />
    </span>
    <span v-else-if="actualIcon" class="d-avatar__icon" aria-hidden="true">
      <svg v-if="actualIcon === 'bell'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
        <path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
        <path d="M10 21a2 2 0 0 0 4 0" />
      </svg>
      <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
        <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z" />
      </svg>
    </span>
    <img v-else-if="actualSrc" class="d-avatar__photo" :src="actualSrc" :alt="name" />
    <span v-else-if="square" class="d-avatar__txt">{{ initial }}</span>
    <span v-else class="d-avatar__person" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
        <circle cx="12" cy="8" r="3.4" />
        <path d="M5 20c0-3.4 3.1-6 7-6s7 2.6 7 6" />
      </svg>
    </span>
    <span v-if="online" class="online-dot" aria-label="在线" />
  </span>
</template>

<style scoped>
.d-avatar {
  position: relative;
  display: inline-grid;
  place-items: center;
  flex-shrink: 0;
  /* 照片/群拼图必须被头像外框裁掉，不能靠图片自己的圆角兜底：
     外链头像比例不可控时，圆角外仍会露出原图边角 */
  overflow: hidden;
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
  max-width: 100%;
  max-height: 100%;
  border-radius: inherit;
}

.d-avatar__photo {
  display: block;
  object-fit: cover;
}

/* 系统账号：品牌浅底 + 品牌线性图标，和真人头像、群拼图明确区分，又不抢主色的焦点 */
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

/* 没有照片的个人：中性底 + 人像剪影，和钉钉默认头像一致；群无拼图才用首字 */
.d-avatar__person {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
}

.d-avatar__person svg {
  width: 52%;
  height: 52%;
}

.online-dot {
  position: absolute;
  z-index: 2;
  /* 收进 1px：外层 overflow:hidden 后，贴边点不能被裁成半个 */
  right: 1px;
  bottom: 1px;
  width: 8px;
  height: 8px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-success);
  box-shadow: 0 0 0 1.5px var(--dt-bg-card);
}
</style>
