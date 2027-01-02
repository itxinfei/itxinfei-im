<script setup lang="ts">
import NavRail from './NavRail.vue'
import DemoBanner from './DemoBanner.vue'

defineProps<{ navKey: string }>()
</script>

<template>
  <div class="app-shell">
    <!-- 演示数据标识：只有 USE_MOCK 时出现，避免假数据被当成真数据 -->
    <DemoBanner />
    <div class="app-shell__body">
      <NavRail :active="navKey" />
      <main class="shell-content">
        <slot />
      </main>
    </div>
  </div>
</template>

<style>
/* Electron 用原生窗框，窗口按钮在系统标题栏里，页面 header 不再预留 140px 空区 */
body.is-electron .window-safe {
  padding-right: var(--dt-space-5);
}
</style>


<style scoped>
.app-shell {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-width: 0;
  overflow: hidden;
  background: var(--dt-bg-body);
}

/* 横幅出现时让出高度，不显示时 body 占满，布局与改造前一致 */
.app-shell__body {
  flex: 1;
  display: flex;
  min-height: 0;
}

.shell-content {
  flex: 1;
  min-width: 0;
  display: flex;
  overflow: hidden;
}
</style>
