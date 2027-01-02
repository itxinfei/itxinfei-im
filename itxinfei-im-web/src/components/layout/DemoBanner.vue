<script setup lang="ts">
import { USE_MOCK } from '@/api'
</script>

<template>
  <div v-if="USE_MOCK" class="demo-banner" role="status">
    <span class="demo-banner__dot" aria-hidden="true" />
    <b class="demo-banner__title">演示数据</b>
    <span class="demo-banner__desc">当前展示的是本地假数据，不是真实业务数据</span>
  </div>
</template>

<style scoped>
.demo-banner {
  display: flex;
  align-items: center;
  gap: var(--xf-space-2);
  padding: var(--xf-space-1) var(--xf-space-4);
  background: var(--xf-warning-light);
  color: var(--xf-warning);
  font-size: var(--xf-fs-sm);
}

.demo-banner__dot {
  width: var(--xf-space-1);
  height: var(--xf-space-1);
  border-radius: var(--xf-radius-full);
  background: var(--xf-warning);
}

.demo-banner__title {
  font-weight: var(--xf-fw-semibold);
}
</style>
