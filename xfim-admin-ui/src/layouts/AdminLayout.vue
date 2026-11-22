<template>
  <div class="shell">
    <aside class="side" :class="{ 'is-compact': compact }">
      <div class="brand">
        <span class="brand__mark">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#fff" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 5h16v10H9l-4 3v-3H4z" />
            <path d="M8.5 10h.01M12 10h.01M15.5 10h.01" />
          </svg>
          <span class="brand__ring" />
        </span>
        <span v-if="!compact" class="brand__text">
          <b>心飞 IM</b>
          <i>管理后台</i>
        </span>
      </div>

      <nav class="nav">
        <div v-for="g in menu" :key="g.key" class="nav__group">
          <button v-if="!compact" class="nav__group-head" @click="toggle(g.key)">
            <span>{{ g.label }}</span>
            <XIcon name="chevronDown" :size="14" color="var(--t-4)" :class="{ 'is-fold': !open[g.key] }" />
          </button>
          <ul v-show="compact || open[g.key]" class="nav__list">
            <li v-for="it in g.children" :key="it.path">
              <router-link :to="it.path" class="nav__item" :class="{ 'is-active': route.path === it.path }" :title="it.label">
                <span class="nav__bar" />
                <XIcon :name="it.icon" :size="18" :color="route.path === it.path ? '#fff' : 'var(--t-3)'" />
                <span v-if="!compact" class="nav__label">{{ it.label }}</span>
                <span v-if="!compact && it.badge" class="nav__badge">{{ it.badge }}</span>
              </router-link>
            </li>
          </ul>
        </div>
      </nav>

      <div class="side__foot">
        <div class="acc">
          <XAvatar name="张启明" :size="34" />
          <div v-if="!compact" class="acc__meta">
            <span class="acc__name">张启明</span>
            <span class="acc__role">超级管理员</span>
          </div>
          <XIcon v-if="!compact" name="logout" :size="16" color="var(--t-4)" class="acc__out" />
        </div>
      </div>
    </aside>

    <main class="main">
      <header class="top">
        <div class="top__left">
          <span class="crumb">{{ group }}</span>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
          <span class="crumb crumb--cur">{{ title }}</span>
        </div>

        <div class="top__right">
          <label class="top__search">
            <XIcon name="search" :size="16" color="var(--t-4)" />
            <input placeholder="搜索用户 / 会话 / 消息" />
            <kbd>⌘K</kbd>
          </label>
          <button class="ibtn" title="帮助中心"><XIcon name="book" :size="18" /></button>
          <button class="ibtn" title="通知">
            <XIcon name="bell" :size="18" />
            <span class="ibtn__dot" />
          </button>
          <span class="top__sep" />
          <div class="pilot">
            <XAvatar name="张启明" :size="30" />
            <span class="pilot__name">张启明</span>
            <XIcon name="chevronDown" :size="14" color="var(--t-3)" />
          </div>
        </div>
      </header>

      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'

type Item = { path: string; label: string; icon: string; badge?: string }
type Group = { key: string; label: string; children: Item[] }

const menu: Group[] = [
  {
    key: 'work',
    label: '工作台',
    children: [{ path: '/dashboard', label: '概览', icon: 'dashboard' }],
  },
  {
    key: 'im',
    label: 'IM 管理',
    children: [
      { path: '/conversations', label: '会话管理', icon: 'chat' },
      { path: '/messages', label: '消息审计', icon: 'list' },
      { path: '/ding', label: 'DING 管理', icon: 'bell', badge: '37' },
      { path: '/groups', label: '群组与公告', icon: 'users' },
      { path: '/files', label: '云盘与文件', icon: 'folder' },
      { path: '/mail', label: '邮件服务', icon: 'mail' },
    ],
  },
  {
    key: 'sys',
    label: '系统管理',
    children: [
      { path: '/users', label: '用户管理', icon: 'user' },
      { path: '/org', label: '组织架构', icon: 'building' },
      { path: '/roles', label: '角色权限', icon: 'shield' },
    ],
  },
  {
    key: 'mon',
    label: '监控中心',
    children: [
      { path: '/online', label: '在线用户', icon: 'globe' },
      { path: '/logs', label: '操作日志', icon: 'clock' },
    ],
  },
]

const route = useRoute()
const open = reactive<Record<string, boolean>>({ work: true, im: true, sys: true, mon: true })
const compact = ref(false)

function toggle(k: string) {
  open[k] = !open[k]
}

const group = computed(() => (route.meta.group as string) ?? '工作台')
const title = computed(() => (route.meta.title as string) ?? '概览')

function syncWidth() {
  compact.value = window.innerWidth < 1280
}

onMounted(() => {
  syncWidth()
  window.addEventListener('resize', syncWidth)
})
onUnmounted(() => window.removeEventListener('resize', syncWidth))
</script>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  background:
    radial-gradient(900px 420px at 82% -8%, rgba(126, 91, 255, 0.1), transparent 62%),
    radial-gradient(720px 380px at 8% 2%, rgba(27, 125, 255, 0.08), transparent 60%),
    var(--bg-app);
}

/* ---------- 侧栏 ---------- */
.side {
  width: var(--w-side);
  flex: none;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: saturate(180%) blur(18px);
  border-right: 1px solid var(--bd-1);
  position: sticky;
  top: 0;
  height: 100vh;
  transition: width 0.22s ease;
  z-index: 10;
}

.side.is-compact {
  width: 76px;
}

.side.is-compact .brand {
  justify-content: center;
  padding: 0;
}

.side.is-compact .nav {
  padding: 6px 8px 12px;
}

.side.is-compact .nav__item {
  justify-content: center;
  padding: 0;
}

.side.is-compact .side__foot {
  padding: 12px 8px;
}

.side.is-compact .acc {
  justify-content: center;
  padding: 8px 0;
}

.brand {
  height: var(--h-top);
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 var(--sp-4);
  flex: none;
}

.brand__mark {
  position: relative;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #3d93ff, #1b7dff 45%, #6b5bff);
  box-shadow: 0 8px 20px -8px rgba(27, 125, 255, 0.85);
  flex: none;
  overflow: hidden;
}

.brand__mark::after {
  content: '';
  position: absolute;
  inset: -40% -40% auto auto;
  width: 76px;
  height: 76px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.55), transparent 62%);
  animation: shine 5.5s ease-in-out infinite;
}

@keyframes shine {
  0%, 62%, 100% { transform: translate3d(0, 0, 0) scale(1); opacity: 0.55; }
  76% { transform: translate3d(-14px, 14px, 0) scale(1.35); opacity: 0.85; }
}

.brand__ring {
  position: absolute;
  inset: 0;
  border-radius: 12px;
  pointer-events: none;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.34);
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 0;
}

.brand__text b {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 0.2px;
  color: var(--t-1);
}

.brand__text i {
  font-style: normal;
  font-size: var(--fs-1);
  color: var(--t-4);
  letter-spacing: 0.6px;
}

.nav {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 6px 12px 12px;
}

.nav__group + .nav__group {
  margin-top: 6px;
}

.nav__group-head {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 8px 6px;
  font-size: var(--fs-1);
  color: var(--t-4);
  letter-spacing: 0.4px;
  cursor: pointer;
  border-radius: 8px;
}

.nav__group-head:hover {
  color: var(--t-2);
}

.nav__group-head svg {
  transition: transform 0.2s;
}

.nav__group-head svg.is-fold {
  transform: rotate(-90deg);
}

.nav__list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav__item {
  position: relative;
  height: 38px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 10px;
  border-radius: 10px;
  color: var(--t-2);
  font-size: var(--fs-3);
  text-decoration: none;
  transition: background 0.18s, color 0.18s;
}

.nav__item:hover {
  background: rgba(27, 125, 255, 0.06);
  color: var(--t-1);
}

.nav__item.is-active {
  color: #fff;
  background: linear-gradient(96deg, #2a8bff, #1b7dff 58%, #4a6dff);
  box-shadow: 0 6px 16px -8px rgba(27, 125, 255, 0.9);
}

.nav__bar {
  position: absolute;
  left: -12px;
  top: 9px;
  bottom: 9px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: var(--c-brand);
  opacity: 0;
  transform: scaleY(0.4);
  transition: opacity 0.2s, transform 0.2s;
}

.nav__item.is-active .nav__bar {
  opacity: 0;
  transform: none;
}

.nav__label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.nav__badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--c-danger);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.side__foot {
  flex: none;
  padding: 12px;
}

.acc {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 12px;
  background: rgba(244, 246, 251, 0.9);
  border: 1px solid var(--bd-2);
}

.acc__meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  min-width: 0;
  flex: 1;
}

.acc__name {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.acc__role {
  font-size: 11px;
  color: var(--t-4);
}

.acc__out {
  cursor: pointer;
  padding: 4px;
}

.acc__out:hover {
  color: var(--c-danger);
}

/* ---------- 主区 ---------- */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.top {
  height: var(--h-top);
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: 0 var(--sp-4);
  position: sticky;
  top: 0;
  z-index: 9;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: saturate(180%) blur(16px);
  border-bottom: 1px solid var(--bd-2);
}

.crumb {
  font-size: var(--fs-2);
  color: var(--t-3);
}

.crumb--cur {
  color: var(--t-1);
  font-weight: 600;
}

.top__left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.top__right {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.top__search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 10px;
  width: 248px;
  border-radius: 10px;
  background: var(--bg-soft);
  border: 1px solid transparent;
  transition: border-color 0.2s, background 0.2s, box-shadow 0.2s;
}

.top__search:focus-within {
  background: #fff;
  border-color: rgba(27, 125, 255, 0.4);
  box-shadow: 0 0 0 3px rgba(27, 125, 255, 0.1);
}

.top__search input {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.top__search input::placeholder {
  color: var(--t-4);
}

.top__search kbd {
  font-family: inherit;
  font-size: 10px;
  color: var(--t-4);
  border: 1px solid var(--bd-1);
  border-radius: 4px;
  padding: 1px 4px;
  background: #fff;
}

.ibtn {
  position: relative;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.18s;
}

.ibtn:hover {
  background: var(--bg-soft);
}

.ibtn__dot {
  position: absolute;
  right: 7px;
  top: 7px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-danger);
  box-shadow: 0 0 0 2px #fff;
}

.top__sep {
  width: 1px;
  height: 20px;
  background: var(--bd-1);
}

.pilot {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 8px 0 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.18s;
}

.pilot:hover {
  background: var(--bg-soft);
}

.pilot__name {
  font-size: var(--fs-2);
  color: var(--t-1);
  font-weight: 500;
}

@media (max-width: 1080px) {
  .top__search {
    width: 180px;
  }
  .pilot__name {
    display: none;
  }
}
</style>
