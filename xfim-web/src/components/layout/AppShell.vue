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
/* Electron 窗口的系统按钮在右上角，统一给各页 header 让出安全区 */
body.is-electron :is(.view-head, .chat-header, .list-head) {
  padding-right: calc(var(--dt-space-5) + 140px);
}

body.is-electron .window-safe {
  padding-right: 140px;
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
