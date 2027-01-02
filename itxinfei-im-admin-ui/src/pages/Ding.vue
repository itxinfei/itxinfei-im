<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>DING 管理</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="exportDings"><XIcon name="download" :size="15" /> 导出记录</el-button>
        <el-button type="primary" @click="newDrawer = true"><XIcon name="plus" :size="15" color="var(--xf-text-inverse)" /> 新建 DING</el-button>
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
      <el-input v-model="kw" class="search-el" placeholder="搜索事项 / 发起方 / DING 编号" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in statusTabs" :key="t.key" :class="{ 'is-on': status === t.key }" @click="status = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countStatus(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="l in levels" :key="l" :class="{ 'is-on': level === l }" @click="level = l">{{ l === 'all' ? '全部级别' : l }}</button>
      </div>
    </div>

    <div class="card">
      <div v-if="sel.count.value" class="bulk">
        <span class="bulk__n">已选 <b>{{ sel.count.value }}</b> 条</span>
        <el-button type="primary" size="small" :disabled="bulkBusy || !urgableCount" @click="bulkUrge">
          <XIcon name="bell" :size="13" /> {{ bulkBusy ? '催办中…' : `催办 ${urgableCount} 条` }}
        </el-button>
        <el-button plain size="small" @click="sel.clear()">取消选择</el-button>
        <span v-if="urgableCount < sel.count.value" class="bulk__tip">
          已确认和已撤回的不会重复催办
        </span>
      </div>

      <span id="ding-tbl-cap" class="sr-only">DING 消息列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="ding-tbl-cap">
        <XTable
          class="clickable"
          :data="paged"
          :loading="loading"
          row-key="id"
          :row-class-name="(row: any) => (sel.has(row.id) ? 'is-picked' : '')"
          @row-click="open"
        >
          <el-table-column width="52">
            <template #header><XCheck label="全选当前页" :checked="sel.allOn.value" :mixed="sel.partOn.value" @toggle="sel.toggleAll()" /></template>
            <template #default="{ row }"><XCheck :label="`选择 ${row.title}`" :checked="sel.has(row.id)" @toggle="sel.toggle(row.id)" /></template>
          </el-table-column>
          <el-table-column label="编号" width="96">
            <template #default="{ row }"><span class="mono muted">{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column label="事项" min-width="200">
            <template #default="{ row }"><span class="strong ell" :title="row.title">{{ row.title }}</span></template>
          </el-table-column>
          <el-table-column label="发起方" width="104">
            <template #default="{ row }"><span class="muted clip" :title="row.from">{{ row.from }}</span></template>
          </el-table-column>
          <el-table-column label="接收方" width="104">
            <template #default="{ row }"><span class="muted clip" :title="row.to">{{ row.to }}</span></template>
          </el-table-column>
          <el-table-column label="级别" width="72">
            <template #default="{ row }"><span class="tag" :class="`tag--${levelTone(row.level)}`">{{ row.level }}</span></template>
          </el-table-column>
          <el-table-column label="触达" width="92">
            <template #default="{ row }"><span class="ch">{{ row.channel }}</span></template>
          </el-table-column>
          <el-table-column label="确认" width="112">
            <template #default="{ row }">
              <div class="cf">
                <span class="mono">{{ row.confirmed }}/{{ row.receivers }}</span>
                <span class="bar"><i :style="{ width: `${(row.confirmed / row.receivers) * 100}%`, background: barColor(row) }" /></span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="88">
            <template #default="{ row }"><span class="status" :class="`is-${row.status}`"><i />{{ statusText(row.status) }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="发送时间" k="sentAt" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('sentAt')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.sentAt }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="104">
            <template #default="{ row }">
              <div class="acts">
                <el-button link type="primary" @click.stop="open(row)">详情</el-button>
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
              <XIcon name="bell" :size="30" color="var(--t-4)" />
              <p>该筛选条件下没有 DING</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="drawer" title="DING 详情" :subtitle="cur ? `${cur.id} · 发送于 ${cur.sentAt.replace('今日 ', '').replace('昨日 ', '')}` : ''" :width="480">
      <div v-if="cur" class="det">
        <div class="det__hero">
          <span class="det__lv" :class="`lv-${cur.level}`">{{ cur.level }}</span>
          <div class="det__meta">
            <b>{{ cur.title }}</b>
            <div class="det__tags">
              <span class="status" :class="`is-${cur.status}`"><i />{{ statusText(cur.status) }}</span>
              <span class="tag tag--neutral">{{ cur.channel }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>发起方</span><b>{{ cur.from }}</b></li>
          <li><span>接收方</span><b>{{ cur.to }}</b></li>
          <li><span>确认进度</span><b class="mono">{{ cur.confirmed }} / {{ cur.receivers }}</b></li>
          <li><span>发送时间</span><b class="mono">{{ cur.sentAt }}</b></li>
          <li><span>已催办</span><b>{{ cur.nudges }} 次</b></li>
          <li><span>升到</span><b>{{ escalateTarget(cur.escalate) }}</b></li>
        </ul>

        <p class="rule">
          <XIcon name="clock" :size="14" color="var(--c-brand-600)" />
          <span>{{ levelRule(cur.level) }}</span>
        </p>

        <section class="blk">
          <div class="blk__head">
            <h4>触达链路</h4>
            <span class="blk__sub">按实际时间顺序</span>
          </div>
          <ul class="tl">
            <li v-for="(e, i) in timeline" :key="i" :class="`is-${e.tone}`">
              <span class="tl__dot" />
              <div class="tl__body">
                <b>{{ e.title }}</b>
                <i>{{ e.who }}</i>
              </div>
              <span class="tl__time mono">{{ e.time }}</span>
            </li>
          </ul>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>接收人确认</h4>
            <span class="blk__sub">{{ cur.confirmed }}/{{ cur.receivers }} 已确认</span>
          </div>
          <ul class="rcv">
            <li v-for="r in receivers" :key="r.name">
              <XAvatar :name="r.name" :size="30" />
              <span class="rcv__name">{{ r.name }}</span>
              <span class="tag" :class="r.ok ? 'tag--success' : 'tag--neutral'">{{ r.ok ? `已确认 ${r.time}` : '未确认' }}</span>
            </li>
          </ul>
          <p v-if="cur.receivers > 6" class="rcv__more">另有 {{ cur.receivers - 6 }} 位接收人未显示</p>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>系统建议</h4>
            <span class="blk__sub">依据当前确认进度</span>
          </div>
          <div class="adv" :class="`is-${cur.status}`">
            <XIcon
              :name="
                cur.status === 'confirmed'
                  ? 'checkCircle'
                  : cur.status === 'revoked'
                    ? 'close'
                    : cur.status === 'timeout'
                      ? 'alert'
                      : 'bell'
              "
              :size="16"
            />
            <p>{{ advice }}</p>
          </div>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="copyDing">复制 DING 内容</el-button>
        <span class="grow" />
        <el-button plain class="is-danger" :disabled="cur?.status === 'revoked'"
          @click="revokeDialog = true">
          撤回 DING
        </el-button>
        <el-button type="primary" :disabled="cur?.status === 'confirmed' || cur?.status === 'revoked'"
          @click="urge">
          再次催办
        </el-button>
      </template>
    </XDrawer>

    <XDialog
      v-model="revokeDialog"
      tone="danger"
      :title="cur ? `撤回 ${cur.id}？` : '撤回这条 DING？'"
      :desc="cur ? `撤回后 ${cur.receivers} 位接收人的待办会立即消失，已确认的 ${cur.confirmed} 人不受影响。` : ''"
      confirm-text="确认撤回"
      @confirm="revoke"
    />

    <!-- 新建 DING -->
    <XDrawer v-model="newDrawer" title="新建 DING" subtitle="发出去就按级别追确认" :width="460">
      <div class="pub">
        <div class="pub__lb">事项</div>
        <el-input v-model="df.title" class="pub__in" maxlength="30" show-word-limit placeholder="例如：生产库主从延迟告警" />

        <div class="pub__lb">级别</div>
        <div class="chips">
          <button
            v-for="l in ['P0', 'P1', 'P2']"
            :key="l"
            class="chip"
            :class="{ 'is-on': df.level === l }"
            @click="df.level = l"
          >
            {{ l }}
          </button>
        </div>

        <div class="pub__lb pub__lb--gap">接收方</div>
        <el-input v-model="df.to" class="pub__in" maxlength="40" show-word-limit placeholder="人名用顿号隔开，或写「技术中心 6 人」" />

        <div class="pub__lb">触达方式</div>
        <div class="chips">
          <button
            v-for="c in channels"
            :key="c"
            class="chip"
            :class="{ 'is-on': df.channel === c }"
            @click="df.channel = c"
          >
            {{ c }}
          </button>
        </div>

        <p v-if="dfErr" class="pub__err">{{ dfErr }}</p>
        <p v-else class="pub__tip">{{ levelTip }}</p>
      </div>
      <template #footer>
        <el-button plain @click="newDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="createDing">立即发送</el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import { useSelection } from '@/composables/useSelection'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import XCheck from '@/components/XCheck.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { exportCsv } from '@/components/download'
import { dings } from '@/mock'
import { USE_MOCK, dingApi } from '@/api'

const kw = ref('')
const status = ref('all')
const level = ref('all')

/** 本地副本：撤回、催办都改这里；接后端时改为接口成功后回拉 */
const list = ref<((typeof dings)[number] & { nudges: number })[]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await dingApi.list()) as ((typeof dings)[number] & { nudges: number })[]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

/**
 * 统计卡：一律按当前列表实时计算，真实模式不出现写死的假指标；
 * 「平均响应」后端暂无口径，宁可显示「—」。
 */
const stats = computed(() => [
  { label: 'DING 总数', value: String(list.value.length), note: '与下方列表同口径', icon: 'bell', tone: 'brand' },
  {
    label: '待确认',
    value: String(list.value.filter((d) => d.status === 'pending').length),
    note: '尚未确认的 DING',
    icon: 'clock',
    tone: 'warn',
  },
  {
    label: '已超时',
    value: String(list.value.filter((d) => d.status === 'timeout').length),
    note: '需优先处理',
    icon: 'alert',
    tone: 'danger',
  },
  { label: '平均响应', value: '—', note: '暂无统计口径', icon: 'activity', tone: 'success' },
])

const statusTabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待确认' },
  { key: 'confirmed', label: '已确认' },
  { key: 'timeout', label: '已超时' },
]
const levels = ['all', 'P0', 'P1', 'P2']

function countStatus(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((d) => d.status === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, status, level })

const filtered = computed(() =>
  list.value.filter((d) => {
    const okS = status.value === 'all' || d.status === status.value
    const okL = level.value === 'all' || d.level === level.value
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || d.title.toLowerCase().includes(q) || d.from.toLowerCase().includes(q) || d.id.toLowerCase().includes(q)
    return okS && okL && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { sentAt: (d) => d.sentAt.replace('今日 ', '') },
})
function reset() {
  kw.value = ''
  status.value = 'all'
  level.value = 'all'
  page.value = 1
}

/* ---------- 多选与批量催办 ---------- */
const sel = useSelection(paged)
const bulkBusy = ref(false)

watch([kw, status, level], () => sel.clear())

/** 已确认、已撤回的催不动，只有还在等回复的才发 */
function canUrge(d: { status: string }) {
  return d.status !== 'confirmed' && d.status !== 'revoked'
}

const urgableCount = computed(() => list.value.filter((d) => sel.picked.value.includes(d.id) && canUrge(d)).length)

async function bulkUrge() {
  const ids = sel.picked.value
  if (!ids.length || bulkBusy.value) return
  const todo = list.value.filter((d) => ids.includes(d.id) && canUrge(d))
  const skipped = ids.length - todo.length
  if (!todo.length) {
    toast('选中的 DING 都已确认或已撤回，没有可催办的', 'info')
    return
  }
  bulkBusy.value = true
  try {
    const results = await Promise.all(todo.map((d) => dingApi.nudge(d.id)))
    todo.forEach((d, i) => {
      d.nudges = results[i].nudgeCount
    })
    sel.clear()
    toast(
      `已催办 ${todo.length} 条 DING${skipped ? `，跳过 ${skipped} 条已确认或已撤回的` : ''}`,
      'success',
    )
  } catch (e) {
    toast((e as Error).message || '批量催办失败，稍后再试', 'danger')
  } finally {
    bulkBusy.value = false
  }
}

function statusText(s: string) {
  return ({ pending: '待确认', confirmed: '已确认', timeout: '已超时', revoked: '已撤回' } as Record<string, string>)[s] ?? s
}
function levelTone(l: string) {
  return l === 'P0' ? 'danger' : l === 'P1' ? 'warn' : 'neutral'
}

/** 抽屉里要能一眼看懂这条 DING 到点后会发生什么 */
function levelRule(l: string) {
  const map: Record<string, string> = {
    P0: 'P0 要求 5 分钟内确认，未确认自动电话升级到值班主管；再过 5 分钟仍无响应，通知部门负责人。',
    P1: 'P1 要求 30 分钟内确认，超时升级到部门负责人，同时给未确认的人再发一次应用内提醒。',
    P2: 'P2 只发应用内提醒，不升级，也不会拨电话。',
  }
  return map[l] ?? '按默认升级策略处理'
}

/** 详情里只放升级对象，完整时间点交给下面的规则说明 */
function escalateTarget(s: string) {
  return s.includes('→') ? s.replace(/^.*→ /, '') : s
}
function barColor(d: { status: string }) {
  return d.status === 'timeout'
    ? 'var(--c-danger)'
    : d.status === 'confirmed'
      ? 'var(--c-success)'
      : d.status === 'revoked'
        ? 'var(--t-4)'
        : 'var(--c-warn)'
}

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((d) => d.id === curId.value) ?? null)

function open(d: { id: string }) {
  curId.value = d.id
  drawer.value = true
}

const timeline = computed(() => {
  const d = cur.value
  if (!d) return []
  const list = [
    { time: d.sentAt.slice(-5), title: `通过${d.channel}发送`, who: d.from, tone: 'brand' },
  ]
  if (d.status === 'revoked') {
    list.push({ time: '撤回', title: '管理员撤回，接收人的待办已清除', who: '管理员', tone: 'danger' })
    return list
  }
  if (d.confirmed > 0) {
    list.push({ time: '发送后 2 分钟', title: `${d.confirmed} 人确认，未确认的继续提醒`, who: '系统', tone: 'success' })
  } else {
    list.push({ time: '发送后 5 分钟', title: '无人确认，触发二次提醒', who: '系统', tone: 'warn' })
  }
  if (d.status === 'timeout') {
    list.push({ time: '超时后 2 分钟', title: '按升级策略通知上级', who: d.escalate, tone: 'danger' })
  } else if (d.status === 'confirmed') {
    list.push({ time: '全部确认后', title: 'DING 已关闭并归档统计', who: '系统', tone: 'success' })
  } else {
    list.push({ time: '等待中', title: `剩余 ${d.receivers - d.confirmed} 人待确认`, who: '系统', tone: 'neutral' })
  }
  return list
})

const NAMES = ['张启明', '李雯', '王琳', '陈亦然', '孙皓', '周瑾', '何雨', '郭启', '赵敏', '林深']

const receivers = computed(() => {
  const d = cur.value
  if (!d) return []
  const seed = Number(d.id.slice(-1))
  const n = Math.min(d.receivers, 6)
  // to 里如果直接写了人名（如「张启明、李雯」）就沿用，否则用姓名池补足
  const parsed = d.to
    .split('、')
    .map((s) => s.trim())
    .filter((s) => s.length > 0 && s.length <= 4 && !/\d/.test(s) && !/组|中心|区|全员|值班/.test(s))
  const hm = d.sentAt.match(/(\d{1,2}):(\d{2})/)
  const base = hm ? Number(hm[1]) * 60 + Number(hm[2]) : 0
  const at = (min: number) =>
    `${String(Math.floor(min / 60) % 24).padStart(2, '0')}:${String(min % 60).padStart(2, '0')}`
  // 真实模式只展示 to 里能解析出的真实姓名；解析不出就不显示，不用姓名池编造
  const fallback = (i: number) => (USE_MOCK ? NAMES[(seed + i) % NAMES.length] : '')
  return Array.from({ length: n }, (_, i) => {
    const ok = i < Math.min(d.confirmed, n)
    return {
      name: parsed[i] ?? fallback(i),
      ok,
      time: at(base + 2 + i),
    }
  }).filter((r) => r.name)
})

const advice = computed(() => {
  const d = cur.value
  if (!d) return ''
  const rest = d.receivers - d.confirmed
  if (d.status === 'revoked') return '已撤回，接收人的待办和提醒都清掉了，这条不再算进待确认。'
  if (d.status === 'confirmed') return '全部接收人已确认，本条 DING 已归档，无需再处理。'
  if (d.status === 'timeout') return `已超过确认时限，仍有 ${rest} 人未确认。建议立即电话联系责任人，并同步「${d.escalate.replace(/^.*→ /, '')}」。`
  return `仍有 ${rest} 人未确认。建议发送一次催办；若 10 分钟内无响应，将按策略升级至「${d.escalate.replace(/^.*→ /, '')}」。`
})

/* ---------- 底部动作 ---------- */
const revokeDialog = ref(false)

function copyDing() {
  const d = cur.value
  if (!d) return
  const txt = [
    `【${d.level}】${d.title}`,
    `发起方：${d.from}`,
    `接收方：${d.to}`,
    `触达方式：${d.channel}`,
    `发送时间：${d.sentAt}`,
    `请在确认时限内回复，超时按策略升级（${d.escalate}）。`,
  ].join('\n')
  navigator.clipboard
    ?.writeText(txt)
    .then(() => toast('DING 内容已复制', 'success'))
    .catch(() => toast('浏览器没给剪贴板权限，手动选一下文本', 'danger'))
}

async function revoke() {
  const d = cur.value
  if (!d) return
  try {
    await dingApi.revoke(d.id)
    d.status = 'revoked'
    revokeDialog.value = false
    toast('已撤回，接收人那边的待办已经清掉', 'danger')
  } catch (e) {
    toast((e as Error).message || '撤回失败，稍后再试', 'danger')
  }
}

async function urge() {
  const d = cur.value
  if (!d) return
  try {
    const { nudgeCount } = await dingApi.nudge(d.id)
    d.nudges = nudgeCount
    toast(`第 ${nudgeCount} 次催办已发出，仍未确认会按策略升级`, 'success')
  } catch (e) {
    toast((e as Error).message || '催办失败，稍后再试', 'danger')
  }
}

/* ---------- 页头：导出 / 新建 ---------- */
function exportDings() {
  exportCsv(
    'DING记录.csv',
    ['编号', '事项', '发起方', '接收方', '接收人数', '级别', '触达方式', '状态', '确认人数', '发送时间'],
    list.value.map((d) => [
      d.id,
      d.title,
      d.from,
      d.to,
      d.receivers,
      d.level,
      d.channel,
      statusText(d.status),
      d.confirmed,
      d.sentAt,
    ]),
  )
  toast(`已导出 ${list.value.length} 条 DING`, 'success')
}

const channels = ['应用内', '短信', '电话', '电话 + 短信']
const newDrawer = ref(false)
const df = reactive({ title: '', level: 'P1', to: '', channel: '应用内' })
const dfErr = ref('')

const levelTip = computed(() => {
  const map: Record<string, string> = {
    P0: '5 分钟未确认自动电话升级到值班主管',
    P1: '30 分钟未确认升级到部门负责人',
    P2: '不升级，只做应用内提醒',
  }
  return map[df.level]
})

async function createDing() {
  const t = df.title.trim()
  const to = df.to.trim()
  if (t.length < 4) {
    dfErr.value = '事项再具体些，至少 4 个字'
    return
  }
  if (!to) {
    dfErr.value = '接收方不能空着'
    return
  }
  const receivers = Math.max(1, to.split('、').filter((s) => s.trim()).length)
  const escalate = { P0: '5 分钟未确认 → 值班主管', P1: '30 分钟未确认 → 部门负责人', P2: '无需升级' }[df.level] ?? '无需升级'
  try {
    const created = (await dingApi.create({
      title: t,
      // 发起人写「管理员」而不是具体人名：真实模式没有可靠来源，宁可不署名也不伪造身份
      from: '管理员',
      to,
      receivers,
      level: df.level,
      channel: df.channel,
      status: 'pending',
      sentAt: '刚刚',
      confirmed: 0,
      escalate,
    })) as (typeof list.value)[number]
    list.value.unshift({ ...created, nudges: created.nudges ?? 0 })
    newDrawer.value = false
    df.title = ''
    df.to = ''
    dfErr.value = ''
    toast(`DING 已发给 ${to}`, 'success')
  } catch (e) {
    dfErr.value = (e as Error).message || '发送失败，稍后再试'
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

/* 加了勾选列后列宽变紧，事项列吃剩余宽度并出省略号 */
.card {
  overflow: hidden;
}

.table {
  table-layout: fixed;
}

.table td.ell {
  display: table-cell;
  max-width: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bulk__tip {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.rule {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin: var(--sp-3) 0 var(--sp-4);
  padding: 10px 12px;
  border-radius: var(--r-1);
  background: var(--c-brand-50);
  font-size: var(--fs-1);
  line-height: 1.7;
  color: var(--t-2);
}

.rule :deep(.x-icon) {
  flex: none;
  margin-top: 3px;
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

/* ---------- 工具栏 ---------- */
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

.chips {
  display: flex;
  gap: 6px;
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
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ch {
  font-size: var(--fs-1);
  color: var(--t-2);
}

.cf {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cf .mono {
  font-size: var(--fs-1);
  color: var(--t-2);
  min-width: 32px;
}

.bar {
  display: block;
  flex: none;
  width: 52px;
  height: 5px;
  border-radius: 999px;
  background: var(--bg-soft);
  overflow: hidden;
}

.bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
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

.status.is-pending i { background: var(--c-warn); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-4) 12%, transparent); }
.status.is-confirmed i { background: var(--c-success); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-3) 12%, transparent); }
.status.is-timeout i { background: var(--c-danger); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-danger) 12%, transparent); }
.status.is-revoked { color: var(--t-4); }
.status.is-revoked i { background: var(--t-4); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-tertiary) 14%, transparent); }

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

.linkbtn.is-muted {
  color: var(--t-3);
}

.linkbtn.is-muted:hover {
  background: var(--bg-soft);
  color: var(--t-1);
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

.table th,
.table td {
  white-space: nowrap;
}

tr {
  cursor: pointer;
}

.w-id { width: 84px; }
.w-from { width: 116px; }
.w-to { width: 120px; }
.w-lv { width: 70px; }
.w-ch { width: 100px; }
.w-cf { width: 112px; }
.w-st { width: 100px; }
.w-tm { width: 108px; }
.w-act { width: 88px; }

/* ---------- 抽屉 ---------- */
.det__hero {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.det__lv {
  flex: none;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: var(--xf-text-inverse);
  letter-spacing: 0.4px;
}

.det__lv.lv-P0 { background: var(--grad-danger); box-shadow: 0 8px 18px -8px color-mix(in srgb, var(--xf-danger) 80%, transparent); }
.det__lv.lv-P1 { background: var(--grad-warn); box-shadow: 0 8px 18px -8px color-mix(in srgb, var(--xf-av-4) 80%, transparent); }
.det__lv.lv-P2 { background: var(--grad-neutral); box-shadow: 0 8px 18px -8px color-mix(in srgb, var(--xf-text-secondary) 70%, transparent); }

.det__meta {
  min-width: 0;
  padding-top: 2px;
}

.det__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  line-height: 1.45;
  color: var(--t-1);
}

.det__tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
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

.kv__wide {
  grid-column: 1 / -1;
}

.kv__wide b {
  white-space: normal;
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

.tl {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 4px;
}

.tl li {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 6px 0 6px 18px;
}

.tl li::before {
  content: '';
  position: absolute;
  left: 4px;
  top: 16px;
  bottom: -2px;
  width: 1px;
  background: var(--bd-1);
}

.tl li:last-child::before {
  display: none;
}

.tl__dot {
  position: absolute;
  left: 0;
  top: 13px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--t-4);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-secondary) 10%, transparent);
}

.tl li.is-brand .tl__dot { background: var(--c-brand); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-brand) 12%, transparent); }
.tl li.is-success .tl__dot { background: var(--c-success); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-3) 12%, transparent); }
.tl li.is-warn .tl__dot { background: var(--c-warn); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-4) 12%, transparent); }
.tl li.is-danger .tl__dot { background: var(--c-danger); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-danger) 12%, transparent); }

.tl__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.tl__body b {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
  line-height: 1.5;
}

.tl__body i {
  font-style: normal;
  font-size: 11px;
  color: var(--t-4);
  line-height: 1.4;
}

.tl__time {
  flex: none;
  font-size: 11px;
  color: var(--t-4);
  padding-top: 2px;
}

.rcv {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.rcv li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px;
  border-radius: 9px;
}

.rcv li:hover {
  background: var(--bg-soft);
}

.rcv__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
}

.rcv__more {
  margin-top: 8px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.adv {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  border-radius: var(--r-2);
  font-size: var(--fs-2);
  line-height: 1.6;
}

.adv p {
  flex: 1;
  min-width: 0;
}

.adv :deep(svg) {
  flex: none;
  margin-top: 2px;
}

.adv.is-timeout {
  background: var(--c-danger-50);
  color: var(--text-danger);
  box-shadow: inset 3px 0 0 var(--c-danger);
}

.adv.is-pending {
  background: var(--c-warn-50);
  color: var(--text-warn);
  box-shadow: inset 3px 0 0 var(--c-warn);
}

.adv.is-confirmed {
  background: var(--c-success-50);
  color: var(--text-success);
  box-shadow: inset 3px 0 0 var(--c-success);
}

.adv.is-revoked {
  background: var(--bg-soft);
  color: var(--t-3);
  box-shadow: inset 3px 0 0 var(--t-4);
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}

/* 1366 以下表格固定列宽已超过可用宽度，「事项」会被压成 0；收起次要的触达/确认，
   保留编号、事项、收发方、级别、状态、时间、操作，详情抽屉里仍能看全。 */
@media (max-width: 1366px) {
  .table .w-ch,
  .table .w-cf {
    display: none;
  }
}
</style>
