<script setup lang="ts">
import NavRail from './NavRail.vue'

defineProps<{ navKey: string }>()
</script>

<template>
  <div class="app-shell">
    <NavRail :active="navKey" />
    <main class="shell-content">
      <slot />
    </main>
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
  height: 100%;
  min-width: 0;
  overflow: hidden;
  background: var(--dt-bg-body);
}

.shell-content {
  flex: 1;
  min-width: 0;
  display: flex;
  overflow: hidden;
}
</style>
