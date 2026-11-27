<template>
  <view class="x-av" :style="{ width: size + 'px', height: size + 'px' }">
    <view class="x-av__box" :class="{ 'x-av__box--group': group }" :style="{ background: bg }">
      <text
        class="x-av__txt"
        :class="{ 'x-av__txt--group': group }"
        :style="{ fontSize: size * 0.42 + 'px' }"
      >{{ initial }}</text>
    </view>
    <view v-if="online" class="x-av__dot" />
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    name: string
    size?: number
    group?: boolean
    online?: boolean
  }>(),
  { size: 44, group: false, online: false }
)

/**
 * 8 桶身份色。整体降一档饱和度（S 约 -20%），避免头像在页面上抢视觉；
 * 每个值都对白字做过对比度核算，最低的橙/金也在 3.1:1 以上（600 粗体正文可读）。
 */
const PALETTE = [
  '#4a72cc',
  '#7a68c4',
  '#2f9b6e',
  '#c8803c',
  '#2f95a3',
  '#c96a88',
  '#8f6cbd',
  '#a8905a',
]

// FNV-1a：同一个人永远同一个颜色，且 8 桶分布均匀（旧版乘 31 取模会扎堆到同一桶）
const bg = computed(() => {
  if (props.group) return 'var(--xf-brand-light)'
  let h = 2166136261
  const s = props.name || ''
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i)
    h = (h * 16777619) >>> 0
  }
  return PALETTE[h % PALETTE.length]
})

const initial = computed(() => {
  const s = (props.name || '?').trim()
  if (!s) return '?'
  // 英文名取首字母，中文取第一个字
  return /^[A-Za-z]/.test(s) ? s[0].toUpperCase() : s[0]
})
</script>

<style scoped>
.x-av {
  position: relative;
  flex: none;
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

/* 与桌面 DAvatar 同一套：个人头像降饱和，字用正文色；群头像保持品牌浅底 */
.x-av__box::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: var(--xf-bg-card);
  opacity: 0.84;
}

.x-av__box--group::before {
  content: none;
}

/* 群 / 组织头像用品牌浅底方形，和个人头像的圆形明确分开 */
.x-av__box--group {
  border-radius: 8rpx;
}

.x-av__txt {
  position: relative;
  z-index: 1;
  color: var(--xf-text-regular);
  font-weight: 600;
  line-height: 1;
}

.x-av__txt--group {
  color: var(--xf-brand);
}

.x-av__dot {
  position: absolute;
  z-index: 2;
  right: -2rpx;
  bottom: -2rpx;
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: var(--c-success);
  border: 2rpx solid var(--bg-card);
}

.x-av__group {
  position: absolute;
  right: -4rpx;
  bottom: -4rpx;
  width: 32rpx;
  height: 32rpx;
  border-radius: 50%;
  background: var(--bg-card);
  border: 1rpx solid var(--bd-1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.x-av__group-txt {
  color: var(--t-3);
  font-weight: 500;
  line-height: 1;
}
</style>
