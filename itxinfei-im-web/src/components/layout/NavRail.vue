<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DAvatar from '@/components/base/DAvatar.vue'
import { USE_MOCK, authApi, chatApi } from '@/api'
import { sessions as seedSessions, me as mockMe } from '@/mock'
import { setUnreadTotal, unreadTotal } from '@/realtime/unread'

defineProps<{ active: string }>()

const route = useRoute()
const router = useRouter()
/** 左上角只保留一个身份入口：当前用户头像，不再放品牌 logo 和重复的“我” */
const meName = ref('我')
const meAvatar = ref(USE_MOCK ? mockMe.avatar : '')

/** 会话未读总数由聊天页维护；导航栏首次渲染时先取一次作为初始值 */
onMounted(async () => {
  void authApi
    .profile()
    .then((profile) => {
      if (profile.name) meName.value = profile.name
      if (profile.avatar) meAvatar.value = profile.avatar
    })
    .catch(() => undefined)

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
    <button
      class="rail-profile"
      type="button"
      :title="`${meName} · 我的设置`"
      :aria-label="`${meName}，打开我的设置`"
      @click="router.push('/settings')"
    >
      <DAvatar :name="meName" :src="meAvatar" :size="32" ring />
    </button>

    <div class="rail-divider" aria-hidden="true" />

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

    <!-- 设置固定在左下角：这是桌面 IM 的固定入口，不随功能页签一起滚动上移 -->
    <div class="rail-foot">
      <RouterLink
        to="/settings"
        class="rail-item"
        :class="{ active: active === 'settings' || route.path === '/settings' }"
        :aria-current="route.path === '/settings' ? 'page' : undefined"
        title="设置"
      >
        <span class="rail-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path
              d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"
            />
            <circle cx="12" cy="12" r="3" />
          </svg>
        </span>
        <span class="rail-label">设置</span>
      </RouterLink>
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

.rail-profile {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-lg);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.rail-profile:hover {
  background: var(--dt-bg-card);
}

.rail-divider {
  width: 32px;
  height: 1px;
  margin-bottom: var(--dt-space-3);
  background: var(--dt-border-light);
}

.rail-list {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}

/* 底部固定设置：和上面的功能模块隔一条弱分隔线，避免七项功能之后悬空 */
.rail-foot {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.rail-foot::before {
  content: '';
  width: 32px;
  height: 1px;
  margin-bottom: var(--dt-space-2);
  background: var(--dt-border);
}

.rail-foot .rail-item:hover {
  background: var(--dt-bg-card);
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
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  font-weight: var(--dt-fw-medium);
}

.rail-item.active:hover {
  background: var(--dt-brand-hover);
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
  top: -4px;
  right: -7px;
  min-width: 14px;
  height: 14px;
  padding: 0 3px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-unread);
  color: var(--dt-text-inverse);
  font-size: 10px;
  line-height: 14px;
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
  color: var(--dt-text-inverse);
}

/* 选中项整块品牌蓝：图标和文字都反白，左栏只保留这一个强焦点 */
.rail-item.active .rail-icon,
.rail-item.active .rail-label {
  color: var(--dt-text-inverse);
}

.rail-item.active .rail-badge {
  box-shadow: 0 0 0 1.5px var(--dt-brand);
}

/* 齿轮本身比线性图标更“满”，缩 2px 才能和上面七个菜单的视觉尺寸一致 */
.rail-foot .rail-icon svg {
  width: 18px;
  height: 18px;
}
</style>
