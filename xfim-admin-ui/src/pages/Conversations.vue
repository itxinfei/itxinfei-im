<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>会话管理</h1>
        <p>共 {{ conversations.length }} 个会话，含单聊、群聊、外部群与机器人会话；支持按类型和状态筛选。</p>
      </div>
      <div class="pg-head__act">
        <button class="btn btn--ghost"><XIcon name="download" :size="15" /> 导出</button>
        <button class="btn btn--primary"><XIcon name="plus" :size="15" color="#fff" /> 新建群会话</button>
      </div>
    </header>

    <div class="card toolbar">
      <label class="search">
        <XIcon name="search" :size="16" color="var(--t-4)" />
        <input v-model="kw" placeholder="搜索会话名称 / 群主 / ID" />
        <button v-if="kw" class="search__clear" @click="kw = ''"><XIcon name="close" :size="13" /></button>
      </label>

      <div class="tabs">
        <button v-for="t in typeTabs" :key="t.key" :class="{ 'is-on': type === t.key }" @click="type = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ count(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <button class="btn btn--sm btn--ghost"><XIcon name="filter" :size="14" /> 更多筛选</button>
      <button class="ibtn" title="刷新" @click="reset"><XIcon name="refresh" :size="16" /></button>
    </div>

    <div v-if="selected.size" class="batch">
      <XIcon name="checkCircle" :size="15" color="var(--c-brand)" />
      <span>已选 <b>{{ selected.size }}</b> 个会话</span>
      <button class="btn btn--sm btn--ghost">批量导出</button>
      <button class="btn btn--sm btn--ghost is-danger">解散会话</button>
      <button class="linkbtn" @click="clearSel">取消选择</button>
    </div>

    <div class="card">
      <table class="table">
        <thead>
          <tr>
            <th class="w-check">
              <input type="checkbox" :checked="allChecked" @change="toggleAll" />
            </th>
            <th>会话</th>
            <th class="w-type">类型</th>
            <th class="w-num">成员</th>
            <th class="w-num">消息量</th>
            <th>群主</th>
            <th>最近活跃</th>
            <th class="w-status">状态</th>
            <th class="w-act">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in paged" :key="c.id" :class="{ 'is-sel': selected.has(c.id) }" @click="toggleRow(c.id)">
            <td class="w-check"><input type="checkbox" :checked="selected.has(c.id)" @click.stop @change="toggleRow(c.id)" /></td>
            <td>
              <div class="conv">
                <span class="conv__ic" :class="`is-${c.type}`">
                  <XIcon :name="typeIcon(c.type)" :size="17" color="#fff" />
                </span>
                <div class="conv__meta">
                  <span class="conv__name">{{ c.name }}</span>
                  <span class="conv__id mono">{{ c.id }}</span>
                </div>
              </div>
            </td>
            <td><span class="tag" :class="`tag--${typeTone(c.type)}`">{{ typeText(c.type) }}</span></td>
            <td class="num">{{ c.members }}</td>
            <td class="num">{{ c.messages.toLocaleString() }}</td>
            <td class="muted">{{ c.owner }}</td>
            <td class="muted">{{ c.last }}</td>
            <td><span class="status" :class="`is-${c.status}`"><i />{{ statusText(c.status) }}</span></td>
            <td>
              <div class="acts">
                <button class="linkbtn" @click.stop>详情</button>
                <button class="linkbtn is-muted" @click.stop><XIcon name="more" :size="14" /></button>
              </div>
            </td>
          </tr>
          <tr v-if="!paged.length">
            <td :colspan="9">
              <div class="empty">
                <XIcon name="search" :size="30" color="var(--t-4)" />
                <p>没有匹配的会话</p>
                <button class="btn btn--sm btn--ghost" @click="reset">清空筛选条件</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <footer class="pager">
        <span class="muted">共 {{ filtered.length }} 条 · 每页 {{ size }} 条</span>
        <span class="grow" />
        <button class="ibtn" :disabled="page === 1" @click="page--"><XIcon name="chevronLeft" :size="15" /></button>
        <button
          v-for="p in pages"
          :key="p"
          class="pg"
          :class="{ 'is-on': p === page }"
          @click="page = p"
        >{{ p }}</button>
        <button class="ibtn" :disabled="page === pages" @click="page++"><XIcon name="chevronRight" :size="15" /></button>
      </footer>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import { conversations } from '@/mock'

const kw = ref('')
const type = ref('all')
const page = ref(1)
const size = 8
const selected = ref(new Set<string>())

const typeTabs = [
  { key: 'all', label: '全部' },
  { key: 'group', label: '群聊' },
  { key: 'single', label: '单聊' },
  { key: 'external', label: '外部群' },
  { key: 'bot', label: '机器人' },
]

function count(k: string) {
  return k === 'all' ? conversations.length : conversations.filter((c) => c.type === k).length
}

const filtered = computed(() =>
  conversations.filter((c) => {
    const okType = type.value === 'all' || c.type === type.value
    const q = kw.value.trim().toLowerCase()
    const okKw = !q || c.name.toLowerCase().includes(q) || c.owner.toLowerCase().includes(q) || c.id.toLowerCase().includes(q)
    return okType && okKw
  }),
)

const pages = computed(() => Math.max(1, Math.ceil(filtered.value.length / size)))
const paged = computed(() => filtered.value.slice((page.value - 1) * size, page.value * size))
const allChecked = computed(() => paged.value.length > 0 && paged.value.every((c) => selected.value.has(c.id)))

watch([kw, type], () => {
  page.value = 1
  selected.value = new Set()
})

function toggleRow(id: string) {
  const s = selected.value
  s.has(id) ? s.delete(id) : s.add(id)
  selected.value = new Set(s)
}

function toggleAll() {
  const s = new Set(selected.value)
  if (allChecked.value) paged.value.forEach((c) => s.delete(c.id))
  else paged.value.forEach((c) => s.add(c.id))
  selected.value = s
}

function reset() {
  kw.value = ''
  type.value = 'all'
  page.value = 1
  selected.value = new Set()
}

function clearSel() {
  selected.value = new Set()
}

function typeText(t: string) {
  return { group: '群聊', single: '单聊', external: '外部群', bot: '机器人' }[t] ?? t
}
function typeIcon(t: string) {
  return { group: 'users', single: 'user', external: 'globe', bot: 'sparkle' }[t] ?? 'chat'
}
function typeTone(t: string) {
  return { group: 'brand', single: 'success', external: 'violet', bot: 'warn' }[t] ?? 'neutral'
}
function statusText(s: string) {
  return { active: '活跃', muted: '免打扰', archived: '已归档' }[s] ?? s
}
</script>

<style scoped>
.wrap {
  padding: var(--sp-4) var(--sp-4) var(--sp-6);
  max-width: var(--w-page);
  width: 100%;
  margin: 0 auto;
}

.pg-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: var(--sp-2) 0 var(--sp-4);
}

.pg-head h1 {
  font-size: var(--fs-6);
  font-weight: 650;
  letter-spacing: -0.4px;
  color: var(--t-1);
}

.pg-head p {
  margin-top: 6px;
  font-size: var(--fs-2);
  color: var(--t-3);
  max-width: 720px;
}

.pg-head__act {
  display: flex;
  gap: 10px;
  flex: none;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px var(--sp-3);
  margin-bottom: var(--sp-3);
}

.search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  width: 292px;
  padding: 0 10px;
  border-radius: 10px;
  background: var(--bg-soft);
  border: 1px solid transparent;
  transition: background 0.2s, border-color 0.2s, box-shadow 0.2s;
}

.search:focus-within {
  background: #fff;
  border-color: rgba(27, 125, 255, 0.4);
  box-shadow: 0 0 0 3px rgba(27, 125, 255, 0.1);
}

.search input {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.search__clear {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bd-1);
  color: var(--t-3);
  cursor: pointer;
}

.tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  border-radius: 10px;
  background: var(--bg-soft);
}

.tabs button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 11px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-3);
  cursor: pointer;
  transition: background 0.18s, color 0.18s, box-shadow 0.18s;
}

.tabs button:hover {
  color: var(--t-1);
}

.tabs button.is-on {
  background: #fff;
  color: var(--t-1);
  font-weight: 600;
  box-shadow: var(--sd-1);
}

.tabs__n {
  font-size: 11px;
  color: var(--t-4);
  font-variant-numeric: tabular-nums;
}

.tabs button.is-on .tabs__n {
  color: var(--c-brand);
}

.grow {
  flex: 1;
}

.ibtn {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--t-3);
  cursor: pointer;
  transition: background 0.18s;
}

.ibtn:hover:not(:disabled) {
  background: var(--bg-soft);
  color: var(--t-1);
}

.ibtn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.batch {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px var(--sp-3);
  margin-bottom: var(--sp-3);
  border-radius: var(--r-2);
  background: var(--c-brand-50);
  border: 1px solid #d3e4ff;
  font-size: var(--fs-2);
  color: #2a5f9e;
}

.batch b {
  color: var(--c-brand-600);
}

.linkbtn {
  font-size: var(--fs-2);
  color: var(--c-brand);
  cursor: pointer;
  padding: 2px 4px;
  border-radius: 6px;
  background: none;
}

.linkbtn:hover {
  background: rgba(27, 125, 255, 0.08);
}

.linkbtn.is-muted {
  color: var(--t-3);
}

.linkbtn.is-muted:hover {
  background: var(--bg-soft);
  color: var(--t-1);
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: #fbd4d4;
  background: #fff;
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}

.conv {
  display: flex;
  align-items: center;
  gap: 10px;
}

.conv__ic {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
}

.conv__ic.is-group { background: linear-gradient(135deg, #3d93ff, #1b7dff); }
.conv__ic.is-single { background: linear-gradient(135deg, #2cbf8e, #00a870); }
.conv__ic.is-external { background: linear-gradient(135deg, #9a7bff, #7e5bff); }
.conv__ic.is-bot { background: linear-gradient(135deg, #ffab45, #ff8800); }

.conv__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.conv__name {
  font-size: var(--fs-3);
  font-weight: 550;
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 260px;
}

.conv__id {
  font-size: 11px;
  color: var(--t-4);
}

.num {
  font-variant-numeric: tabular-nums;
  color: var(--t-2);
}

.muted {
  color: var(--t-3);
}

.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

.status i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.status.is-active i { background: var(--c-success); box-shadow: 0 0 0 3px rgba(0, 168, 112, 0.12); }
.status.is-muted i { background: var(--c-warn); box-shadow: 0 0 0 3px rgba(255, 136, 0, 0.12); }
.status.is-archived i { background: var(--t-4); box-shadow: 0 0 0 3px rgba(134, 144, 156, 0.12); }

.acts {
  display: flex;
  align-items: center;
  gap: 2px;
}

.table th,
.table td {
  white-space: nowrap;
}

tr.is-sel {
  background: #f4f9ff !important;
}

tr {
  cursor: pointer;
}

input[type='checkbox'] {
  width: 15px;
  height: 15px;
  accent-color: var(--c-brand);
  cursor: pointer;
}

.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 42px 0;
  font-size: var(--fs-2);
  color: var(--t-3);
}

.pager {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px var(--sp-3);
  border-top: 1px solid var(--bd-2);
  font-size: var(--fs-2);
}

.pg {
  min-width: 30px;
  height: 30px;
  padding: 0 6px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-2);
  cursor: pointer;
  transition: background 0.18s;
}

.pg:hover {
  background: var(--bg-soft);
}

.pg.is-on {
  background: var(--c-brand);
  color: #fff;
  font-weight: 600;
  box-shadow: var(--sd-brand);
}

.w-check { width: 44px; }
.w-type { width: 100px; }
.w-num { width: 92px; }
.w-status { width: 100px; }
.w-act { width: 100px; }
</style>
