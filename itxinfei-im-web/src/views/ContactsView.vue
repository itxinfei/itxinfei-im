<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUiStore } from '@/store'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import { COMPANY, DEPARTMENTS, MY_GROUPS, type Department, type Person } from '@/mock/org'
import { sessions } from '@/mock'
import { USE_MOCK, chatApi, contactApi } from '@/api'
type Tab = 'org' | 'groups'
type GroupCard = (typeof MY_GROUPS)[number]
const tab = ref<Tab>('org')
const keyword = ref('')

/**
 * 部门树 / 群组 / 全员：真实模式初值为空，接口回来再整体填充；
 * 只有演示模式（VITE_USE_MOCK=true）才用本地常量当首屏数据。
 */
const depts = ref<Department[]>(USE_MOCK ? [...DEPARTMENTS] : [])
const groups = ref<GroupCard[]>(USE_MOCK ? [...MY_GROUPS] : [])
const contactsLoading = ref(false)
const contactsError = ref('')
const allPeople = computed<Person[]>(() => depts.value.flatMap((d) => d.people))

/** 公司人数：mock 用常量，真实模式按去重后的人员计 */
const companyTotal = computed(() =>
  USE_MOCK ? COMPANY.total : new Set(allPeople.value.map((p) => p.id)).size,
)

/** 当前查看的部门：决定中间列表与标题口径 */
const ALL_DEPT = '全部成员'
/** 真实模式未选中部门前，先停在「全部成员」，加载完成后 onMounted 再切到第一个部门 */
const activeDept = ref(USE_MOCK ? DEPARTMENTS[0].name : ALL_DEPT)

const department = computed(() => depts.value.find((d) => d.name === activeDept.value))

/** 点部门行 = 切到该部门；左栏只做目录，人员统一在右侧列表里看 */
function setDept(name: string) {
  activeDept.value = name
  const pool = name === ALL_DEPT ? allPeople.value : depts.value.find((x) => x.name === name)?.people
  const first = pool?.[0]
  if (first && !pool?.some((p) => p.id === selected.value?.id)) selected.value = first
}

/**
 * 右侧资料卡的当前选中人员。真实模式无数据时是空对象占位（id 为空串），
 * 由 hasSelected 控制不渲染——宁可空着也不放一个假人。
 */
const EMPTY_PERSON: Person = {
  name: '',
  title: '',
  dept: '',
  id: '',
  email: '',
  phone: '',
  station: '',
  reportsTo: '',
  online: false,
  avatar: '',
}
const selected = ref<Person>(USE_MOCK ? DEPARTMENTS[0].people[0] : { ...EMPTY_PERSON })
const hasSelected = computed(() => Boolean(selected.value.id))

function selectPerson(p: Person) {
  selected.value = p
}

const results = computed<Person[]>(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return []
  return allPeople.value.filter(
    (p) =>
      p.name.toLowerCase().includes(k) ||
      p.title.toLowerCase().includes(k) ||
      p.dept.toLowerCase().includes(k) ||
      p.id.toLowerCase().includes(k),
  )
})

/** 中间列表口径：搜索 > 当前部门 > 全部成员 */
const listPeople = computed<Person[]>(() => {
  if (keyword.value) return results.value
  if (activeDept.value === ALL_DEPT) return allPeople.value
  return department.value?.people ?? []
})

const viewTitle = computed(() =>
  tab.value === 'groups' ? '我的群组' : keyword.value ? '搜索结果' : activeDept.value,
)

const viewCount = computed(() =>
  tab.value === 'groups' ? `${groups.value.length} 个群` : `${listPeople.value.length} 人`,
)

/* 群组 tab：左栏只做群列表，右侧只展示当前选中的群，不再两处都铺一遍群卡片 */
const activeGroup = ref<GroupCard | undefined>(MY_GROUPS[0])

function selectGroup(g: GroupCard) {
  activeGroup.value = g
}

/* 群组卡片 → 直接进入会话 */
const router = useRouter()
const uiStore = useUiStore()

/** 进群：演示模式用本地会话；真实模式按群名在真实会话列表里找，找不到就只跳页不编造 id */
async function enterGroup(name: string) {
  if (USE_MOCK) {
    const s = sessions.find((x) => x.name === name)
    if (s) uiStore.setActiveSession(s.id)
  } else {
    try {
      const list = await chatApi.conversations()
      const hit = list.find((x) => x.group && x.name === name)
      if (hit) uiStore.setActiveSession(hit.id)
    } catch (e) {
      console.warn('[contacts] 查找群会话失败', e)
    }
  }
  router.push('/chat')
}

/* ---------- 联系人操作 ---------- */
let noticeTimer: ReturnType<typeof setTimeout> | undefined
const notice = ref('')
const messaging = ref(false)

function tip(text: string): void {
  notice.value = text
  if (noticeTimer) clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => (notice.value = ''), 2400)
}

onBeforeUnmount(() => {
  if (noticeTimer) clearTimeout(noticeTimer)
})

/** 发消息：已有会话直接定位；没有则按联系人用户 ID 新建单聊，不再停在提示上 */
async function messagePerson(person: Person): Promise<void> {
  if (messaging.value) return
  messaging.value = true
  try {
    let sessionId = ''
    if (USE_MOCK) {
      sessionId = sessions.find((s) => !s.group && s.name === person.name)?.id ?? ''
    } else {
      const list = await chatApi.conversations()
      sessionId = list.find((s) => !s.group && s.name === person.name)?.id ?? ''
    }
    if (!sessionId) {
      const created = await chatApi.create({ type: 'PRIVATE', targetId: person.id })
      sessionId = created.id
    }
    uiStore.setActiveSession(sessionId)
    router.push('/chat')
  } catch (e) {
    console.warn('[contacts] 发起会话失败', e)
    tip(e instanceof Error ? e.message : '发起会话失败，请稍后重试')
  } finally {
    messaging.value = false
  }
}

/** 搜索命中时把命中部门自动展开 */
const visibleDepts = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return depts.value
  const hit = new Set(results.value.map((p) => p.dept))
  return depts.value.filter((d) => hit.has(d.name) || d.name.toLowerCase().includes(k))
})

/** 真实后端模式：拉部门树 + 各部门成员 + 我的群组。失败保持空态，不回落演示数据 */
async function loadPage(): Promise<void> {
  if (USE_MOCK) return
  contactsLoading.value = true
  contactsError.value = ''
  try {
    const page = await contactApi.page()
    depts.value = page.departments
    groups.value = page.groups

    const first = page.departments[0]
    activeDept.value = first?.name ?? ALL_DEPT

    const firstPerson = page.departments.flatMap((d) => d.people)[0]
    if (firstPerson) selected.value = firstPerson
    activeGroup.value = page.groups[0]
  } catch {
    depts.value = []
    groups.value = []
    contactsError.value = '通讯录加载失败'
  } finally {
    contactsLoading.value = false
  }
}

onMounted(loadPage)
</script>

<template>
  <div class="contacts-view">
    <!-- L2 -->
    <aside class="l2-panel">
      <div class="l2-seg" role="tablist" aria-label="通讯录视图">
        <button
          v-for="t in [
            { key: 'org' as Tab, label: '组织架构' },
            { key: 'groups' as Tab, label: '我的群组' },
          ]"
          :key="t.key"
          class="seg-btn"
          :class="{ active: tab === t.key }"
          type="button"
          role="tab"
          :aria-selected="tab === t.key"
          @click="tab = t.key"
        >
          {{ t.label }}
        </button>
      </div>

      <div class="search">
        <DIcon name="search" :size="14" />
        <input v-model="keyword" type="text" placeholder="搜索姓名、部门、工号" aria-label="搜索通讯录" />
        <button v-if="keyword" class="clear" type="button" aria-label="清空搜索" @click="keyword = ''">
          <DIcon name="close" :size="12" />
        </button>
      </div>

      <div class="tree">
        <template v-if="tab === 'org'">
          <div class="company">
            <span class="company-icon"><DIcon name="building" :size="14" /></span>
            <span class="company-name">{{ COMPANY.name }}</span>
            <span class="company-count">{{ companyTotal }} 人</span>
          </div>

          <button
            v-if="!keyword"
            class="dept-row all-row"
            :class="{ active: activeDept === ALL_DEPT }"
            type="button"
            @click="setDept(ALL_DEPT)"
          >
            <DIcon name="users" :size="14" />
            <span class="dept-name">全部成员</span>
            <span class="dept-count">{{ allPeople.length }}人</span>
          </button>

          <div v-for="d in visibleDepts" :key="d.name" class="dept">
            <button
              class="dept-row"
              :class="{ active: activeDept === d.name }"
              type="button"
              @click="setDept(d.name)"
            >
              <DIcon name="folder" :size="14" />
              <span class="dept-name ellipsis">{{ d.name }}</span>
              <span class="dept-count">{{ d.people.length }}人</span>
            </button>
          </div>
        </template>

        <div v-else class="group-list">
          <button
            v-for="g in groups"
            :key="g.name"
            class="group-row"
            :class="{ active: activeGroup?.name === g.name }"
            type="button"
            @click="selectGroup(g)"
          >
            <DAvatar :name="g.name" size="md" square />
            <span class="group-main">
              <span class="group-name ellipsis">{{ g.name }}</span>
              <span class="group-desc ellipsis">{{ g.members }} 人 · {{ g.desc }}</span>
            </span>
            <span v-if="g.unread" class="badge">{{ g.unread > 99 ? '99+' : g.unread }}</span>
          </button>
        </div>
      </div>
    </aside>

    <!-- L3 -->
    <main class="l3">
      <header class="view-head">
        <div class="head-main">
          <h1>{{ viewTitle }}</h1>
          <span class="head-sub">{{ viewCount }}</span>
        </div>
        <div class="head-actions">
          <DButton size="sm" variant="secondary">
            <DIcon name="plus" :size="14" />
            邀请成员
          </DButton>
          <DButton size="sm" variant="primary">
            <DIcon name="message" :size="14" />
            发起群聊
          </DButton>
        </div>
      </header>

      <!-- 群组详情：左栏选群，右侧只看当前群，不再把同一组群卡片铺两遍 -->
      <div v-if="tab === 'groups'" class="group-detail">
        <section v-if="activeGroup" class="gd-hero">
          <DAvatar :name="activeGroup.name" size="xl" square />
          <div class="gd-main">
            <h2 class="gd-name">{{ activeGroup.name }}</h2>
            <p class="gd-meta">{{ activeGroup.members }} 人 · {{ activeGroup.desc }}</p>
            <span v-if="activeGroup.unread" class="gd-unread">{{ activeGroup.unread }} 条未读</span>
          </div>
          <DButton size="sm" variant="primary" @click="enterGroup(activeGroup.name)">
            <DIcon name="message" :size="14" />
            进入群聊
          </DButton>
        </section>

        <section v-if="activeGroup" class="gd-members">
          <div class="gd-section-head">
            <span class="gd-section-title">群成员</span>
            <span class="gd-section-meta">{{ activeGroup.members }} 人</span>
          </div>
          <div class="gd-people">
            <div v-for="name in activeGroup.people ?? []" :key="name" class="gd-person">
              <DAvatar :name="name" size="md" />
              <span class="gd-person-name ellipsis">{{ name }}</span>
            </div>
            <div v-if="activeGroup.members > (activeGroup.people?.length ?? 0)" class="gd-person gd-person--more">
              <span class="gd-more-count">+{{ activeGroup.members - (activeGroup.people?.length ?? 0) }}</span>
              <span class="gd-person-name">更多成员</span>
            </div>
          </div>
        </section>

        <p class="gd-hint">从左侧选择其他群；完整成员名单在群聊内查看。</p>
      </div>

      <div v-else class="table-wrap">
        <div class="table-inner">
          <div class="table-head">
            <span>姓名</span>
            <span>职位</span>
            <span>部门</span>
            <span class="phone">手机</span>
            <span class="op">操作</span>
          </div>
          <div
            v-for="p in listPeople"
            :key="p.id"
            class="row"
            :class="{ active: selected.id === p.id }"
            role="button"
            tabindex="0"
            @click="selectPerson(p)"
            @keydown.enter="selectPerson(p)"
          >
            <span class="cell-name">
              <DAvatar :name="p.name" :src="p.avatar" size="md" :online="p.online" />
              <span class="name-wrap">
                <span class="person-name">{{ p.name }}</span>
                <span class="person-id">{{ p.id }}</span>
              </span>
            </span>
            <span class="cell-title">{{ p.title }}</span>
            <span class="cell-dept">{{ p.dept }}</span>
            <span class="cell-phone">{{ p.phone }}</span>
            <span class="cell-op">
              <button class="mini-btn" type="button" title="发消息" aria-label="发消息" @click.stop="messagePerson(p)">
                <DIcon name="message" :size="15" />
              </button>
              <button class="mini-btn" type="button" title="语音通话暂未开放" aria-label="语音通话" disabled>
                <DIcon name="phone" :size="15" />
              </button>
            </span>
          </div>

          <div v-if="keyword && !results.length" class="empty">
            <div class="empty-icon"><DIcon name="search" :size="28" /></div>
            <p>没有匹配 “{{ keyword }}” 的成员</p>
          </div>

          <p v-if="contactsLoading" class="list-empty">正在加载通讯录…</p>
          <p v-else-if="contactsError" class="list-empty">{{ contactsError }}</p>
          <div v-else-if="!listPeople.length && !keyword" class="empty">
            <div class="empty-icon"><DIcon name="users" :size="28" /></div>
            <p>暂无成员数据</p>
          </div>
        </div>
      </div>
    </main>

    <!-- 详情（只在组织架构 tab 且已选中人员时出现；群组 tab 右侧是群详情） -->
    <aside v-if="tab === 'org' && hasSelected" class="detail">
      <div class="profile">
        <DAvatar :name="selected.name" :src="selected.avatar" size="xl" :online="selected.online" />
        <div class="profile-name">{{ selected.name }}</div>
        <div class="profile-title">{{ selected.title }} · {{ selected.dept }}</div>
        <div class="profile-badge" :class="{ offline: !selected.online }">
          <span class="dot" :class="{ off: !selected.online }" />
          {{ selected.online ? '在线' : '离线' }}
        </div>
        <div class="profile-actions">
          <DButton variant="primary" block :loading="messaging" @click="messagePerson(selected)">
            <DIcon name="message" :size="15" />
            发消息
          </DButton>
          <DButton variant="secondary" block disabled title="视频通话暂未开放">
            <DIcon name="video" :size="15" />
            视频通话
          </DButton>
        </div>
        <p class="action-hint">视频通话暂未开放</p>
      </div>

      <dl class="info">
        <div class="info-row"><dt>部门</dt><dd>{{ selected.dept || '—' }}</dd></div>
        <div class="info-row"><dt>工号</dt><dd>{{ selected.id || '—' }}</dd></div>
        <div class="info-row"><dt>手机</dt><dd>{{ selected.phone || '—' }}</dd></div>
        <div class="info-row"><dt>邮箱</dt><dd class="ellipsis" :title="selected.email">{{ selected.email || '—' }}</dd></div>
        <div class="info-row"><dt>工位</dt><dd>{{ selected.station || '—' }}</dd></div>
        <div class="info-row"><dt>汇报给</dt><dd>{{ selected.reportsTo || '—' }}</dd></div>
      </dl>

      <section class="side-block">
        <div class="sb-title">所在部门</div>
        <button class="sb-dept" type="button" @click="setDept(selected.dept)">
          <span class="sb-icon"><DIcon name="folder" :size="14" /></span>
          <span class="sb-main">
            <span class="sb-name">{{ selected.dept }}</span>
            <span class="sb-meta">{{ depts.find((d) => d.name === selected.dept)?.people.length ?? 0 }} 人<template v-if="depts.find((d) => d.name === selected.dept)?.head"> · 负责人 {{ depts.find((d) => d.name === selected.dept)?.head }}</template></span>
          </span>
          <DIcon class="sb-arrow" name="chevronRight" :size="14" />
        </button>
        <!-- 共同群组没有真实接口，只在演示模式出现，避免假群名混进真实资料卡 -->
        <template v-if="USE_MOCK">
          <div class="sb-title">共同群组</div>
          <div class="sb-groups">
            <span class="sb-chip">产品需求评审群</span>
            <span class="sb-chip">技术架构组</span>
            <span class="sb-chip">全员大群</span>
          </div>
        </template>
      </section>
    </aside>
    <div v-if="notice" class="contacts-notice" role="status">{{ notice }}</div>
  </div>
</template>

<style scoped>
.contacts-view {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100%;
  overflow: hidden;
  background: var(--dt-bg-body);
}

/* ----- L2 ----- */
.l2-panel {
  /* 左栏只做目录，240 足够放下五级部门名，把宽度让给中间列表和右侧资料 */
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-panel);
  border-right: 1px solid var(--dt-border-light);
}

.l2-seg {
  display: flex;
  gap: var(--dt-space-1);
  padding: var(--dt-space-3) var(--dt-space-3) 0;
}

.seg-btn {
  flex: 1;
  height: var(--dt-control-h-sm);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

.seg-btn:hover {
  background: var(--dt-bg-hover);
}

.seg-btn.active {
  background: var(--dt-bg-card);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
  box-shadow: var(--dt-shadow-1);
}

.search {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h);
  margin: var(--dt-space-2) var(--dt-space-3) var(--dt-space-3);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.search:focus-within {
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

.clear {
  display: grid;
  place-items: center;
  width: 16px;
  height: 16px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border);
  color: var(--dt-text-secondary);
}

.tree {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--dt-space-2) var(--dt-space-4);
}

.company {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: var(--dt-space-2) var(--dt-space-2);
  margin-bottom: var(--dt-space-1);
  font-size: var(--dt-fs-xs);
}

.company-icon {
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.company-name {
  flex: 1;
  min-width: 0;
  font-weight: var(--dt-fw-medium);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.company-count {
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  flex-shrink: 0;
}

.dept-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  height: 34px;
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
  text-align: left;
}

.dept-row:hover {
  background: var(--dt-bg-hover);
}

/* 左栏只标当前目录：浅品牌底 + 品牌文字，不复制一套人员列表 */
.dept-row.active {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.dept-row.active .dept-count {
  color: var(--dt-brand);
}

.all-row {
  margin-bottom: var(--dt-space-1);
}

.arrow {
  color: var(--dt-text-secondary);
  transition: transform var(--dt-duration-fast) var(--dt-ease);
  flex-shrink: 0;
}

.arrow.open {
  transform: rotate(90deg);
}

.dept-name {
  flex: 1;
  min-width: 0;
}

.dept-count {
  color: var(--dt-text-tertiary);
  flex-shrink: 0;
}

.group-list {
  padding-top: var(--dt-space-1);
}

.group-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  padding: var(--dt-space-2) var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.group-row:hover {
  background: var(--dt-bg-hover);
}

.group-row.active {
  background: var(--dt-brand-light);
}

.group-row.active .group-name {
  color: var(--dt-brand);
}

.group-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.group-name {
  font-size: var(--dt-fs-xs);
}

.group-desc {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.badge {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-unread);
  color: var(--dt-text-inverse);
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  flex-shrink: 0;
}

/* ----- L3 ----- */
.l3 {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
  padding: 0 var(--dt-space-5);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-main {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
  white-space: nowrap;
}

.head-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-actions {
  display: flex;
  gap: var(--dt-space-2);
}
.table-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--dt-space-5);
  scrollbar-gutter: stable;
}

/* 表头与数据行共用同一宽度基准，避免滚动条占位造成列错位 */
.table-inner {
  min-height: 100%;
}

.table-head,
.row {
  display: grid;
  grid-template-columns: minmax(150px, 1.3fr) minmax(90px, 1fr) minmax(90px, 1fr) minmax(120px, 1.1fr) 76px;
  align-items: center;
  gap: var(--dt-space-3);
}

.table-head {
  position: sticky;
  top: 0;
  z-index: var(--dt-z-sticky);
  height: 40px;
  width: 100%;
  /* 与数据行保持同一盒模型，否则 grid 列宽会差出 padding 的宽度 */
  padding: 0 var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  background: var(--dt-bg-card);
  border-bottom: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.table-head .op {
  text-align: right;
}

.row {
  width: 100%;
  height: 64px;
  padding: 0 var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-lg);
  text-align: left;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  border-bottom: 1px solid var(--dt-border-light);
  cursor: pointer;
}

.row:hover {
  background: var(--dt-bg-hover);
}

.row.active {
  background: var(--dt-bg-active);
}

.cell-name {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  min-width: 0;
}

.name-wrap {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.person-name {
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-medium);
  font-size: var(--dt-fs-base);
}

.person-id {
  font-size: 11px;
  color: var(--dt-text-secondary);
  font-family: var(--dt-font-mono);
}

.cell-title,
.cell-dept,
.cell-phone {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.cell-phone {
  font-family: var(--dt-font-mono);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.cell-op {
  display: flex;
  justify-content: flex-end;
  gap: var(--dt-space-1);
}

.mini-btn {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
}

.mini-btn:hover {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.mini-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.mini-btn:disabled:hover {
  background: transparent;
  color: var(--dt-text-secondary);
}

.empty {
  padding: var(--dt-space-8) 0;
  text-align: center;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

/* 加载 / 错误提示：真实模式拉接口期间占位，不显示演示数据 */
.list-empty {
  margin: 0;
  padding: var(--dt-space-5) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  text-align: center;
}

.empty-icon {
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  margin: 0 auto var(--dt-space-3);
  border-radius: var(--dt-radius-2xl);
  background: var(--dt-bg-panel);
  color: var(--dt-text-tertiary);
}

/* ----- 详情 ----- */
.detail {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-left: 1px solid var(--dt-border-light);
}

.profile {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--dt-space-1);
  padding: var(--dt-space-6) var(--dt-space-5) var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.profile-name {
  margin-top: var(--dt-space-2);
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
}

.profile-title {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.profile-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--dt-success);
}

.profile-badge .dot {
  width: 6px;
  height: 6px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-success);
}

.profile-badge .off {
  background: var(--dt-text-tertiary);
}

.profile-badge.offline {
  color: var(--dt-text-secondary);
}

.profile-actions {
  display: flex;
  gap: var(--dt-space-2);
  width: 100%;
  margin-top: var(--dt-space-3);
}

.profile-actions > * {
  flex: 1;
}

.profile-actions .d-button {
  justify-content: center;
}

.action-hint {
  margin-top: var(--dt-space-2);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  text-align: center;
}

.contacts-notice {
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

.info {
  flex: 0 0 auto;
  padding: var(--dt-space-4) var(--dt-space-5);
}

.info-row {
  display: flex;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2) 0;
  font-size: var(--dt-fs-xs);
  border-bottom: 1px dashed var(--dt-border-light);
}

.info-row dt {
  width: 56px;
  flex-shrink: 0;
  color: var(--dt-text-secondary);
}

.info-row dd {
  flex: 1;
  min-width: 0;
  margin: 0;
  color: var(--dt-text-primary);
}

/* ----- 群组卡片 ----- */
/* 群组 tab：左栏选群，右侧只保留当前群详情 */
.group-detail {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
  padding: var(--dt-space-5);
  background: var(--dt-bg-body);
}

.gd-hero {
  display: flex;
  align-items: center;
  gap: var(--dt-space-4);
  padding: var(--dt-space-5);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-lg);
}

.gd-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}

.gd-name {
  margin: 0;
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
}

.gd-meta {
  margin: 0;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
}

.gd-unread {
  align-self: flex-start;
  padding: 1px var(--dt-space-2);
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
}

.gd-members {
  padding: var(--dt-space-4) var(--dt-space-5);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-lg);
}

.gd-section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: var(--dt-space-3);
}

.gd-section-title {
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

.gd-section-meta {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.gd-people {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--dt-space-2);
}

.gd-person {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  min-width: 0;
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-hover);
}

.gd-person-name {
  min-width: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

.gd-person--more {
  background: transparent;
  border: 1px dashed var(--dt-border);
}

.gd-more-count {
  flex-shrink: 0;
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-medium);
}

.gd-hint {
  margin: 0;
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
}

/* ----- 详情补充区 ----- */
.side-block {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-4) var(--dt-space-5);
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-2);
  border-top: 1px solid var(--dt-border-light);
}

.sb-title {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.sb-dept {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  padding: var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.sb-dept:hover {
  background: var(--dt-bg-hover);
}

.sb-icon {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  flex-shrink: 0;
}

.sb-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.sb-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.sb-meta {
  font-size: 11px;
  color: var(--dt-text-secondary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.sb-arrow {
  color: var(--dt-text-tertiary);
  flex-shrink: 0;
}

.sb-groups {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sb-chip {
  padding: 2px 8px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-bg-panel);
  border: 1px solid var(--dt-border-light);
  font-size: 11px;
  color: var(--dt-text-regular);
}

/* 窄窗：隐藏手机列（下沉到详情），主区不再被五列撑爆。
   阈值取 1270：五列下限合计 590px，叠加详情面板后到 ~1270 才放得下，
   1181~1270 这段若仍用五列，操作列会被详情面板裁掉（实测 1201 档溢出 51px）。 */
@media (max-width: 1270px) {
  .table-head,
  .row {
    grid-template-columns: minmax(140px, 1.4fr) minmax(90px, 1fr) minmax(90px, 1fr) 68px;
  }

  .phone,
  .cell-phone {
    display: none;
  }
}

/* 720–900：左栏 260 + 列表内边距后主区只剩约 350px，四列下限合计 426px 仍溢出。
   同步收窄姓名/职位/部门的下限，保证操作列不被挤出容器。 */
@media (max-width: 900px) {
  .table-head,
  .row {
    grid-template-columns: minmax(104px, 1.4fr) minmax(60px, 1fr) minmax(64px, 1fr) 52px;
    gap: var(--dt-space-2);
  }
}

/* 详情面板在窄窗让位给表格；1267 这类常见桌面视口保留三栏 */
@media (max-width: 1080px) {
  .detail {
    display: none;
  }
}
</style>
