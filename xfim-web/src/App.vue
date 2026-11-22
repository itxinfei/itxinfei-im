<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '@/components/layout/AppShell.vue'

const route = useRoute()
const navKey = computed(() => (route.meta.nav as string) ?? 'chat')
</script>

<template>
  <AppShell :nav-key="navKey">
    <router-view />
  </AppShell>
</template>
