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
 * 个人头像统一中性灰底 + 深灰首字；群 / 组织保留品牌浅底。
 * 不再按名字算 8 色哈希，避免会话列表和聊天页出现一排彩色筹码。
 */
const bg = computed(() => {
  if (props.group) return 'var(--xf-brand-light)'
  return 'var(--xf-bg-hover)'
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
  /* 与桌面同一套：中性头像在白底/灰底上留一圈内描边，边界不糊 */
  box-shadow: inset 0 0 0 1px var(--xf-border);
}

/* 与桌面 DAvatar 同一套：个人头像中性灰，群头像品牌浅底；不再叠白蒙层 */
.x-av__box--group {
  border-radius: 8rpx;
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
