<template>
  <view class="x-av" :style="{ width: size + 'px', height: size + 'px' }">
    <view class="x-av__box" :class="{ 'x-av__box--group': square, 'x-av__box--icon': iconName }" :style="{ background: bg }">
      <image v-if="photoSrc" class="x-av__img" :src="photoSrc" mode="aspectFill" />
      <view v-else-if="faceList.length" class="x-av__faces" aria-hidden="true">
        <image
          v-for="(face, i) in faceList.slice(0, 4)"
          :key="i"
          class="x-av__face"
          :src="face"
          mode="aspectFill"
        />
      </view>
      <XIcon
        v-else-if="iconName"
        :name="iconName"
        :size="Math.round(size * 0.48)"
        color="var(--xf-brand)"
      />
      <text
        v-else-if="square"
        class="x-av__txt"
        :class="{ 'x-av__txt--group': square }"
        :style="{ fontSize: size * 0.42 + 'px' }"
      >{{ initial }}</text>
      <XIcon v-else name="user" :size="Math.round(size * 0.5)" color="var(--xf-text-regular)" />
    </view>
    <view v-if="online" class="x-av__dot" />
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import XIcon from '@/components/XIcon.vue'
import { USE_MOCK } from '@/api'
import { demoAvatar } from '@/mock/demoAvatars'

const props = withDefaults(
  defineProps<{
    name: string
    size?: number
    group?: boolean
    online?: boolean
    /** 个人头像图；没有时按姓名兜底，再回退首字 */
    src?: string
    /** 群头像拼图：传 2–4 个成员头像，按 2×2 铺满方形 */
    faces?: string[]
    /** 系统账号固定图标 */
    icon?: 'bell' | 'heart'
  }>(),
  { size: 44, group: false, online: false }
)

/* 演示头像只在 mock 模式出现；开关统一取接口层的 USE_MOCK，不在组件里再读 env */
const demo = computed(() => (USE_MOCK ? demoAvatar(props.name) : null))

const isUrl = computed(() => /^(http|data:|blob:|\/)/.test(props.name || ''))
const srcUrl = computed(() => {
  const s = (props.src || '').trim()
  // src 只接受真图片地址；mock 里有些老字段把姓名塞进 avatar，不能当图加载
  return /^(http|data:|blob:|\/)/.test(s) ? s : ''
})
const photoSrc = computed(() => srcUrl.value || (isUrl.value ? props.name : '') || demo.value?.src || '')
const faceList = computed(() => (props.faces?.length ? props.faces : demo.value?.faces) ?? [])
const iconName = computed(() => props.icon || demo.value?.icon)
const square = computed(() => props.group || faceList.value.length > 0 || Boolean(iconName.value))

/**
 * 有照片和群拼图时用品牌浅底做底衬；没有照片的个人中性灰 + 深灰首字。
 * 不再按名字算 8 色哈希，避免会话列表和聊天页出现一排彩色筹码。
 */
const bg = computed(() => {
  if (iconName.value || square.value) return 'var(--xf-brand-light)'
  return 'var(--xf-bg-hover)'
})

const initial = computed(() => {
  const s = isUrl.value ? '' : (props.name || '?').trim()
  if (!s) return '?'
  // 英文名取首字母，中文取第一个字
  return /^[A-Za-z]/.test(s) ? s[0].toUpperCase() : s[0]
})
</script>

<style scoped>
.x-av {
  position: relative;
  flex: none;
  /* 外层先裁一刀，头像图/群拼图 / 选中态都不能漏出 36px 框 */
  overflow: hidden;
}

.x-av__box {
  position: relative;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

/* 与桌面同一套：照片/拼图/首字都留一圈内描边，边界不糊 */
.x-av__box::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 2;
  border: 1rpx solid var(--xf-border);
  border-radius: inherit;
  pointer-events: none;
}

.x-av__box--group {
  border-radius: 8rpx;
}

.x-av__img {
  display: block;
  width: 100%;
  height: 100%;
}

/* 钉钉式群头像：4 个成员头像铺 2×2，方形圆角裁切 */
.x-av__faces {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-auto-rows: minmax(0, 1fr);
  gap: 1rpx;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: var(--bg-card);
}

.x-av__face {
  display: block;
  width: 100%;
  height: 100%;
  min-width: 0;
}

.x-av__txt {
  color: var(--xf-text-regular);
  font-weight: 600;
  line-height: 1;
}

.x-av__txt--group {
  color: var(--xf-brand);
}

.x-av__dot {
  position: absolute;
  z-index: 3;
  right: 2rpx;
  bottom: 2rpx;
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: var(--c-success);
  border: 2rpx solid var(--bg-card);
}
</style>
