<template>
  <div class="shell">
    <aside class="side" :class="{ 'is-compact': compact }">
      <div class="brand">
        <span class="brand__mark">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke-width="1.9" class="brand__svg" stroke-linecap="round" stroke-linejoin="round">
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
                <XIcon :name="it.icon" :size="18" :color="route.path === it.path ? 'var(--xf-text-inverse)' : 'var(--t-3)'" />
                <span v-if="!compact" class="nav__label">{{ it.label }}</span>
                <span v-if="!compact && (it.path === '/ding' ? dingBadge : it.badge)" class="nav__badge">{{
                  it.path === '/ding' ? dingBadge : it.badge
                }}</span>
              </router-link>
            </li>
          </ul>
        </div>
      </nav>

      <div class="side__foot">
        <div class="acc">
          <XAvatar :name="accName || '管理员'" :size="34" />
          <div v-if="!compact" class="acc__meta">
            <span class="acc__name">{{ accName || '管理员' }}</span>
            <span class="acc__role">{{ accRole || '—' }}</span>
          </div>
          <XIcon
            v-if="!compact"
            name="logout"
            :size="16"
            color="var(--t-4)"
            class="acc__out"
            role="button"
            tabindex="0"
            title="退出登录"
            aria-label="退出登录"
            @click="logout"
            @keydown.enter="logout"
          />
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
          <div ref="cmdWrap" class="cmd">
            <label class="cmd__in" :class="{ 'is-open': cmdOpen }">
              <XIcon name="search" :size="16" color="var(--t-4)" />
              <input
                ref="cmdInput"
                v-model="kw"
                placeholder="搜索页面"
                @focus="cmdOpen = true"
                @input="cmdIdx = 0"
                @keydown="onKey"
              />
              <kbd v-if="!kw">⌘K</kbd>
              <button v-else class="cmd__clr" @mousedown.prevent @click="kw = ''" title="清空">
                <XIcon name="close" :size="12" />
              </button>
            </label>

            <Transition name="cmd">
              <div v-if="cmdOpen" class="cmd__panel">
                <div class="cmd__hint">
                  <span>{{ kw ? (hits.length ? `${hits.length} 个结果` : '没有匹配的结果') : '全部页面' }}</span>
                  <span class="cmd__keys">
                    <kbd>↑↓</kbd> 选择 <kbd>↵</kbd> 进入 <kbd>esc</kbd> 关闭
                  </span>
                </div>

                <ul v-if="hits.length" class="cmd__list">
                  <li
                    v-for="(h, i) in hits"
                    :key="h.key"
                    :class="{ 'is-on': i === cmdIdx }"
                    @mouseenter="cmdIdx = i"
                    @click="go(h.path)"
                  >
                    <span class="cmd__ic"><XIcon :name="h.icon" :size="16" /></span>
                    <div class="cmd__t">
                      <b>{{ h.label }}</b>
                      <span>
                        <em v-if="h.tag" class="cmd__tag">{{ h.tag }}</em>
                        {{ h.group }}
                      </span>
                    </div>
                    <span class="cmd__key">↵</span>
                  </li>
                </ul>

                <div v-else class="cmd__empty">
                  <XIcon name="search" :size="22" color="var(--t-4)" />
                  <p>换个词试试，比如「同事姓名」「会议」「文档」</p>
                </div>
              </div>
            </Transition>
          </div>

          <el-button text circle title="帮助中心"><XIcon name="book" :size="18" /></el-button>
          <el-button text circle title="通知">
            <XIcon name="bell" :size="18" />
            <span class="ibtn__dot" />
          </el-button>
          <span class="top__sep" />
          <div class="pilot">
            <XAvatar :name="accName || '管理员'" :size="30" />
            <span class="pilot__name">{{ accName || '管理员' }}</span>
            <XIcon name="chevronDown" :size="14" color="var(--t-3)" />
          </div>
        </div>
      </header>

      <!-- 演示数据标识：只有 USE_MOCK 时出现，避免假数据被当成真数据 -->
      <DemoBanner />

      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import DemoBanner from '@/components/DemoBanner.vue'
import { toast } from '@/components/toast'
import { userApi, groupApi, fileApi, conversationApi, authApi, dingApi, USE_MOCK } from '@/api'

type Hit = { key: string; icon: string; label: string; group: string; path: string; tag?: string }

type Item = { path: string; label: string; icon: string; badge?: string; kw?: string[] }
type Group = { key: string; label: string; children: Item[] }

const menu: Group[] = [
  {
    key: 'work',
    label: '工作台',
    children: [{ path: '/dashboard', label: '概览', icon: 'dashboard', kw: ['overview', 'home', 'gailan'] }],
  },
  {
    key: 'im',
    label: 'IM 管理',
    children: [
      { path: '/conversations', label: '会话管理', icon: 'chat', kw: ['conversation', 'chat', 'huihua'] },
      { path: '/messages', label: '消息审计', icon: 'list', kw: ['message', 'audit', 'xiaoxi'] },
      { path: '/ding', label: 'DING 管理', icon: 'bell', kw: ['ding', 'urgent'] },
      { path: '/groups', label: '群组与公告', icon: 'users', kw: ['group', 'notice', 'qunzu'] },
      { path: '/files', label: '云盘与文件', icon: 'folder', kw: ['file', 'drive', 'yunpan'] },
      { path: '/mail', label: '邮件服务', icon: 'mail', kw: ['mail', 'email', 'youjian'] },
    ],
  },
  {
    key: 'sys',
    label: '系统管理',
    children: [
      { path: '/users', label: '用户管理', icon: 'user', kw: ['user', 'member', 'yonghu'] },
      { path: '/org', label: '组织架构', icon: 'building', kw: ['org', 'dept', 'zuzhi'] },
      { path: '/roles', label: '角色权限', icon: 'shield', kw: ['role', 'permission', 'juese'] },
      { path: '/config', label: '系统配置', icon: 'sliders', kw: ['config', 'setting', 'peizhi'] },
    ],
  },
  {
    key: 'mon',
    label: '监控中心',
    children: [
      { path: '/online', label: '在线用户', icon: 'globe', kw: ['online', 'session', 'zaixian'] },
      { path: '/logs', label: '操作日志', icon: 'clock', kw: ['log', 'operlog', 'rizhi'] },
    ],
  },
]

const route = useRoute()
const router = useRouter()
const compact = ref(false)

/* ---------- 当前登录人：演示模式用本地身份；真实模式从 /getInfo 取，取不到只显示泛称，不编造姓名 ---------- */
const accName = ref(USE_MOCK ? '张启明' : '')
const accRole = ref(USE_MOCK ? '超级管理员' : '')

async function loadAccount() {
  if (USE_MOCK) return
  try {
    const info = await authApi.info()
    const u = (info?.user ?? {}) as Record<string, unknown>
    const nick = String(u.nickName ?? u.userName ?? u.nickname ?? '')
    if (nick) accName.value = nick
    const roles = Array.isArray(u.roles) ? (u.roles as Record<string, unknown>[]) : []
    const rn = String(roles[0]?.roleName ?? '')
    if (rn) accRole.value = rn
  } catch {
    /* 未登录或后端没这个接口：留空 */
  }
}

/* 退出登录：真实清 token / 调后端登出，再回登录页；登出接口失败也要本地退出 */
async function logout() {
  try {
    await authApi.logout()
  } finally {
    router.replace('/login')
  }
}

/* DING 角标：演示模式写死 37；真实模式按后台已发 DING 数量显示，没有就不显示 */
const dingBadge = ref(USE_MOCK ? '37' : '')

async function loadDingBadge() {
  if (USE_MOCK) return
  try {
    const list = await dingApi.list()
    dingBadge.value = list.length ? String(list.length) : ''
  } catch {
    dingBadge.value = ''
  }
}

/* ---------- 侧栏分组折叠：状态存本地，刷新后保持 ---------- */
const FOLD_KEY = 'itxinfei-im-admin.nav.folds'
const open = reactive<Record<string, boolean>>({ work: true, im: true, sys: true, mon: true })

try {
  const saved = JSON.parse(localStorage.getItem(FOLD_KEY) ?? '{}') as Record<string, boolean>
  for (const g of menu) if (typeof saved[g.key] === 'boolean') open[g.key] = saved[g.key]
} catch {
  /* 本地存储损坏就按默认全展开 */
}

function toggle(k: string) {
  const g = menu.find((x) => x.key === k)
  const holdsCurrent = g?.children.some((it) => it.path === route.path)
  // 折叠掉自己所在的分组，侧栏里就找不到当前页了，直接拦一次并说清楚
  if (open[k] && holdsCurrent) {
    toast(`当前页在「${g?.label}」里，切到别的页面再折叠`, 'info')
    return
  }
  open[k] = !open[k]
  localStorage.setItem(FOLD_KEY, JSON.stringify(open))
}

/** 进到某个页面时，它所在的分组一定要展开，否则看不到自己在哪 */
watch(
  () => route.path,
  (p) => {
    const hit = menu.find((g) => g.children.some((it) => it.path === p))
    if (hit && !open[hit.key]) {
      open[hit.key] = true
      localStorage.setItem(FOLD_KEY, JSON.stringify(open))
    }
  },
  { immediate: true },
)

/* ---------- 顶栏命令面板 ---------- */
const cmdWrap = ref<HTMLElement | null>(null)
const cmdInput = ref<HTMLInputElement | null>(null)
const cmdOpen = ref(false)
const cmdIdx = ref(0)
const kw = ref('')

const hits = computed<Hit[]>(() => {
  const q = kw.value.trim().toLowerCase()
  const all = menu.flatMap((g) =>
    g.children.map((it) => ({
      key: it.path,
      icon: it.icon,
      label: it.label,
      group: g.label,
      path: it.path,
      kw: it.kw ?? [],
    })),
  )
  if (!q) return all
  const pages = all.filter(
    (it) =>
      it.label.toLowerCase().includes(q) ||
      it.path.slice(1).toLowerCase().includes(q) ||
      it.group.toLowerCase().includes(q) ||
      it.kw.some((k) => k.includes(q)),
  )
  return [...pages, ...ents.value]
})

/* ---------- 命令面板里的实体搜索：用户 / 会话 / 群组 / 文件 ---------- */
const ents = ref<Hit[]>([])
let entSeq = 0
let entTimer: number | undefined

type Row = Record<string, unknown>

function pickRows(rows: Row[], q: string, base: string, tag: string, icon: string, group: string) {
  return rows
    .filter((r) => String(r.name ?? '').toLowerCase().includes(q))
    .slice(0, 4)
    .map((r) => {
      const name = String(r.name ?? '')
      return {
        key: `${base}-${tag}-${String(r.id ?? name)}`,
        icon,
        label: name,
        group,
        path: `${base}?q=${encodeURIComponent(name)}`,
        tag,
      } satisfies Hit
    })
}

async function searchEnts(q: string) {
  const seq = ++entSeq
  try {
    const [users, convs, groups, files] = await Promise.all([
      userApi.list(),
      conversationApi.list(),
      groupApi.list(),
      fileApi.list(),
    ])
    if (seq !== entSeq) return
    ents.value = [
      ...pickRows(users as Row[], q, '/users', '用户', 'user', '用户管理'),
      ...pickRows(convs as Row[], q, '/conversations', '会话', 'chat', '会话管理'),
      ...pickRows(groups as Row[], q, '/groups', '群组', 'users', '群组与公告'),
      ...pickRows(files as Row[], q, '/files', '文件', 'file', '云盘与文件'),
    ]
  } catch {
    // 搜索失败就当没有实体结果，不打断页面
  }
}

watch(kw, (v) => {
  cmdIdx.value = 0
  clearTimeout(entTimer)
  const q = v.trim().toLowerCase()
  if (!q) {
    entSeq++
    ents.value = []
    return
  }
  entTimer = window.setTimeout(() => void searchEnts(q), 180)
})

function onKey(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    cmdOpen.value = false
    kw.value = ''
    cmdInput.value?.blur()
    return
  }
  if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
    e.preventDefault()
    const n = hits.value.length
    if (!n) return
    cmdIdx.value = e.key === 'ArrowDown' ? (cmdIdx.value + 1) % n : (cmdIdx.value - 1 + n) % n
    return
  }
  if (e.key === 'Enter') {
    e.preventDefault()
    const h = hits.value[cmdIdx.value]
    if (h) go(h.path)
  }
}

function go(path: string) {
  cmdOpen.value = false
  kw.value = ''
  cmdInput.value?.blur()
  if (path !== route.path) router.push(path)
}

/** ⌘K / Ctrl+K 直接聚焦搜索 */
function onHot(e: KeyboardEvent) {
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    cmdInput.value?.focus()
    cmdOpen.value = true
  }
}

/** 点到面板外面就收起 */
function onDocDown(e: MouseEvent) {
  if (cmdWrap.value && !cmdWrap.value.contains(e.target as Node)) cmdOpen.value = false
}

const group = computed(() => (route.meta.group as string) ?? '工作台')
const title = computed(() => (route.meta.title as string) ?? '概览')

function syncWidth() {
  compact.value = window.innerWidth < 1280
}

onMounted(() => {
  syncWidth()
  window.addEventListener('resize', syncWidth)
  window.addEventListener('keydown', onHot)
  document.addEventListener('mousedown', onDocDown)
  void loadAccount()
  void loadDingBadge()
})
onUnmounted(() => {
  window.removeEventListener('resize', syncWidth)
  window.removeEventListener('keydown', onHot)
  document.removeEventListener('mousedown', onDocDown)
})
</script>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  background:
    radial-gradient(900px 420px at 82% -8%, color-mix(in srgb, var(--xf-purple) 10%, transparent), transparent 62%),
    radial-gradient(720px 380px at 8% 2%, color-mix(in srgb, var(--xf-brand) 8%, transparent), transparent 60%),
    var(--bg-app);
}

/* ---------- 侧栏 ---------- */
.side {
  width: var(--w-side);
  flex: none;
  display: flex;
  flex-direction: column;
  background: color-mix(in srgb, var(--xf-text-inverse) 82%, transparent);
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

.side.is-compact .nav__group + .nav__group {
  margin-top: 10px;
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

.brand__svg {
  stroke: var(--xf-text-inverse);
}

.brand__mark {
  position: relative;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--grad-brand-logo);
  box-shadow: 0 8px 20px -8px color-mix(in srgb, var(--xf-brand) 85%, transparent);
  flex: none;
  overflow: hidden;
}

.brand__mark::after {
  content: '';
  position: absolute;
  inset: -40% -40% auto auto;
  width: 76px;
  height: 76px;
  background: radial-gradient(circle, color-mix(in srgb, var(--xf-text-inverse) 55%, transparent), transparent 62%);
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
  box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--xf-text-inverse) 34%, transparent);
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
  background: color-mix(in srgb, var(--xf-brand) 6%, transparent);
  color: var(--t-1);
}

.nav__item.is-active {
  color: var(--xf-text-inverse);
  background: var(--grad-brand-logo);
  box-shadow: 0 6px 16px -8px color-mix(in srgb, var(--xf-brand) 90%, transparent);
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
  color: var(--xf-text-inverse);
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
  background: color-mix(in srgb, var(--xf-bg-soft) 90%, transparent);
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
  background: color-mix(in srgb, var(--xf-text-inverse) 72%, transparent);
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

/* ---------- 顶栏命令面板 ---------- */
.cmd {
  position: relative;
}

.cmd__in {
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

.cmd__in.is-open,
.cmd__in:focus-within {
  background: var(--xf-bg-card);
  border-color: color-mix(in srgb, var(--xf-brand) 40%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 10%, transparent);
}

.cmd__in input {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.cmd__in input::placeholder {
  color: var(--t-4);
}

.cmd__in kbd {
  font-family: inherit;
  font-size: 10px;
  color: var(--t-4);
  border: 1px solid var(--bd-1);
  border-radius: 4px;
  padding: 1px 4px;
  background: var(--xf-bg-card);
}

.cmd__clr {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--t-4);
  background: var(--bg-soft);
  cursor: pointer;
  flex: none;
}

.cmd__clr:hover {
  color: var(--t-2);
  background: var(--xf-bg-hover);
}

.cmd__panel {
  position: absolute;
  right: 0;
  top: calc(100% + 10px);
  width: 384px;
  padding: 8px;
  border-radius: var(--r-3);
  border: 1px solid var(--bd-1);
  background: var(--xf-bg-card);
  box-shadow: 0 20px 48px -20px color-mix(in srgb, var(--xf-text-primary) 28%, transparent),
    0 2px 8px color-mix(in srgb, var(--xf-text-primary) 6%, transparent);
  z-index: 40;
}

.cmd__hint {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 4px 10px 8px;
  font-size: 11px;
  color: var(--t-4);
}

.cmd__keys {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.cmd__keys kbd {
  font-family: inherit;
  font-size: 10px;
  line-height: 1;
  color: var(--t-3);
  border: 1px solid var(--bd-1);
  border-radius: 4px;
  padding: 2px 4px;
  background: var(--xf-bg-card);
}

.cmd__list {
  display: flex;
  flex-direction: column;
  gap: 2px;
  /* 每项 46 高 + 2 间距，402 会让最后一项卡在半截；382 正好 8 项整 */
  max-height: 382px;
  overflow-y: auto;
}

.cmd__list li {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 46px;
  padding: 0 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.14s;
}

.cmd__list li.is-on {
  background: var(--c-brand-50);
}

.cmd__ic {
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-soft);
  color: var(--t-3);
}

.cmd__list li.is-on .cmd__ic {
  background: var(--xf-bg-card);
  color: var(--c-brand);
}

.cmd__t {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  flex: 1;
}

.cmd__t b {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
}

.cmd__t span {
  font-size: 11px;
  color: var(--t-4);
}

.cmd__tag {
  display: inline-block;
  margin-right: 6px;
  padding: 0 5px;
  border-radius: 4px;
  background: var(--c-brand-50);
  color: var(--c-brand-600);
  font-style: normal;
  line-height: 15px;
}

.cmd__key {
  flex: none;
  font-size: 11px;
  color: var(--t-4);
}

.cmd__list li.is-on .cmd__key {
  color: var(--c-brand);
}

.cmd__empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 26px 0 22px;
  font-size: var(--fs-2);
  color: var(--t-3);
}

.cmd-enter-active,
.cmd-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.cmd-enter-from,
.cmd-leave-to {
  opacity: 0;
  transform: translateY(-6px) scale(0.98);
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
  box-shadow: 0 0 0 2px var(--xf-bg-card);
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
  .cmd__in {
    width: 180px;
  }
  .cmd__panel {
    width: 330px;
  }
  .pilot__name {
    display: none;
  }
}
</style>

