<template>
  <view class="nav">
    <view class="nav__side" @tap="back">
      <XIcon name="chevronLeft" :size="22" color="var(--t-1)" :stroke-width="2.2" />
    </view>
    <text class="nav__title">{{ title }}</text>
    <view class="nav__side nav__side--right">
      <slot name="right" />
    </view>
  </view>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'

defineProps<{ title: string }>()

function back() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/index/index' })
  }
}
</script>

<style scoped>
.nav {
  flex: none;
  height: var(--h-nav);
  padding: 0 var(--sp-1);
  display: flex;
  align-items: center;
  background: var(--bg-card);
  border-bottom: 1rpx solid var(--bd-2);
}

.nav__side {
  width: 88rpx;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.nav__side:active {
  background: var(--bg-soft);
}

.nav__side--right {
  justify-content: flex-end;
  width: auto;
  min-width: 88rpx;
  padding: 0 8rpx;
}

/* 右侧常放文字按钮，圆形按压底色套在方按钮上会变成椭圆，交给内容自己给反馈 */
.nav__side--right:active {
  background: transparent;
}

.nav__title {
  flex: 1;
  min-width: 0;
  text-align: center;
  font-size: var(--fs-15);
  font-weight: 600;
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
</style>
