<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { USE_MOCK, chatApi } from '@/api'
import { sessions as seedSessions } from '@/mock'
import { setUnreadTotal, unreadTotal } from '@/realtime/unread'

defineProps<{ active: string }>()

const router = useRouter()

/** 会话未读总数由聊天页维护；导航栏首次渲染时先取一次作为初始值 */
onMounted(async () => {
  if (USE_MOCK) {
    setUnreadTotal(seedSessions.reduce((n, s) => n + (s.unread ?? 0), 0))
    return
  }
  try {
    const list = await chatApi.conversations()
    setUnreadTotal(list.reduce((n, s) => n + (s.unread ?? 0), 0))
  } catch {
    setUnreadTotal(0)
  }
})

function badgeOf(item: NavItem): number | undefined {
  return item.key === 'chat' ? unreadTotal.value || undefined : item.badge
}

interface NavItem {
  key: string
  label: string
  to: string
  badge?: number
  icon: string
}

/** 图标统一 1.5px stroke，24 网格，保证与原型一致 */
const items: NavItem[] = [
  {
    key: 'chat',
    label: '消息',
    to: '/chat',
    icon: 'M21 11.5a8.4 8.4 0 0 1-9 8.4 8.9 8.9 0 0 1-3.9-.9L3 20.5l1.5-4.2A8.4 8.4 0 0 1 12 3.5a8.4 8.4 0 0 1 9 8z',
  },
  {
    key: 'contacts',
    label: '通讯录',
    to: '/contacts',
    icon: 'M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2M9 3a4 4 0 1 1 0 8 4 4 0 0 1 0-8zM23 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8',
  },
  {
    key: 'calendar',
    label: '日历',
    to: '/calendar',
    icon: 'M3 4h18v18H3zM16 2v4M8 2v4M3 10h18',
  },
  {
    key: 'docs',
    label: '文档',
    to: '/docs',
    icon: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M8 13h8M8 17h5',
  },
  {
    key: 'workbench',
    label: '工作台',
    to: '/workbench',
    icon: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
  },
  {
    key: 'approval',
    label: '审批',
    to: '/approval',
    icon: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M8.5 15.5 11 18 15.5 13',
  },
  {
    key: 'mail',
    label: '邮箱',
    to: '/mail',
    icon: 'M2 4h20v16H2zM22 6l-10 7L2 6',
  },
]
</script>

<template>
  <nav class="nav-rail" aria-label="主导航">
    <div class="rail-logo" title="心飞 IM">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
      </svg>
    </div>

    <button class="rail-me" type="button" title="我的设置" aria-label="我的设置" @click="router.push('/settings')">
      <span>我</span>
    </button>

    <ul class="rail-list">
      <li v-for="item in items" :key="item.key">
        <RouterLink
          :to="item.to"
          class="rail-item"
          :class="{ active: active === item.key }"
          :aria-current="active === item.key ? 'page' : undefined"
        >
          <span class="rail-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path :d="item.icon" />
            </svg>
            <span v-if="badgeOf(item)" class="rail-badge">{{ badgeOf(item) }}</span>
          </span>
          <span class="rail-label">{{ item.label }}</span>
        </RouterLink>
      </li>
    </ul>

    <div class="rail-bottom">
      <button class="rail-item" type="button" @click="router.push({ path: '/chat', query: { focus: 'search' } })">
        <span class="rail-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <circle cx="11" cy="11" r="8" />
            <path d="M21 21l-4.35-4.35" />
          </svg>
        </span>
        <span class="rail-label">搜索</span>
      </button>
      <button class="rail-item" :class="{ active: active === 'settings' }" type="button" @click="router.push('/settings')">
        <span class="rail-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <circle cx="12" cy="12" r="3" />
            <path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1A1.7 1.7 0 0 0 9 19.4a1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1A1.7 1.7 0 0 0 4.6 9a1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z" />
          </svg>
        </span>
        <span class="rail-label">设置</span>
      </button>
    </div>
  </nav>
</template>

<style scoped>
.nav-rail {
  width: var(--dt-rail-w);
  flex-shrink: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--dt-space-3) 0 var(--dt-space-2);
  background: var(--dt-bg-sidebar);
  border-right: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.rail-logo {
  width: 30px;
  height: 30px;
  border-radius: var(--dt-radius-lg);
  display: grid;
  place-items: center;
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  margin-bottom: var(--dt-space-4);
}

.rail-logo svg {
  width: 17px;
  height: 17px;
}

.rail-me {
  width: 30px;
  height: 30px;
  border-radius: var(--dt-radius-full);
  display: grid;
  place-items: center;
  background: var(--dt-brand-light);
  border: 1px solid var(--dt-border-light);
  color: var(--dt-brand-active);
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  margin-bottom: var(--dt-space-4);
  cursor: pointer;
}

.rail-me:hover {
  background: var(--dt-bg-card);
  border-color: var(--dt-border);
}

.rail-list {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}

.rail-item {
  position: relative;
  width: 48px;
  height: 48px;
  border-radius: var(--dt-radius-lg);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--dt-text-secondary);
  transition: background var(--dt-duration-fast) var(--dt-ease),
    color var(--dt-duration-fast) var(--dt-ease);
}

.rail-item:hover {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
}

.rail-item.active {
  background: var(--dt-bg-card);
  color: var(--dt-brand-active);
  font-weight: var(--dt-fw-medium);
  box-shadow: var(--dt-shadow-1);
}

.rail-icon {
  position: relative;
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
}

.rail-icon svg {
  width: 20px;
  height: 20px;
}

.rail-badge {
  position: absolute;
  top: -5px;
  right: -8px;
  min-width: 16px;
  height: 16px;
  padding: 0 var(--xf-space-1);
  border-radius: var(--dt-radius-full);
  background: var(--dt-unread);
  color: #fff;
  font-size: 11px;
  line-height: 16px;
  text-align: center;
  font-weight: var(--dt-fw-medium);
  box-shadow: 0 0 0 1.5px var(--dt-bg-sidebar);
}

.rail-label {
  font-size: var(--xf-fs-xs);
  line-height: 1.2;
  letter-spacing: 0.2px;
  color: var(--dt-text-regular);
}

.rail-item:hover .rail-label {
  color: var(--dt-text-primary);
}

.rail-item.active .rail-label {
  color: var(--dt-brand-active);
}

.rail-bottom {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}
</style>
