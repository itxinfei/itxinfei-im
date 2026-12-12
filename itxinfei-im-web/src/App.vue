<script setup lang="ts">
import { computed, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '@/components/layout/AppShell.vue'
import { USE_MOCK, authApi, chatApi, realtime } from '@/api'
import { getToken } from '@/api/http'
import {
  notifyDing,
  notifyIncomingMessage,
  onNotificationClick,
  rememberSessionMeta,
  requestSession,
  setCurrentUserId,
} from '@/realtime/desktopNotification'

const route = useRoute()
const router = useRouter()
const navKey = computed(() => (route.meta.nav as string) ?? 'chat')
const bare = computed(() => Boolean(route.meta.bare))

/** 实时连接全局唯一：聊天页只订阅事件，切到日历/邮箱也不会断线漏消息 */
function ensureRealtime(): void {
  if (USE_MOCK) return
  const token = getToken()
  if (token) realtime.ensure(token)
}

let metaLoaded = false
async function primeDesktopMeta(): Promise<void> {
  if (metaLoaded) return
  metaLoaded = true
  const [profile, list] = await Promise.all([
    authApi.profile().catch(() => null),
    chatApi.conversations().catch(() => []),
  ])
  if (profile?.userId) setCurrentUserId(profile.userId)
  if (list.length) rememberSessionMeta(list)
}

watch(
  () => route.path,
  (path) => {
    if (path === '/login') {
      realtime.close()
      metaLoaded = false
      return
    }
    if (USE_MOCK) return
    ensureRealtime()
    void primeDesktopMeta()
  },
  { immediate: true },
)

const offs: Array<() => void> = [
  realtime.on('message', notifyIncomingMessage),
  realtime.on('ding', notifyDing),
  onNotificationClick((conversationId) => {
    requestSession(conversationId)
    void router.push({ path: '/chat' })
  }),
]

onUnmounted(() => {
  for (const off of offs.splice(0)) off()
})
</script>

<template>
  <router-view v-if="bare" />
  <AppShell v-else :nav-key="navKey">
    <router-view />
  </AppShell>
</template>
