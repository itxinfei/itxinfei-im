<script setup lang="ts">
import { USE_MOCK } from '@/api'
</script>

<template>
  <view v-if="USE_MOCK" class="demo-banner">
    <view class="demo-banner__dot" aria-hidden="true" />
    <text class="demo-banner__title">演示数据</text>
    <text class="demo-banner__desc">当前展示的是本地假数据，不是真实业务数据</text>
  </view>
</template>

<style scoped>
.demo-banner {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-4);
  background: var(--xf-warning-light);
  color: var(--xf-warning);
  font-size: var(--fs-13);
}

.demo-banner__dot {
  width: var(--sp-1);
  height: var(--sp-1);
  border-radius: var(--r-full);
  background: var(--xf-warning);
}

.demo-banner__title {
  font-weight: var(--xf-fw-semibold);
}
</style>
