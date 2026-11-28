<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import DModal from '@/components/base/DModal.vue'
import { APPS, APPROVALS, ATTENDANCE, RECENTS, SHORTCUTS, TODOS } from '@/mock/workbench'
import type { AppItem, TodoItem } from '@/mock/workbench'
import { USE_MOCK, attendanceApi, workbenchApi } from '@/api'
import type { WorkbenchLayout } from '@/api'
import type { AttendanceStats, AttendanceToday } from '@/api/types'
import { TODAY } from '@/mock'

const router = useRouter()
const checkedOut = ref(false)
const keyword = ref('')

/* ---------- 考勤：真实模式读今日打卡 + 月度统计 ---------- */
const att = ref<AttendanceToday>({})
const attStats = ref<AttendanceStats>({})
const attBusy = ref(false)

function hhmm(value?: string): string {
  if (!value) return ''
  const m = value.match(/(\d{1,2}):(\d{2})/)
  return m ? `${m[1].padStart(2, '0')}:${m[2]}` : ''
}

function locationText(raw?: string): string {
  if (!raw) return ''
  try {
    const obj = JSON.parse(raw) as { address?: string }
    return obj.address || ''
  } catch {
    return raw
  }
}

const attMode = computed(() => {
  if (att.value.checkOutTime) return 'out'
  if (att.value.checkInTime) return 'in'
  return 'none'
})

const attTime = computed(() => {
  if (USE_MOCK) return checkedOut.value ? '18:06' : ATTENDANCE.checkIn
  return hhmm(att.value.checkOutTime) || hhmm(att.value.checkInTime) || clock
})

const attUnit = computed(() => {
  if (USE_MOCK) return checkedOut.value ? '已下班打卡' : '已上班打卡'
  return attMode.value === 'out' ? '已下班打卡' : attMode.value === 'in' ? '已上班打卡' : '尚未打卡'
})

const attLocation = computed(() => {
  if (USE_MOCK) return ATTENDANCE.location
  return locationText(att.value.checkOutLocation) || locationText(att.value.checkInLocation) ||
    (page.value.stats.online ? '在线 · 桌面端已连接' : '离线 · 桌面端未连接')
})

const punchLabel = computed(() => {
  if (USE_MOCK) return checkedOut.value ? '上班打卡' : '下班打卡'
  if (attMode.value === 'out') return '今日已完成'
  return attMode.value === 'in' ? '下班打卡' : '上班打卡'
})

const punchDisabled = computed(() => !USE_MOCK && (attBusy.value || attMode.value === 'out'))

const attHint = computed(() => {
  if (USE_MOCK) return `当前 ${clock} · 标准工时 09:00–18:00`
  if (attMode.value === 'out') {
    const late = att.value.checkOutStatus === 'EARLY' ? ' · 早退' : ''
    return `工时 ${Math.floor(Number(att.value.workMinutes ?? 0) / 60)} 小时${Math.floor(Number(att.value.workMinutes ?? 0) % 60)} 分${late}`
  }
  if (attMode.value === 'in') return `上班 ${hhmm(att.value.checkInTime)}${att.value.checkInStatus === 'LATE' ? ' · 迟到' : ' · 正常'}`
  return `当前 ${clock} · 标准工时 09:00–18:00`
})


let noticeTimer: ReturnType<typeof setTimeout> | undefined
const notice = ref('')

/** 一次性提示：没接入的功能明确说清楚，避免点了没反应被当成卡死 */
function tip(text: string): void {
  notice.value = text
  if (noticeTimer) clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => (notice.value = ''), 2400)
}

onBeforeUnmount(() => {
  if (noticeTimer) clearTimeout(noticeTimer)
})

function scrollTo(selector: string): void {
  document.querySelector(selector)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

/* ---------- 工作台自定义：显示哪些快捷操作与常用应用 ---------- */
const layout = ref<WorkbenchLayout>({ shortcuts: [], apps: [] })
const layoutOpen = ref(false)
const layoutTab = ref<'shortcuts' | 'apps'>('shortcuts')
const layoutBusy = ref(false)
const layoutDraft = ref<WorkbenchLayout>({ shortcuts: [], apps: [] })

const shownShortcuts = computed(() => {
  let list = SHORTCUTS
  if (layout.value.shortcuts.length) {
    const byKey = new Map(SHORTCUTS.map((s) => [s.key, s]))
    list = layout.value.shortcuts.map((k) => byKey.get(k)).filter((s): s is (typeof SHORTCUTS)[number] => !!s)
  }
  return list.filter((s) => hit(s.label))
})

const shownApps = computed(() => {
  let list = page.value.apps
  if (layout.value.apps.length) {
    const byKey = new Map(page.value.apps.map((a) => [a.key, a]))
    list = layout.value.apps.map((k) => byKey.get(k)).filter((a): a is AppItem => !!a)
  }
  return list.filter((a) => hit(a.name))
})

function openLayout(tab: 'shortcuts' | 'apps'): void {
  layoutTab.value = tab
  layoutDraft.value = {
    shortcuts: layout.value.shortcuts.length ? [...layout.value.shortcuts] : SHORTCUTS.map((s) => s.key),
    apps: layout.value.apps.length ? [...layout.value.apps] : page.value.apps.map((a) => a.key),
  }
  layoutOpen.value = true
}

function toggleLayoutKey(group: 'shortcuts' | 'apps', key: string): void {
  const arr = layoutDraft.value[group]
  const idx = arr.indexOf(key)
  if (idx >= 0) arr.splice(idx, 1)
  else arr.push(key)
}

function setLayoutGroup(group: 'shortcuts' | 'apps', all: boolean): void {
  layoutDraft.value[group] = all
    ? (group === 'shortcuts' ? SHORTCUTS.map((s) => s.key) : page.value.apps.map((a) => a.key))
    : []
}

async function saveLayout(): Promise<void> {
  if (layoutBusy.value) return
  if (!layoutDraft.value.shortcuts.length) {
    tip('至少保留一个快捷操作')
    layoutTab.value = 'shortcuts'
    return
  }
  layoutBusy.value = true
  try {
    await workbenchApi.saveLayout(layoutDraft.value)
    layout.value = { shortcuts: [...layoutDraft.value.shortcuts], apps: [...layoutDraft.value.apps] }
    layoutOpen.value = false
    tip('工作台布局已保存')
  } catch (e) {
    tip(e instanceof Error ? e.message : '保存失败，请稍后重试')
  } finally {
    layoutBusy.value = false
  }
}

async function resetLayout(): Promise<void> {
  if (layoutBusy.value) return
  layoutBusy.value = true
  try {
    await workbenchApi.resetLayout()
    layout.value = { shortcuts: [], apps: [] }
    layoutOpen.value = false
    tip('已恢复默认布局')
  } catch (e) {
    tip(e instanceof Error ? e.message : '重置失败，请稍后重试')
  } finally {
    layoutBusy.value = false
  }
}

/** 真实模式的数据：加载后整体替换，mock 保持常量 */
const page = ref({
  meName: '心飞',
  dept: USE_MOCK ? '心飞科技 · 产品设计部' : '心飞科技',
  stats: { todayMessages: 0, unread: 0, todoCount: 0, approvalCount: 0, conversations: 0, ding: 0, online: false },
  todos: TODOS,
  approvals: APPROVALS,
  recents: RECENTS,
  apps: APPS,
})

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '凌晨好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const now = new Date()
const clock = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`

const toneClass = (tone: string) => `tone-${tone}`

/** 快捷入口徽标：真实模式取接口计数，mock 用常量 */
function badgeOf(s: { key: string; badge?: number }): number | undefined {
  if (s.key === 'todo') return page.value.todos.length || undefined
  if (s.key === 'approval') return page.value.approvals.filter((a) => a.status !== 'done').length || undefined
  return s.badge
}

/* ---------- 搜索：应用、待办、审批、最近文档一起过滤 ---------- */
const kw = computed(() => keyword.value.trim().toLowerCase())

function hit(...parts: string[]): boolean {
  if (!kw.value) return true
  return parts.join(' ').toLowerCase().includes(kw.value)
}

const visibleTodos = computed(() => page.value.todos.filter((t) => hit(t.title, t.due)))
const visibleApprovals = computed(() => page.value.approvals.filter((a) => hit(a.title, a.from)))
const visibleRecents = computed(() => page.value.recents.filter((r) => hit(r.name, r.time)))

/* ---------- 路由跳转：有页面的直接进，没页面的明确提示 ---------- */
const SHORTCUT_ROUTE: Record<string, string> = {
  todo: '/approval',
  approval: '/approval',
  doc: '/docs',
  contacts: '/contacts',
  calendar: '/calendar',
}

const APP_ROUTE: Record<string, string> = {
  approval: '/approval',
  docs: '/docs',
  calendar: '/calendar',
  meeting: '/chat',
  hire: '/contacts',
  expense: '/approval',
  crm: '/contacts',
}

function openShortcut(key: string, label: string): void {
  if (key === 'todo') {
    scrollTo('.todo-card')
    return
  }
  if (key === 'attendance') {
    scrollTo('.att-card')
    return
  }
  if (key === 'apps') {
    scrollTo('.app-grid')
    return
  }
  const path = SHORTCUT_ROUTE[key]
  if (path) router.push(path)
  else tip(`「${label}」暂未接入桌面端`)
}

function openApproval(): void {
  router.push('/approval')
}

function openDocs(): void {
  router.push('/docs')
}

function openRecent(id: string, name: string): void {
  if (id === 'r3') router.push('/approval')
  else if (id === 'r4') router.push('/calendar')
  else if (id === 'r1' || id === 'r2') router.push('/docs')
  else tip(`「${name}」暂未接入桌面端`)
}

function openApp(key: string, name: string): void {
  if (key === 'attendance') {
    scrollTo('.att-card')
    return
  }
  if (key === 'more') {
    openLayout('apps')
    return
  }
  const path = APP_ROUTE[key]
  if (path) router.push(path)
  else tip(`「${name}」暂未接入桌面端`)
}

const isFiltering = computed(() => kw.value.length > 0)

/* ---------- 待办：新建与完成 ---------- */
const todoOpen = ref(false)
const todoSaving = ref(false)
const todoError = ref('')
const todoForm = ref({ title: '', description: '', priority: 2 })

function openTodo(): void {
  todoForm.value = { title: '', description: '', priority: 2 }
  todoError.value = ''
  todoOpen.value = true
}

async function submitTodo(): Promise<void> {
  const title = todoForm.value.title.trim()
  if (!title || todoSaving.value) return
  todoSaving.value = true
  todoError.value = ''
  try {
    const id = await workbenchApi.createTodo({
      title,
      description: todoForm.value.description.trim() || undefined,
      priority: todoForm.value.priority,
    })
    page.value.todos.unshift({
      id,
      title,
      due: todoForm.value.description.trim() || '无截止时间',
      dueShort: '新建',
      tone: todoForm.value.priority >= 3 ? 'danger' : todoForm.value.priority === 2 ? 'warning' : 'brand',
    })
    page.value.stats.todoCount = page.value.todos.length
    todoOpen.value = false
    tip('待办已创建')
  } catch (e) {
    todoError.value = e instanceof Error ? e.message : '创建失败，请稍后重试'
  } finally {
    todoSaving.value = false
  }
}

async function completeTodo(t: TodoItem): Promise<void> {
  const idx = page.value.todos.findIndex((x) => x.id === t.id)
  const removed = idx >= 0 ? page.value.todos.splice(idx, 1)[0] : null
  page.value.stats.todoCount = page.value.todos.length
  try {
    await workbenchApi.completeTodo(t.id)
    tip('已完成待办')
  } catch (e) {
    if (removed) page.value.todos.splice(idx, 0, removed)
    page.value.stats.todoCount = page.value.todos.length
    tip(e instanceof Error ? e.message : '完成失败，请稍后重试')
  }
}

/** 真实模式：上班/下班打卡，成功后重拉今日状态与月度统计 */async function punch(): Promise<void> {
  if (punchDisabled.value) return
  if (USE_MOCK) {
    checkedOut.value = !checkedOut.value
    return
  }
  attBusy.value = true
  try {
    const kind = attMode.value === 'in' ? 'out' : 'in'
    att.value = await attendanceApi.punch(kind)
    tip(kind === 'in' ? '上班打卡成功' : '下班打卡成功')
    const now = new Date()
    attStats.value = await attendanceApi.stats(now.getFullYear(), now.getMonth() + 1).catch(() => attStats.value)
  } catch (e) {
    tip(e instanceof Error ? e.message : '打卡失败，请稍后重试')
  } finally {
    attBusy.value = false
  }
}

/** 真实模式：概览 + 待办 + 待审 + 最近文档 + 应用 + 考勤 */
onMounted(async () => {
  const layoutReq = workbenchApi.layout().catch(() => null)
  if (USE_MOCK) {
    const saved = await layoutReq
    if (saved) layout.value = saved
    return
  }
  const now = new Date()
  const [pageData, today, stats, saved] = await Promise.all([
    workbenchApi.page().catch(() => null),
    attendanceApi.today().catch(() => null),
    attendanceApi.stats(now.getFullYear(), now.getMonth() + 1).catch(() => null),
    layoutReq,
  ])
  if (pageData) page.value = pageData
  if (today) att.value = today
  if (stats) attStats.value = stats
  if (saved) layout.value = saved
})
</script>

<template>
  <div class="workbench">
    <header class="view-head">
      <div class="head-main">
        <h1>工作台</h1>
        <span class="head-sub">{{ page.dept }}</span>
      </div>
      <div class="head-actions">
        <div class="search">
          <DIcon name="search" :size="14" />
          <input v-model="keyword" type="text" placeholder="搜索应用、文档、审批" aria-label="搜索工作台" />
        </div>
        <DButton size="sm" variant="secondary" @click="openLayout('shortcuts')">
          <DIcon name="settings" :size="14" />
          自定义
        </DButton>
      </div>
    </header>

    <div class="wb-body">
      <div class="wb-inner">
        <!-- 考勤卡 -->
        <section class="att-card" aria-label="考勤打卡">
          <div class="att-left">
            <div class="att-greet">{{ greeting }}，{{ page.meName }}</div>
            <div class="att-time">
              {{ attTime }}
              <span class="att-unit">{{ attUnit }}</span>
            </div>
            <div class="att-meta">
              <DIcon name="pin" :size="13" />
              {{ attLocation }}
              <span class="att-sep">·</span>
              {{ TODAY.label }} {{ TODAY.weekday }}
            </div>
          </div>

          <div class="att-action">
            <button
              class="punch-btn"
              type="button"
              :disabled="punchDisabled"
              :title="punchDisabled && !USE_MOCK ? '今日上下班均已打卡' : ''"
              @click="punch"
            >
              {{ attBusy ? '打卡中…' : punchLabel }}
            </button>
            <span class="att-hint">{{ attHint }}</span>
          </div>

          <dl v-if="USE_MOCK" class="att-stats">
            <div class="stat"><dd>{{ ATTENDANCE.late }}</dd><dt>迟到次数</dt></div>
            <div class="stat"><dd>{{ ATTENDANCE.early }}</dd><dt>早退次数</dt></div>
            <div class="stat"><dd>{{ ATTENDANCE.leaveDays }}</dd><dt>请假天数</dt></div>
          </dl>
          <dl v-else class="att-stats">
            <div class="stat"><dd>{{ attStats.attendanceDays ?? 0 }}</dd><dt>本月出勤</dt></div>
            <div class="stat"><dd>{{ attStats.lateCount ?? 0 }}</dd><dt>迟到次数</dt></div>
            <div class="stat"><dd>{{ attStats.earlyCount ?? 0 }}</dd><dt>早退次数</dt></div>
          </dl>
        </section>

        <!-- 快捷操作 -->
        <section class="card">
          <div class="card-head">
            <h2>快捷操作</h2>
            <button class="head-link" type="button" @click="openLayout('shortcuts')">编辑</button>
          </div>
          <div class="quick-grid">
            <button
              v-for="s in shownShortcuts"
              :key="s.key"
              class="quick-item"
              type="button"
              @click="openShortcut(s.key, s.label)"
            >
              <span class="quick-icon" :class="toneClass(s.tone)">
                <DIcon :name="s.icon" :size="20" />
                <span v-if="badgeOf(s)" class="quick-badge">{{ badgeOf(s) }}</span>
              </span>
              <span class="quick-label">{{ s.label }}</span>
            </button>
          </div>
        </section>

        <!-- 待办 + 审批 -->
        <div class="two-col">
          <section class="card todo-card">
            <div class="card-head">
              <h2>
                <DIcon name="check" :size="15" />
                待办事项
              </h2>
              <button class="head-link" type="button" @click="openTodo">新建</button>
            </div>
            <div class="list">
              <div v-for="t in visibleTodos" :key="t.id" class="list-item">
                <button
                  class="todo-check"
                  type="button"
                  :aria-label="`完成待办：${t.title}`"
                  @click="completeTodo(t)"
                >
                  <DIcon name="check" :size="12" />
                </button>
                <span class="dot" :class="`dot-${t.tone}`" />
                <span class="item-main">
                  <span class="item-name">{{ t.title }}</span>
                  <span class="item-sub">{{ t.due }}</span>
                </span>
                <span class="item-time">{{ t.dueShort }}</span>
              </div>
              <p v-if="!visibleTodos.length" class="list-empty">{{ isFiltering ? '没有匹配的待办' : '暂无待办' }}</p>
            </div>
          </section>

          <section class="card">
            <div class="card-head">
              <h2>
                <DIcon name="checkCircle" :size="15" />
                待我审批
              </h2>
              <button class="head-link" type="button" @click="openApproval">全部 {{ visibleApprovals.length }}</button>
            </div>
            <div class="list">
              <button
                v-for="a in visibleApprovals"
                :key="a.id"
                class="list-item"
                type="button"
                @click="openApproval"
              >
                <span class="dot" :class="a.status === 'done' ? 'dot-success' : 'dot-warning'" />
                <span class="item-main">
                  <span class="item-name">{{ a.title }}</span>
                  <span class="item-sub">{{ a.from }}</span>
                </span>
                <span class="item-time" :class="{ done: a.status === 'done' }">{{ a.agoShort }}</span>
              </button>
              <p v-if="!visibleApprovals.length" class="list-empty">{{ isFiltering ? '没有匹配的审批' : '暂无待审批' }}</p>
            </div>
          </section>
        </div>

        <!-- 最近使用 -->
        <section class="card">
          <div class="card-head">
            <h2>最近使用</h2>
            <button class="head-link" type="button" @click="openDocs">更多</button>
          </div>
          <div class="recent-grid">
            <button
              v-for="r in visibleRecents"
              :key="r.id"
              class="recent-item"
              type="button"
              @click="openRecent(r.id, r.name)"
            >
              <span class="recent-icon" :class="toneClass(r.tone)">
                <DIcon :name="r.icon" :size="16" />
              </span>
              <span class="recent-main">
                <span class="recent-name ellipsis">{{ r.name }}</span>
                <span class="recent-time">{{ r.time }}</span>
              </span>
            </button>
            <p v-if="!visibleRecents.length" class="list-empty">{{ isFiltering ? '没有匹配的文档' : '暂无最近文档' }}</p>
          </div>
        </section>

        <!-- 常用应用 -->
        <section class="card">
          <div class="card-head">
            <h2>常用应用</h2>
            <span class="head-tools">
              <button class="head-link" type="button" @click="openLayout('apps')">编辑</button>
              <button class="head-link" type="button" @click="openLayout('apps')">管理</button>
            </span>
          </div>
          <div class="app-grid">
            <button
              v-for="a in shownApps"
              :key="a.key"
              class="app-item"
              type="button"
              @click="openApp(a.key, a.name)"
            >
              <span class="app-icon" :class="toneClass(a.tone)">
                <DIcon :name="a.icon" :size="18" />
              </span>
              <span class="app-name">{{ a.name }}</span>
            </button>
            <p v-if="!shownApps.length" class="list-empty">{{ isFiltering ? '没有匹配的应用' : '暂无常用应用' }}</p>
          </div>
        </section>
      </div>
    </div>
    <DModal v-model="layoutOpen" title="自定义工作台" :width="620">
      <div class="layout-tabs" role="tablist">
        <button
          class="layout-tab"
          :class="{ active: layoutTab === 'shortcuts' }"
          type="button"
          role="tab"
          :aria-selected="layoutTab === 'shortcuts'"
          @click="layoutTab = 'shortcuts'"
        >
          快捷操作
        </button>
        <button
          class="layout-tab"
          :class="{ active: layoutTab === 'apps' }"
          type="button"
          role="tab"
          :aria-selected="layoutTab === 'apps'"
          @click="layoutTab = 'apps'"
        >
          常用应用
        </button>
      </div>
      <div class="layout-toolbar">
        <span>{{ layoutTab === 'shortcuts' ? '勾选要显示的快捷操作' : '勾选要显示的常用应用' }}</span>
        <button class="head-link" type="button" @click="setLayoutGroup(layoutTab, true)">全选</button>
        <button class="head-link" type="button" @click="setLayoutGroup(layoutTab, false)">清空</button>
      </div>
      <div v-if="layoutTab === 'shortcuts'" class="layout-grid">
        <label v-for="s in SHORTCUTS" :key="s.key" class="layout-item">
          <input
            type="checkbox"
            :checked="layoutDraft.shortcuts.includes(s.key)"
            @change="toggleLayoutKey('shortcuts', s.key)"
          />
          <span class="layout-icon" :class="toneClass(s.tone)">
            <DIcon :name="s.icon" :size="16" />
          </span>
          <span>{{ s.label }}</span>
        </label>
      </div>
      <div v-else class="layout-grid">
        <label v-for="a in page.apps" :key="a.key" class="layout-item">
          <input
            type="checkbox"
            :checked="layoutDraft.apps.includes(a.key)"
            @change="toggleLayoutKey('apps', a.key)"
          />
          <span class="layout-icon" :class="toneClass(a.tone)">
            <DIcon :name="a.icon" :size="16" />
          </span>
          <span>{{ a.name }}</span>
        </label>
        <p v-if="!page.apps.length" class="list-empty">暂无可配置的应用</p>
      </div>
      <p class="layout-hint">取消勾选的项目会从工作台隐藏，随时可以再打开。</p>
      <template #footer>
        <DButton variant="secondary" :disabled="layoutBusy" @click="resetLayout">恢复默认</DButton>
        <DButton variant="secondary" @click="layoutOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="layoutBusy" @click="saveLayout">
          {{ layoutBusy ? '保存中…' : '保存' }}
        </DButton>
      </template>
    </DModal>
    <DModal v-model="todoOpen" title="新建待办" :width="460">
      <div class="todo-form">
        <label class="todo-field">
          <span>标题</span>
          <input v-model="todoForm.title" type="text" maxlength="60" placeholder="要做什么" />
        </label>
        <label class="todo-field">
          <span>描述</span>
          <textarea v-model="todoForm.description" rows="3" maxlength="200" placeholder="补充说明（可选）" />
        </label>
        <label class="todo-field">
          <span>优先级</span>
          <select v-model.number="todoForm.priority">
            <option :value="1">低</option>
            <option :value="2">中</option>
            <option :value="3">高</option>
          </select>
        </label>
        <p v-if="todoError" class="todo-error">{{ todoError }}</p>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="todoOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!todoForm.title.trim() || todoSaving" @click="submitTodo">
          {{ todoSaving ? '创建中…' : '创建' }}
        </DButton>
      </template>
    </DModal>
    <div v-if="notice" class="wb-notice" role="status">{{ notice }}</div>
  </div>
</template>

<style scoped>
.workbench {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--dt-bg-body);
  overflow: hidden;
}

.wb-notice {
  position: fixed;
  left: 50%;
  bottom: var(--dt-space-5);
  z-index: 30;
  transform: translateX(-50%);
  max-width: 420px;
  padding: var(--dt-space-2) var(--dt-space-4);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-2);
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-sm);
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
  padding: 0 var(--dt-space-5);
  background: var(--dt-bg-card);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-main {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
}

.head-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-actions {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
}

.search {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 240px;
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.search:focus-within {
  background: var(--dt-bg-card);
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-xs);
}
.wb-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-4) var(--dt-space-5) var(--dt-space-6);
}

/* 内容按 1120 上限居中，宽屏不留过大空白 */
.wb-inner {
  width: 100%;
  max-width: 1120px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

/* ---------- 空态 ---------- */
.list-empty {
  margin: 0;
  padding: var(--dt-space-5) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  text-align: center;
}

/* ---------- 考勤卡 ---------- */
.att-card {
  display: flex;
  align-items: center;
  gap: var(--dt-space-5);
  padding: var(--dt-space-4) var(--dt-space-5);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-primary);
}

.att-left {
  flex: 1;
  min-width: 0;
}

.att-greet {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.att-time {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: var(--dt-space-1) var(--dt-space-2);
  min-width: 0;
  margin-top: 2px;
  font-size: 28px;
  font-weight: var(--dt-fw-semibold);
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.2px;
  line-height: var(--dt-lh-tight);
  color: var(--dt-text-primary);
}

.att-unit {
  flex-shrink: 0;
  white-space: nowrap;
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-regular);
  color: var(--dt-text-secondary);
}

.att-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--dt-space-1);
  min-width: 0;
  margin-top: var(--dt-space-2);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

/* 地址可能很长，允许在自身处折行而不是把整条 meta 顶出卡片 */
.att-meta svg {
  flex-shrink: 0;
}

.att-sep {
  color: var(--dt-text-tertiary);
}

.att-action {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.punch-btn {
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-5);
  border-radius: var(--dt-radius-md);
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-medium);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.punch-btn:hover {
  background: var(--dt-brand-hover);
}

.punch-btn:active {
  background: var(--dt-brand-active);
}

.punch-btn:disabled {
  background: var(--dt-bg-hover);
  color: var(--dt-text-tertiary);
  cursor: not-allowed;
}

.att-hint {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.att-stats {
  display: flex;
  flex-shrink: 0;
  padding-left: var(--dt-space-5);
  border-left: 1px solid var(--dt-border-light);
}

.stat {
  width: 72px;
  text-align: center;
}

.stat dd {
  font-size: var(--dt-fs-xl);
  font-weight: var(--dt-fw-semibold);
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
  color: var(--dt-text-primary);
}

.stat dt {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

/* 窄窗：统计从右侧竖排改到底部整行居中，把横向空间还给时间/地址 */
@media (max-width: 900px) {
  .att-card {
    flex-wrap: wrap;
  }

  .att-stats {
    flex-basis: 100%;
    justify-content: center;
    padding: var(--dt-space-3) 0 0;
    margin-top: var(--dt-space-4);
    border-left: none;
    border-top: 1px solid var(--dt-border-light);
  }
}

/* ---------- 通用卡片 ---------- */
.card {
  padding: var(--dt-space-4) var(--dt-space-5);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border-light);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--dt-space-3);
}

.card-head h2 {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
}

.card-head h2 svg {
  color: var(--dt-text-secondary);
}

.head-link {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-link:hover {
  color: var(--dt-brand);
}

.head-tools {
  display: inline-flex;
  gap: var(--dt-space-3);
}

/* ---------- 快捷操作 ---------- */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: var(--dt-space-2);
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--dt-space-2) 0;
  border-radius: var(--dt-radius-lg);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.quick-item:hover {
  background: var(--dt-bg-hover);
}

.quick-icon {
  position: relative;
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: var(--dt-radius-lg);
}

.quick-badge {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-danger);
  color: var(--dt-text-inverse);
  font-size: 10px;
  line-height: 16px;
  text-align: center;
  border: 1px solid var(--dt-bg-card);
}

.quick-label {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

/* ---------- 双列 ---------- */
.two-col {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-4);
  align-items: start;
}

/* 待办完成按钮：小圆环，点一下即完成 */
.todo-check {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-full);
  color: var(--dt-text-tertiary);
}

.todo-check:hover {
  border-color: var(--dt-brand);
  color: var(--dt-brand);
}

/* 自定义工作台：两档开关 + 勾选网格 */
.layout-tabs {
  display: flex;
  gap: var(--dt-space-1);
  padding: 3px;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-body);
}

.layout-tab {
  flex: 1;
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

.layout-tab.active {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
  box-shadow: var(--dt-shadow-1);
}

.layout-toolbar {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  margin: var(--dt-space-3) 0 var(--dt-space-2);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.layout-toolbar span {
  flex: 1;
}

.layout-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--dt-space-2);
  max-height: 320px;
  overflow-y: auto;
}

.layout-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: var(--dt-space-2);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-sm);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  cursor: pointer;
}

.layout-item:has(input:checked) {
  border-color: var(--dt-brand);
  background: var(--dt-brand-light);
}

.layout-item input {
  accent-color: var(--dt-brand);
}

.layout-icon {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-sm);
}

.layout-hint {
  margin-top: var(--dt-space-3);
  font-size: 12px;
  color: var(--dt-text-tertiary);
}

.todo-form {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-3);
}

.todo-field {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.todo-field input,
.todo-field textarea,
.todo-field select {
  width: 100%;
  padding: var(--dt-space-2) var(--dt-space-3);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-panel);
  color: var(--dt-text-primary);
  font-family: inherit;
  font-size: var(--dt-fs-sm);
}

.todo-field textarea {
  resize: vertical;
  line-height: 1.6;
}

.todo-field input:focus,
.todo-field textarea:focus,
.todo-field select:focus {
  border-color: var(--dt-brand);
  outline: none;
}

.todo-error {
  font-size: var(--dt-fs-sm);
  color: var(--dt-danger);
}

.list {
  display: flex;
  flex-direction: column;
}

.list-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  width: 100%;
  padding: 10px var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-md);
  text-align: left;
  border-bottom: 1px solid var(--dt-border-light);
}

.list-item:last-child {
  border-bottom: none;
}

.list-item:hover {
  background: var(--dt-bg-hover);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: var(--dt-radius-full);
  flex-shrink: 0;
}

.item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.item-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.item-sub {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.item-time {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.item-time.done {
  color: var(--dt-success);
}

/* ---------- 最近使用 ---------- */
.recent-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-2) var(--dt-space-4);
}

.recent-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.recent-item:hover {
  background: var(--dt-bg-hover);
}

.recent-icon {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: var(--dt-radius-lg);
  flex-shrink: 0;
}

.recent-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.recent-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.recent-time {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

/* ---------- 应用 ---------- */
.app-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--dt-space-2);
}

.app-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--dt-space-3) 0 var(--dt-space-2);
  border-radius: var(--dt-radius-lg);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.app-item:hover {
  background: var(--dt-bg-hover);
}

.app-icon {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: var(--dt-radius-lg);
}

.app-icon.tone-dashed {
  border: 1px dashed var(--dt-border);
  color: var(--dt-text-secondary);
}

.app-name {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

/* ---------- 色调 ---------- */
.tone-brand {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}
.tone-warning {
  background: var(--dt-warning-light);
  color: var(--dt-warning);
}
.tone-success {
  background: var(--dt-success-light);
  color: var(--dt-success);
}
.tone-purple {
  background: var(--dt-purple-light);
  color: var(--dt-purple);
}
.tone-brown {
  background: var(--dt-brown-light);
  color: var(--dt-brown);
}
.tone-pink {
  background: var(--dt-pink-light);
  color: var(--dt-pink);
}

/* 列表圆点用实色，不带浅底色 */
.dot-brand {
  background: var(--dt-brand);
}
.dot-warning {
  background: var(--dt-warning);
}
.dot-success {
  background: var(--dt-success);
}
.dot-danger {
  background: var(--dt-danger);
}
</style>
