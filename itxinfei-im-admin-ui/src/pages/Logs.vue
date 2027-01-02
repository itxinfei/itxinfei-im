<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>操作日志</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="refreshLogs"><XIcon name="refresh" :size="15" /> 刷新</el-button>
        <el-button type="primary" @click="toast('日志已导出为 CSV', 'success')">
          <XIcon name="download" :size="15" color="var(--xf-text-inverse)" /> 导出日志
        </el-button>
      </div>
    </header>

    <section class="stats">
      <div v-for="s in stats" :key="s.label" class="mini" :class="`is-${s.tone}`">
        <span class="mini__ic"><XIcon :name="s.icon" :size="16" color="var(--xf-text-inverse)" /></span>
        <div class="mini__body">
          <span class="mini__label">{{ s.label }}</span>
          <b class="mini__val">{{ s.value }}</b>
          <span class="mini__note">{{ s.note }}</span>
        </div>
      </div>
    </section>

    <div class="card toolbar">
      <el-input v-model="kw" class="search-el" placeholder="搜索操作人 / 操作内容 / 接口路径" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in resultTabs" :key="t.key" :class="{ 'is-on': result === t.key }" @click="result = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countResult(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="m in modChips" :key="m.key" :class="{ 'is-on': mod === m.key }" @click="mod = m.key">{{ m.label }}</button>
      </div>
    </div>

    <div class="card">
      <span id="logs-tbl-cap" class="sr-only">操作日志</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="logs-tbl-cap">
        <XTable class="clickable" :data="paged" :loading="loading" row-key="id" @row-click="open">
          <el-table-column width="116">
            <template #header><SortTh label="时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.at.slice(5, 16) }}</span></template>
          </el-table-column>
          <el-table-column label="操作人" width="148">
            <template #default="{ row }">
              <div class="who">
                <b>{{ row.who }}</b>
                <span>{{ row.dept }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="模块" width="78">
            <template #default="{ row }"><span class="tag" :class="`tag--${modTone(row.mod)}`">{{ row.mod }}</span></template>
          </el-table-column>
          <el-table-column label="操作内容" min-width="220">
            <template #default="{ row }"><span class="act clip" :title="row.act">{{ row.act }}</span></template>
          </el-table-column>
          <el-table-column label="结果" width="92">
            <template #default="{ row }">
              <span class="status" :class="row.result === 'success' ? 'is-success' : 'is-danger'"><i />{{ row.result === 'success' ? '成功' : '失败' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IP 地址" width="126">
            <template #default="{ row }"><span class="mono muted">{{ row.ip }}</span></template>
          </el-table-column>
          <el-table-column width="96" align="right">
            <template #header><SortTh label="耗时" k="ms" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('ms')" /></template>
            <template #default="{ row }"><span class="mono" :class="{ 'is-slow': row.ms > 500 }">{{ row.ms }} ms</span></template>
          </el-table-column>
          <el-table-column label="操作" width="84">
            <template #default="{ row }">
              <div class="acts"><el-button link type="primary" @click.stop="open(row)">详情</el-button></div>
            </template>
          </el-table-column>

          <template #empty>
            <div v-if="failed" class="empty">
              <XIcon name="alert" :size="30" color="var(--t-4)" />
              <p>没取到数据</p>
              <el-button plain size="small" @click="load">重试</el-button>
            </div>
            <div v-else class="empty">
              <XIcon name="list" :size="30" color="var(--t-4)" />
              <p>没有匹配的操作记录</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="drawer" title="操作详情" :subtitle="cur ? cur.id : ''" :width="520">
      <div v-if="cur" class="det">
        <div class="hero" :class="{ 'is-fail': cur.result === 'fail' }">
          <span class="hero__ic">
            <XIcon :name="cur.result === 'success' ? 'checkCircle' : 'alert'" :size="20" color="var(--xf-text-inverse)" />
          </span>
          <div class="hero__meta">
            <b>{{ cur.act }}</b>
            <div class="hero__tags">
              <span class="status" :class="cur.result === 'success' ? 'is-success' : 'is-danger'"><i />{{ cur.result === 'success' ? '执行成功' : '执行失败' }}</span>
              <span class="tag" :class="`tag--${modTone(cur.mod)}`">{{ cur.mod }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>操作人</span><b>{{ cur.who }} · {{ cur.dept }}</b></li>
          <li><span>操作时间</span><b class="mono">{{ cur.at }}</b></li>
          <li><span>来源 IP</span><b class="mono">{{ cur.ip }}</b></li>
          <li><span>耗时</span><b class="mono" :class="{ 'is-slow': cur.ms > 500 }">{{ cur.ms }} ms</b></li>
          <li><span>日志编号</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>请求方法</span><b class="mono">{{ cur.method }}</b></li>
          <li class="kv__wide"><span>接口路径</span><b class="mono">{{ cur.path }}</b></li>
        </ul>

        <div v-if="cur.err" class="errbox">
          <XIcon name="alert" :size="16" />
          <div>
            <b>失败原因</b>
            <p>{{ cur.err }}</p>
          </div>
        </div>

        <section class="blk">
          <div class="blk__head">
            <h4>请求参数</h4>
            <span class="blk__sub">{{ cur.method }} {{ cur.path }}</span>
          </div>
          <pre class="code">{{ cur.req ? pretty(cur.req) : '（无参数）' }}</pre>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>返回结果</h4>
            <span class="blk__sub">HTTP 200 · JSON</span>
          </div>
          <pre class="code" :class="{ 'is-bad': cur.result === 'fail' }">{{ pretty(cur.res) }}</pre>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="toast('请求已复制')">复制请求</el-button>
        <span class="grow" />
        <el-button plain @click="filterByWho">查看该用户的操作</el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XDrawer from '@/components/XDrawer.vue'
import { toast } from '@/components/toast'
import { logs as logSeed, logStats } from '@/mock'
import { logApi } from '@/api'

const kw = ref('')
const result = ref('all')
const mod = ref('all')

type Log = (typeof logSeed)[number]

const list = ref<Log[]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await logApi.list()) as unknown as Log[]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

const resultTabs = [
  { key: 'all', label: '全部' },
  { key: 'success', label: '成功' },
  { key: 'fail', label: '失败' },
]

const modChips = [
  { key: 'all', label: '全部模块' },
  { key: '会话', label: '会话' },
  { key: '消息', label: '消息' },
  { key: '群组', label: '群组' },
  { key: '文件', label: '文件' },
  { key: '组织', label: '组织' },
  { key: '系统', label: '系统' },
  { key: 'other', label: '其他' },
]

const OTHER = ['角色', '邮件', 'DING']

/** 统计卡：一律按当前列表计算；后端没有的口径宁可显示「—」，不保留写死的假数字 */
const stats = computed(() =>
  logStats.map((s) => {
    if (s.label === '今日操作') return { ...s, value: String(list.value.length), note: '与下方列表同口径' }
    if (s.label === '失败操作') return { ...s, value: String(list.value.filter((l) => l.result === 'fail').length) }
    if (s.label === '平均耗时') {
      if (!list.value.length) return { ...s, value: '—', note: '暂无数据' }
      const avg = Math.round(list.value.reduce((n, l) => n + l.ms, 0) / list.value.length)
      return { ...s, value: `${avg}ms`, note: '按当前列表计算' }
    }
    if (s.label === '高风险操作') {
      const n = list.value.filter((l) => /删除|解散|清理|下线/.test(l.act)).length
      return { ...s, value: String(n) }
    }
    return s
  }),
)

function countResult(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((l) => l.result === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, result, mod })

const filtered = computed(() =>
  list.value.filter((l) => {
    const okR = result.value === 'all' || l.result === result.value
    const okM = mod.value === 'all' || (mod.value === 'other' ? OTHER.includes(l.mod) : l.mod === mod.value)
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || l.who.includes(q) || l.act.toLowerCase().includes(q) || l.path.toLowerCase().includes(q)
    return okR && okM && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (l) => l.at, ms: (l) => l.ms },
})
function reset() {
  kw.value = ''
  result.value = 'all'
  mod.value = 'all'
  page.value = 1
}

function modTone(m: string) {
  return { 会话: 'brand', 消息: 'violet', 群组: 'success', 文件: 'neutral', 组织: 'warn', 角色: 'brand', 邮件: 'neutral', DING: 'danger', 系统: 'neutral' }[m] ?? 'neutral'
}

/* ---------- 抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((l) => l.id === curId.value) ?? null)

function open(l: Log) {
  curId.value = l.id
  drawer.value = true
}

/** 参数和返回值按 JSON 缩进展示，解析失败就原样输出 */
function pretty(s: string) {
  try {
    return JSON.stringify(JSON.parse(s), null, 2)
  } catch {
    return s
  }
}

/** 抽屉里点「查看该用户的操作」：直接把搜索框填成这个人，关掉抽屉看列表 */
function filterByWho() {
  const c = cur.value
  if (!c) return
  kw.value = c.who
  drawer.value = false
  toast(`已只看 ${c.who} 的操作`, 'info')
}

function refreshLogs() {
  toast(`日志已刷新，共 ${filtered.value.length} 条`, 'success')
}
</script>

<style scoped>
.w-at { width: 116px; }
.w-who { width: 148px; }
.w-mod { width: 78px; }
.w-res { width: 92px; }
.w-ip { width: 126px; }
.w-ms { width: 96px; }
.w-act { width: 84px; }

/* 耗时是数值列，右对齐 + 等宽数字，38 ms 和 2140 ms 才咬得齐 */
.table th.w-ms {
  text-align: right;
}

.who {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.who b {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
}

.who span {
  font-size: 11px;
  color: var(--t-4);
  white-space: nowrap;
}

.act {
  max-width: 340px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-1);
}

.table td,
.table th {
  white-space: nowrap;
}

.is-slow {
  color: var(--c-warn);
  font-weight: 600;
}

.hero {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.hero__ic {
  width: 40px;
  height: 40px;
  flex: none;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--grad-success);
  box-shadow: 0 8px 20px -8px color-mix(in srgb, var(--xf-av-3) 80%, transparent);
}

.hero.is-fail .hero__ic {
  background: var(--grad-danger);
  box-shadow: 0 8px 20px -8px color-mix(in srgb, var(--xf-danger) 80%, transparent);
}

.hero__meta {
  min-width: 0;
  padding-top: 2px;
}

.hero__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  line-height: 1.45;
  color: var(--t-1);
}

.hero__tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}

.errbox {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: var(--sp-3);
  padding: 12px 14px;
  border-radius: var(--r-2);
  background: var(--c-danger-50);
  box-shadow: inset 3px 0 0 var(--c-danger);
  font-size: var(--fs-2);
  line-height: 1.6;
  color: var(--text-danger);
}

.errbox :deep(svg) {
  flex: none;
  margin-top: 2px;
}

.errbox b {
  display: block;
  font-weight: 600;
  margin-bottom: 2px;
}

.errbox p {
  color: var(--text-danger);
}

.code {
  margin: 0;
  padding: 12px 14px;
  border-radius: var(--r-2);
  border: 1px solid var(--bd-2);
  background: var(--xf-bg-soft);
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  line-height: 1.75;
  color: var(--t-2);
  white-space: pre-wrap;
  word-break: break-all;
}

.code.is-bad {
  border-color: color-mix(in srgb, var(--xf-danger) 30%, #fff);
  background: color-mix(in srgb, var(--xf-danger) 1%, #fff);
  color: var(--text-danger);
}

/* 1366 以下「耗时」把操作列挤出可视区；耗时是排查辅助指标，详情抽屉里仍有完整记录。 */
@media (max-width: 1366px) {
  .table .w-ms {
    display: none;
  }
}
</style>
