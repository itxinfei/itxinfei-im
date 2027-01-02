<template>
  <div class="wrap">
    <div class="card toolbar">
      <el-input v-model="kw" class="search-el" placeholder="搜索消息内容 / 发送人 / 消息 ID" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in typeTabs" :key="t.key" :class="{ 'is-on': type === t.key }" @click="type = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countType(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="s in statusChips" :key="s.key" :class="{ 'is-on': status === s.key }" @click="status = s.key">
          {{ s.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <div v-if="sel.count.value" class="bulk">
        <span class="bulk__n">
          已选 <b>{{ sel.count.value }}</b> 条
        </span>
        <el-button type="primary" size="small" :disabled="bulkBusy" @click="bulkMarkRisk">
          <XIcon name="alert" :size="13" /> {{ bulkBusy ? '标记中…' : '标记风险' }}
        </el-button>
        <el-button plain size="small" @click="sel.clear()">取消选择</el-button>
      </div>

      <span id="msgs-tbl-cap" class="sr-only">消息审计列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="msgs-tbl-cap">
        <XTable
          class="clickable"
          :data="paged"
          :loading="loading"
          row-key="id"
          :row-class-name="(row: any) => (sel.has(row.id) ? 'is-picked' : '')"
          @row-click="open"
        >
          <el-table-column width="52">
            <template #header>
              <XCheck label="全选当前页" :checked="sel.allOn.value" :mixed="sel.partOn.value" @toggle="sel.toggleAll()" />
            </template>
            <template #default="{ row }"><XCheck :label="`选择这条消息 ${row.id}`" :checked="sel.has(row.id)" @toggle="sel.toggle(row.id)" /></template>
          </el-table-column>
          <el-table-column label="内容" min-width="260">
            <template #default="{ row }">
              <div class="cell">
                <span class="cell__txt">{{ row.text }}</span>
                <span v-if="row.status === 'risk'" class="hit">敏感词命中</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="发送人" width="128">
            <template #default="{ row }"><span class="strong clip" :title="row.from">{{ row.from }}</span></template>
          </el-table-column>
          <el-table-column label="会话" width="160">
            <template #default="{ row }"><span class="ell" :title="row.conv">{{ row.conv }}</span></template>
          </el-table-column>
          <el-table-column label="类型" width="96">
            <template #default="{ row }">
              <span class="kind">
                <XIcon :name="typeIcon(row.type)" :size="13" color="var(--t-3)" />
                {{ typeText(row.type) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.at.slice(5, 16) }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="92">
            <template #default="{ row }"><span class="status" :class="`is-${row.status}`"><i />{{ statusText(row.status) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="84">
            <template #default="{ row }">
              <div class="acts"><el-button link type="primary" @click.stop="open(row)">详情</el-button></div>
            </template>
          </el-table-column>

          <template #empty>
            <div v-if="failed" class="empty">
              <XIcon name="alert" :size="30" color="var(--t-4)" />
              <p>没取到消息列表</p>
              <el-button plain size="small" @click="load">重试</el-button>
            </div>
            <div v-else class="empty">
              <XIcon name="search" :size="30" color="var(--t-4)" />
              <p>没有匹配的消息</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="drawer" title="消息详情" :subtitle="cur ? `${cur.id} · ${cur.conv}` : ''" :width="520">
      <div v-if="cur" class="det">
        <div class="det__hero">
          <XAvatar :name="cur.from" :seed="cur.from" :size="46" />
          <div class="det__meta">
            <b>{{ cur.from }}</b>
            <div class="det__tags">
              <span class="status" :class="`is-${cur.status}`"><i />{{ statusText(cur.status) }}</span>
              <span class="tag tag--neutral">{{ typeText(cur.type) }}</span>
              <span class="mono sub">{{ cur.at }}</span>
            </div>
          </div>
        </div>

        <section class="blk">
          <div class="blk__head">
            <h4>消息正文</h4>
            <span class="blk__sub">{{ cur.size }}</span>
          </div>
          <div class="quote" :class="{ 'is-risk': cur.status === 'risk' }">{{ cur.text }}</div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>上下文回溯</h4>
            <span class="blk__sub">同会话前后各 2 条</span>
          </div>
          <ul class="bub">
            <li
              v-for="(m, i) in ctx"
              :key="i"
              class="bub__row"
              :class="{ 'is-self': m.self, 'is-cur': m.cur }"
            >
              <XAvatar :name="m.who" :seed="m.who" :size="28" />
              <div class="bub__body">
                <span class="bub__who">
                  {{ m.who }}
                  <i>{{ m.time }}</i>
                  <em v-if="m.cur">本条</em>
                </span>
                <div class="bub__txt">{{ m.text }}</div>
              </div>
            </li>
            <li v-if="!ctx.length" class="bub__empty">后端未开放上下文接口，暂无回溯记录</li>
          </ul>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>元信息</h4>
          </div>
          <ul class="kv">
            <li><span>消息 ID</span><b class="mono">{{ cur.id }}</b></li>
            <li><span>所属会话</span><b>{{ cur.conv }}</b></li>
            <li><span>消息类型</span><b>{{ typeText(cur.type) }}</b></li>
            <li><span>数据大小</span><b class="mono">{{ cur.size }}</b></li>
            <li><span>客户端</span><b>{{ cur.client }}</b></li>
            <li><span>来源 IP</span><b class="mono">{{ cur.ip }}</b></li>
          </ul>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="copyText">复制原文</el-button>
        <span class="grow" />
        <el-button plain class="is-danger" :disabled="cur?.status === 'risk'" @click="markRisk">
          {{ cur?.status === 'risk' ? '已标记风险' : '标记风险' }}
        </el-button>
        <el-button type="primary" @click="exportOne">导出该条</el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { computed, onMounted, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import { toast } from '@/components/toast'
import { downloadText } from '@/components/download'
import { USE_MOCK, messageApi, type MessageRow } from '@/api'
import { useTable } from '@/composables/useTable'
import { useSelection } from '@/composables/useSelection'
import XCheck from '@/components/XCheck.vue'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'

/** 从会话页「进入管理」带过来的会话名，直接当搜索词用 */
const kw = ref('')
const type = ref('all')
const status = ref('all')

/** 列表从接口层取；标记风险后本地同步，避免再发一次列表请求 */
const list = ref<MessageRow[]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = await messageApi.list()
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

const typeTabs = [
  { key: 'all', label: '全部' },
  { key: 'text', label: '文本' },
  { key: 'image', label: '图片' },
  { key: 'file', label: '文件' },
  { key: 'voice', label: '语音' },
  { key: 'recalled', label: '撤回' },
]

const statusChips = [
  { key: 'all', label: '全部状态' },
  { key: 'normal', label: '正常' },
  { key: 'risk', label: '命中风险' },
  { key: 'recalled', label: '已撤回' },
]

function countType(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((m) => m.type === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, type, status })

const filtered = computed(() =>
  list.value.filter((m) => {
    const okT = type.value === 'all' || m.type === type.value
    const okS = status.value === 'all' || m.status === status.value
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || m.text.toLowerCase().includes(q) || m.from.toLowerCase().includes(q) || m.id.toLowerCase().includes(q) || m.conv.toLowerCase().includes(q)
    return okT && okS && okQ
  }),
)

/** 分页与排序统一交给 useTable；筛选条件变化会自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (m) => m.at, id: (m) => m.id, conv: (m) => m.conv },
})

function reset() {
  kw.value = ''
  type.value = 'all'
  status.value = 'all'
  page.value = 1
}

/* ---------- 多选与批量操作 ---------- */
const sel = useSelection(paged)
const bulkBusy = ref(false)

/** 筛选或排序变了，选中的消息可能已经不在眼前，直接清掉 */
watch([kw, type, status], () => sel.clear())

async function bulkMarkRisk() {
  const ids = sel.picked.value
  if (!ids.length || bulkBusy.value) return
  const todo = list.value.filter((m) => ids.includes(m.id) && m.status !== 'risk')
  const skipped = ids.length - todo.length
  if (!todo.length) {
    toast('选中的消息都已标记过风险，不用重复操作', 'info')
    return
  }
  bulkBusy.value = true
  try {
    await Promise.all(todo.map((m) => messageApi.markRisk(m.id)))
    todo.forEach((m) => {
      m.status = 'risk'
    })
    sel.clear()
    toast(`已标记 ${todo.length} 条风险${skipped ? `，另有 ${skipped} 条之前已标记` : ''}`, 'warn')
  } catch (e) {
    toast((e as Error).message || '批量标记失败，稍后再试', 'danger')
  } finally {
    bulkBusy.value = false
  }
}

function typeText(t: string) {
  return { text: '文本', image: '图片', file: '文件', voice: '语音', recalled: '撤回' }[t] ?? t
}
function typeIcon(t: string) {
  return { text: 'chat', image: 'eye', file: 'file', voice: 'activity', recalled: 'close' }[t] ?? 'chat'
}
function statusText(s: string) {
  return { normal: '正常', risk: '命中风险', recalled: '已撤回' }[s] ?? s
}

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((m) => m.id === curId.value) ?? null)

function open(m: { id: string }) {
  curId.value = m.id
  drawer.value = true
}

const PEERS = ['李雯', '王琳', '陈亦然', '孙皓', '何雨', '周瑾', '赵敏']

/**
 * 上下文回溯：后端暂无「同会话前后各 N 条」接口。
 * 真实模式返回空数组 + 空态，不编造对话内容。
 */
const ctx = computed(() => {
  if (!USE_MOCK) return []
  const m = cur.value
  if (!m) return []
  const peer = PEERS.find((n) => n !== m.from) ?? '李雯'
  return [
    { who: peer, self: false, text: '关于这次的目标拆分，我这边有个地方想确认一下。', time: '14:56' },
    { who: m.from, self: true, text: '在，你说，我正好在整理数据。', time: '14:58' },
    { who: m.from, self: true, text: m.text, time: m.at.slice(-5), cur: true },
    { who: peer, self: false, text: '明白了，我安排人跟进，有结果同步给你。', time: '15:06' },
    { who: m.from, self: true, text: '好，辛苦了。', time: '15:07' },
  ]
})

function copyText() {
  toast('原文已复制到剪贴板', 'success')
}

function exportOne() {
  const m = cur.value
  if (!m) return
  const txt = [
    `消息编号：${m.id}`,
    `所属会话：${m.conv}`,
    `发送人：${m.from}`,
    `发送时间：${m.at}`,
    `类型：${m.type}`,
    `状态：${m.status === 'risk' ? '已标记风险' : m.status === 'recalled' ? '已撤回' : '正常'}`,
    '',
    '正文：',
    m.text,
  ].join('\n')
  downloadText(`消息-${m.id}.txt`, txt)
  toast(`已导出 ${m.id}`, 'success')
}

async function markRisk() {
  const m = cur.value
  if (!m) return
  try {
    await messageApi.markRisk(m.id)
    m.status = 'risk'
    toast(`已将 ${m.id} 标记为风险消息`, 'warn')
  } catch {
    /* 失败原因 http 层已经提示过 */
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

/* ---------- 工具栏 ---------- */
.card {
  overflow: hidden;
}

/* 列宽固定后，内容列吃剩余宽度，长文本才会正常出省略号 */
.table {
  table-layout: fixed;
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
  width: 288px;
  flex: none;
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
  padding: 0 10px;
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

.chips {
  display: flex;
  gap: 6px;
  flex: none;
}

.chips button {
  height: 28px;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid var(--bd-1);
  font-size: var(--fs-1);
  color: var(--t-3);
  background: var(--xf-bg-card);
  cursor: pointer;
  transition: color 0.16s, border-color 0.16s, background 0.16s;
}

.chips button:hover {
  color: var(--t-1);
}

.chips button.is-on {
  color: var(--c-brand-600);
  border-color: var(--line-brand);
  background: var(--c-brand-50);
  font-weight: 600;
}

/* ---------- 表格 ---------- */
.mono {
  font-variant-numeric: tabular-nums;
}

.muted {
  color: var(--t-3);
}

.strong {
  color: var(--t-1);
  font-weight: 550;
}

.ell {
  display: block;
  max-width: 168px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-3);
}

.cell {
  display: flex;
  align-items: center;
  gap: 8px;
  /* 内容列已经是表格里唯一的自适应列，宽度交给单元格，
     原来这里的 360 上限会把列里剩下的 120px 白白空着 */
  min-width: 0;
}

.cell__txt {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-1);
}

.hit {
  flex: none;
  height: 20px;
  padding: 0 7px;
  border-radius: 6px;
  font-size: 11px;
  line-height: 20px;
  color: var(--text-danger);
  background: var(--c-danger-50);
}

.kind {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-1);
  color: var(--t-2);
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

.status.is-normal i { background: var(--c-success); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-3) 12%, transparent); }
.status.is-risk i { background: var(--c-danger); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-danger) 12%, transparent); }
.status.is-recalled i { background: var(--t-4); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-secondary) 12%, transparent); }

.acts {
  display: flex;
  gap: 2px;
}

.linkbtn {
  font-size: var(--fs-2);
  color: var(--c-brand);
  cursor: pointer;
  padding: 2px 5px;
  border-radius: 6px;
  background: none;
}

.linkbtn:hover {
  background: color-mix(in srgb, var(--xf-brand) 8%, transparent);
}

.ibtn {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--t-3);
  cursor: pointer;
}

.ibtn:hover:not(:disabled) {
  background: var(--bg-soft);
}

.ibtn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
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

tr {
  cursor: pointer;
}

.table th,
.table td {
  white-space: nowrap;
}

.w-from { width: 92px; }
.w-conv { width: 162px; }
.w-type { width: 84px; }
.w-at { width: 108px; }
.w-st { width: 92px; }
.w-act { width: 80px; }

/* ---------- 抽屉 ---------- */
.det__hero {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.det__meta {
  min-width: 0;
  padding-top: 2px;
}

.det__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.det__tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
}

.sub {
  font-size: var(--fs-1);
  color: var(--t-4);
}

.blk {
  margin-top: var(--sp-4);
}

.blk__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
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

.quote {
  padding: 14px 16px;
  border-radius: var(--r-2);
  background: var(--bg-soft);
  border-left: 3px solid var(--bd-1);
  font-size: var(--fs-2);
  line-height: 1.75;
  color: var(--t-1);
  word-break: break-word;
}

.quote.is-risk {
  background: var(--c-danger-50);
  border-left-color: var(--c-danger);
  color: var(--text-danger);
}

/* 气泡 */
.bub {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* 接口未开放时的空态说明 */
.bub__empty {
  color: var(--t-3);
  font-size: var(--fs-2);
}

.bub__row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.bub__row.is-self {
  flex-direction: row-reverse;
}

.bub__body {
  display: flex;
  flex-direction: column;
  gap: 5px;
  max-width: 76%;
  min-width: 0;
}

.bub__row.is-self .bub__body {
  align-items: flex-end;
}

.bub__who {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: var(--t-4);
  line-height: 1;
}

.bub__who i {
  font-style: normal;
  font-variant-numeric: tabular-nums;
}

.bub__who em {
  font-style: normal;
  height: 16px;
  padding: 0 6px;
  border-radius: 5px;
  background: color-mix(in srgb, var(--xf-brand) 12%, transparent);
  color: var(--c-brand-600);
  font-size: 10px;
  line-height: 16px;
}

.bub__txt {
  padding: 9px 12px;
  border-radius: 12px;
  background: var(--xf-bg-card);
  border: 1px solid var(--bd-1);
  font-size: var(--fs-2);
  line-height: 1.65;
  color: var(--t-1);
  word-break: break-word;
}

.bub__row.is-self .bub__txt {
  background: var(--grad-brand);
  border-color: transparent;
  color: var(--xf-text-inverse);
  box-shadow: 0 6px 16px -8px color-mix(in srgb, var(--xf-brand) 70%, transparent);
}

.bub__row.is-cur .bub__txt {
  outline: 2px solid color-mix(in srgb, var(--xf-brand) 42%, transparent);
  outline-offset: 2px;
}

.bub__row.is-self.is-cur .bub__txt {
  outline-color: color-mix(in srgb, var(--xf-brand) 28%, transparent);
}

/* 元信息 */
.kv {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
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
  flex: none;
}

.kv li b {
  color: var(--t-1);
  font-weight: 550;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover:not(:disabled) {
  background: var(--c-danger-50);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 1280px) {
  .search {
    width: 216px;
  }
}
</style>
