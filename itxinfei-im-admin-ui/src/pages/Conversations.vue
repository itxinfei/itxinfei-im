<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>会话管理</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="exportAll"><XIcon name="download" :size="15" /> 导出</el-button>
        <el-button type="primary" @click="newDrawer = true"><XIcon name="plus" :size="15" color="var(--xf-text-inverse)" /> 新建群会话</el-button>
      </div>
    </header>

    <div class="card toolbar">
      <el-input v-model="kw" class="search-el" placeholder="搜索会话名称 / 群主 / ID" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in typeTabs" :key="t.key" :class="{ 'is-on': type === t.key }" @click="type = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ count(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <el-button text circle title="刷新" @click="reset"><XIcon name="refresh" :size="16" /></el-button>
    </div>

    <div v-if="selected.size" class="batch">
      <XIcon name="checkCircle" :size="15" color="var(--c-brand)" />
      <span>已选 <b>{{ selected.size }}</b> 个会话</span>
      <el-button plain size="small" @click="exportSelected">批量导出</el-button>
      <el-button plain size="small" class="is-danger" @click="askDissolve('batch')">解散会话</el-button>
      <el-button link type="primary" @click="clearSel">取消选择</el-button>
    </div>

    <div class="card">
      <span id="conv-tbl-cap" class="sr-only">会话列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="conv-tbl-cap">
        <XTable
          class="clickable"
          :data="paged"
          :loading="loading"
          row-key="id"
          :row-class-name="(row: any) => (selected.has(row.id) ? 'is-sel' : '')"
          @row-click="openDrawer"
        >
          <el-table-column width="52">
            <template #header>
              <XCheck label="全选当前页" :checked="allChecked" :mixed="selected.size > 0 && !allChecked" @toggle="toggleAll" />
            </template>
            <template #default="{ row }"><XCheck :label="`选择会话 ${row.id}`" :checked="selected.has(row.id)" @toggle="toggleRow(row.id)" /></template>
          </el-table-column>
          <el-table-column label="会话" min-width="240">
            <template #default="{ row }">
              <div class="conv">
                <span class="conv__ic" :class="`is-${row.type}`">
                  <XIcon :name="typeIcon(row.type)" :size="17" color="var(--xf-text-inverse)" />
                </span>
                <div class="conv__meta">
                  <span class="conv__name">{{ row.name }}</span>
                  <span class="conv__id mono">{{ row.id }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="92">
            <template #default="{ row }"><span class="tag" :class="`tag--${typeTone(row.type)}`">{{ typeText(row.type) }}</span></template>
          </el-table-column>
          <el-table-column label="成员" width="76" align="right">
            <template #default="{ row }"><span class="num">{{ row.members }}</span></template>
          </el-table-column>
          <el-table-column width="104" align="right">
            <template #header><SortTh label="消息量" k="messages" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('messages')" /></template>
            <template #default="{ row }"><span class="num">{{ row.messages.toLocaleString() }}</span></template>
          </el-table-column>
          <el-table-column label="群主" width="100">
            <template #default="{ row }"><span class="muted">{{ row.owner }}</span></template>
          </el-table-column>
          <el-table-column width="120">
            <template #header><SortTh label="最近活跃" k="last" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('last')" /></template>
            <template #default="{ row }"><span class="muted">{{ row.last }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="96">
            <template #default="{ row }"><span class="status" :class="`is-${row.status}`"><i />{{ statusText(row.status) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="104">
            <template #default="{ row }">
              <div class="acts">
                <el-button link type="primary" @click.stop="openDrawer(row)">详情</el-button>
                <el-button link type="primary" class="is-muted" @click.stop><XIcon name="more" :size="14" /></el-button>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <div v-if="failed" class="empty">
              <XIcon name="alert" :size="30" color="var(--t-4)" />
              <p>没取到数据</p>
              <el-button plain size="small" @click="load">重试</el-button>
            </div>
            <div v-else class="empty">
              <XIcon name="search" :size="30" color="var(--t-4)" />
              <p>没有匹配的会话</p>
              <el-button plain size="small" @click="reset">清空筛选条件</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer
      v-model="drawer"
      title="会话详情"
      :subtitle="cur ? `${typeText(cur.type)} · ${cur.id}` : ''"
      :width="480"
    >
      <div v-if="cur" class="det">
        <div class="det__hero">
          <span class="conv__ic det__ic" :class="`is-${cur.type}`">
            <XIcon :name="typeIcon(cur.type)" :size="22" color="var(--xf-text-inverse)" />
          </span>
          <div class="det__meta">
            <b>{{ cur.name }}</b>
            <div class="det__tags">
              <span class="tag" :class="`tag--${typeTone(cur.type)}`">{{ typeText(cur.type) }}</span>
              <span class="status" :class="`is-${cur.status}`"><i />{{ statusText(cur.status) }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>会话 ID</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>群主</span><b>{{ cur.owner }}</b></li>
          <li><span>成员数</span><b class="mono">{{ cur.members }}</b></li>
          <li><span>消息总量</span><b class="mono">{{ cur.messages.toLocaleString() }}</b></li>
          <li><span>最近活跃</span><b>{{ cur.last }}</b></li>
          <li><span>消息留存</span><b>90 天</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>近 7 日消息量</h4>
            <span class="blk__sub">按自然日</span>
          </div>
          <LineChart v-if="convSeries.length" :labels="WEEK" :series="convSeries" :height="132" />
          <p v-else class="muted blk__empty">逐日消息量接口未开放，暂无趋势图</p>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>成员</h4>
            <el-button link type="primary" @click="toast(`共 ${cur?.members} 位成员，这里显示最近活跃的 6 位`, 'info')">管理成员</el-button>
          </div>
          <ul class="mem">
            <li v-for="m in members" :key="m.name">
              <XAvatar :name="m.name" :size="32" />
              <span class="mem__name">{{ m.name }}</span>
              <span
                class="tag"
                :class="`tag--${m.role === '群主' ? 'brand' : m.role === '管理员' ? 'violet' : 'neutral'}`"
              >{{ m.role }}</span>
            </li>
            <li v-if="!members.length" class="mem__empty">成员名单接口未开放，暂无法显示</li>
          </ul>
          <p v-if="cur.members > 6" class="mem__more">另有 {{ cur.members - 6 }} 位成员未显示</p>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="exportConv">导出记录</el-button>
        <span class="grow" />
        <el-button plain class="is-danger" @click="askDissolve('one')">解散会话</el-button>
        <el-button type="primary" @click="goMessages">进入管理</el-button>
      </template>
    </XDrawer>

    <XDialog
      v-model="dialog"
      tone="danger"
      title="解散会话？"
      :desc="dialogDesc"
      confirm-text="确认解散"
      @confirm="dissolve"
    />

    <!-- 新建群会话 -->
    <XDrawer v-model="newDrawer" title="新建群会话" subtitle="建好之后成员会被自动拉进来" :width="460">
      <div class="pub">
        <div class="pub__lb">群名称</div>
        <el-input v-model="nf.name" class="pub__in" maxlength="20" show-word-limit placeholder="例如：华东区 Q4 冲刺群" />
        <div class="pub__lb">初始成员数</div>
        <el-input-number v-model="nf.members" class="pub__in" :min="2" :max="500" :step="1" controls-position="right" />
        <div class="pub__row">
          <div class="pub__rt">
            <b>允许外部联系人</b>
            <span>打开后可邀请供应商、客户，消息仍留痕</span>
          </div>
          <el-switch v-model="nf.external" />
        </div>
        <p v-if="nfErr" class="pub__err">{{ nfErr }}</p>
      </div>
      <template #footer>
        <el-button plain @click="newDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="createConv">创建群会话</el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable, relMinutes } from '@/composables/useTable'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import LineChart from '@/components/LineChart.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import XCheck from '@/components/XCheck.vue'
import { toast } from '@/components/toast'
import { cssToken } from '@/components/cssToken'
import { downloadText, exportCsv } from '@/components/download'
import { conversations } from '@/mock'
import { USE_MOCK, conversationApi } from '@/api'

const router = useRouter()

const kw = ref('')
const type = ref('all')
const selected = ref(new Set<string>())

/** 本地副本：解散后即时移除；接后端时改为请求成功后重新拉列表 */
const list = ref<(typeof conversations)[number][]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await conversationApi.list()) as (typeof conversations)[number][]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

const typeTabs = [
  { key: 'all', label: '全部' },
  { key: 'group', label: '群聊' },
  { key: 'single', label: '单聊' },
  { key: 'external', label: '外部群' },
  { key: 'bot', label: '机器人' },
]

function count(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((c) => c.type === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, type })

const filtered = computed(() =>
  list.value.filter((c) => {
    const okType = type.value === 'all' || c.type === type.value
    const q = kw.value.trim().toLowerCase()
    const okKw = !q || c.name.toLowerCase().includes(q) || c.owner.toLowerCase().includes(q) || c.id.toLowerCase().includes(q)
    return okType && okKw
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { last: (c) => relMinutes(c.last), messages: (c) => c.messages },
})
const allChecked = computed(() => paged.value.length > 0 && paged.value.every((c) => selected.value.has(c.id)))

watch([kw, type], () => {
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
  return ({ active: '活跃', muted: '免打扰', archived: '已归档' } as Record<string, string>)[s] ?? s
}

/* ---------- 抽屉底部两个动作 ---------- */
function exportConv() {
  const c = cur.value
  if (!c) return
  const rows = [
    ['会话ID', '名称', '类型', '成员数', '消息量', '群主', '最近活跃', '状态'],
    [c.id, c.name, typeText(c.type), String(c.members), String(c.messages), c.owner, c.last, statusText(c.status)],
  ]
  const csv = rows.map((r) => r.map((x) => `"${String(x).replace(/"/g, '""')}"`).join(',')).join('\n')
  // 加 BOM，Excel 打开中文才不乱码
  downloadText(`会话记录-${c.id}.csv`, '\ufeff' + csv, 'text/csv;charset=utf-8')
  toast(`已导出 ${c.id} 的会话记录`, 'success')
}

function goMessages() {
  const c = cur.value
  if (!c) return
  router.push({ path: '/messages', query: { q: c.name } })
}

/* ---------- 页头：导出 / 批量导出 / 新建 ---------- */
const CONV_HEADERS = ['会话ID', '名称', '类型', '成员数', '消息量', '群主', '最近活跃', '状态']
function convRow(c: { id: string; name: string; type: string; members: number; messages: number; owner: string; last: string; status: string }) {
  return [c.id, c.name, typeText(c.type), c.members, c.messages, c.owner, c.last, statusText(c.status)]
}

function exportAll() {
  exportCsv('会话清单.csv', CONV_HEADERS, filtered.value.map(convRow))
  toast(`已导出 ${filtered.value.length} 个会话`, 'success')
}

function exportSelected() {
  const picked = list.value.filter((c) => selected.value.has(c.id))
  exportCsv('已选会话.csv', CONV_HEADERS, picked.map(convRow))
  toast(`已导出 ${picked.length} 个会话`, 'success')
}

const newDrawer = ref(false)
const nf = reactive({ name: '', members: 10, external: false })
const nfErr = ref('')
let seq = 10260

async function createConv() {
  const n = nf.name.trim()
  if (n.length < 2) {
    nfErr.value = '群名称至少 2 个字'
    return
  }
  if (!Number.isFinite(nf.members) || nf.members < 2 || nf.members > 500) {
    nfErr.value = '成员数写 2 到 500 之间'
    return
  }
  try {
    const created = (await conversationApi.create({
      name: n,
      type: nf.external ? 'external' : 'group',
      members: nf.members,
    })) as (typeof list.value)[number]
    list.value.unshift(created)
    newDrawer.value = false
    nf.name = ''
    nf.members = 10
    nf.external = false
    nfErr.value = ''
    toast(`「${n}」已创建，成员会在客户端自动入群`, 'success')
  } catch (e) {
    nfErr.value = (e as Error).message || '创建失败，稍后再试'
  }
}

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((c) => c.id === curId.value) ?? null)

function openDrawer(c: { id: string }) {
  curId.value = c.id
  drawer.value = true
}

const NAMES = ['张启明', '李雯', '王琳', '陈亦然', '孙皓', '周瑾', '何雨', '郭启']

/** 成员名单：真实后端未开放该接口，真实模式返回空数组，不拿姓名池编造成员 */
const members = computed(() => {
  const c = cur.value
  if (!c || !USE_MOCK) return []
  const seed = Number(c.id.slice(-2)) % NAMES.length
  const n = Math.min(c.members, 6)
  return Array.from({ length: n }, (_, i) => ({
    name: NAMES[(seed + i) % NAMES.length],
    role: i === 0 ? '群主' : i < 3 ? '管理员' : '成员',
  }))
})

const WEEK = ['11-16', '11-17', '11-18', '11-19', '11-20', '11-21', '11-22']

/** 近 7 日消息量：后端无逐日统计接口，真实模式返回空数组，不再按总量编造曲线 */
const convSeries = computed(() => {
  const c = cur.value
  if (!c || !USE_MOCK) return []
  const seed = Number(c.id.slice(-2)) % 7
  const values = Array.from({ length: 7 }, (_, i) => {
    const factor = 0.78 + ((i * 5 + seed) % 10) / 22
    return Math.max(1, Math.round((c.messages / 26) * factor))
  })
  return [{ name: '消息量', color: cssToken('--xf-brand'), values }]
})

/* ---------- 解散确认 ---------- */
const dialog = ref(false)
const dialogTarget = ref<'one' | 'batch'>('one')

const dialogDesc = computed(() =>
  dialogTarget.value === 'one'
    ? `「${cur.value?.name ?? ''}」解散后成员将被移出，历史消息保留 90 天可追溯。`
    : `将解散已选中的 ${selected.value.size} 个会话，成员会被移出，历史消息保留 90 天可追溯。`,
)

function askDissolve(target: 'one' | 'batch') {
  dialogTarget.value = target
  dialog.value = true
}

async function dissolve() {
  const ids = dialogTarget.value === 'one' ? [curId.value] : [...selected.value]
  if (!ids.length) return
  try {
    await Promise.all(ids.map((id) => conversationApi.dissolve(id)))
    const gone = new Set(ids)
    list.value = list.value.filter((c) => !gone.has(c.id))
    selected.value = new Set()
    page.value = Math.min(page.value, Math.max(1, Math.ceil(filtered.value.length / size.value)))
    drawer.value = false
    dialog.value = false
    toast(`已解散 ${ids.length} 个会话`, 'danger')
  } catch (e) {
    dialog.value = false
    toast((e as Error).message || '解散失败，稍后再试', 'danger')
  }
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
  padding: var(--sp-2) 0 var(--sp-3);
}

.pg-head h1 {
  font-size: var(--fs-6);
  font-weight: 650;
  letter-spacing: -0.4px;
  color: var(--t-1);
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
  background: var(--xf-bg-card);
  border-color: color-mix(in srgb, var(--xf-brand) 40%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 10%, transparent);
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
  background: var(--xf-bg-card);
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
  border: 1px solid var(--line-brand);
  font-size: var(--fs-2);
  color: var(--text-brand-strong);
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
  background: color-mix(in srgb, var(--xf-brand) 8%, transparent);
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
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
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

.conv__ic.is-group { background: var(--grad-brand); }
.conv__ic.is-single { background: var(--grad-success); }
.conv__ic.is-external { background: var(--grad-violet); }
.conv__ic.is-bot { background: var(--grad-warn); }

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
  text-align: right;
  font-variant-numeric: tabular-nums;
  color: var(--t-2);
}

/* 成员 / 消息量是数值列，表头跟数字一起靠右才对得齐 */
.table th.w-num {
  text-align: right;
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

.status.is-active i { background: var(--c-success); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-3) 12%, transparent); }
.status.is-muted i { background: var(--c-warn); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-4) 12%, transparent); }
.status.is-archived i { background: var(--t-4); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-secondary) 12%, transparent); }

.acts {
  display: flex;
  align-items: center;
  gap: 2px;
}

.table th,
.table td {
  white-space: nowrap;
}

/* 选中行：原来靠 !important 压全局 hover，现在提到 .table tbody 层级，优先级自然够 */
.table tbody tr.is-sel,
.table tbody tr.is-sel:hover {
  background: color-mix(in srgb, var(--xf-brand) 5%, #fff);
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
  color: var(--xf-text-inverse);
  font-weight: 600;
  box-shadow: var(--sd-brand);
}

.w-check { width: 44px; }

/* ---------- 抽屉内容 ---------- */
.det__hero {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.det__ic {
  width: 44px;
  height: 44px;
  border-radius: 12px;
}

.det__meta {
  min-width: 0;
}

.det__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.det__tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
}

.kv {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  margin-top: var(--sp-4);
  background: var(--bd-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  overflow: hidden;
}

.kv li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 11px 14px;
  background: var(--xf-bg-card);
  font-size: var(--fs-2);
}

.kv li span {
  color: var(--t-3);
}

.kv li b {
  color: var(--t-1);
  font-weight: 550;
}

.blk {
  margin-top: var(--sp-4);
}

.blk__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.blk__head h4 {
  font-size: var(--fs-3);
  font-weight: 600;
  color: var(--t-1);
}

.blk__sub {
  font-size: var(--fs-1);
  color: var(--t-4);
}

/* 接口未开放时的空态说明：不编造数据 */
.blk__empty {
  margin: 0;
  padding: var(--sp-2) 0;
  font-size: var(--fs-2);
  color: var(--t-3);
}

.mem {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.mem li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px;
  border-radius: 9px;
}

.mem li:hover {
  background: var(--bg-soft);
}

.mem__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.mem__more {
  margin-top: 8px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.mem__empty {
  color: var(--t-3);
  font-size: var(--fs-2);
}
.w-type { width: 100px; }
.w-num { width: 92px; }
.w-status { width: 100px; }
.w-act { width: 100px; }
</style>
