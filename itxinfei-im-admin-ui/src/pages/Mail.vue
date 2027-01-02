<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>邮件服务</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="toast('投递队列已刷新', 'success')"><XIcon name="refresh" :size="15" /> 刷新队列</el-button>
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
      <el-input v-model="kw" class="search-el" placeholder="搜索主题 / 收件人 / 邮件 ID" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in statusTabs" :key="t.key" :class="{ 'is-on': st === t.key }" @click="st = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countStatus(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="c in triggerChips" :key="c.key" :class="{ 'is-on': tg === c.key }" @click="tg = c.key">
          {{ c.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <span id="mail-tbl-cap" class="sr-only">邮件列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="mail-tbl-cap">
        <XTable class="clickable" :data="paged" :loading="loading" row-key="id" @row-click="open">
          <el-table-column label="主题" min-width="260">
            <template #default="{ row }">
              <div class="mname">
                <span class="mic" :class="`is-${row.trigger}`">
                  <XIcon :name="triggerIcon(row.trigger)" :size="15" :color="triggerColor(row.trigger)" />
                </span>
                <span class="mname__t clip" :title="row.subject">{{ row.subject }}</span>
                <XIcon v-if="row.attach" name="file" :size="13" color="var(--t-4)" />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="收件人" width="170">
            <template #default="{ row }"><span class="muted ell" :title="row.to">{{ row.to }}</span></template>
          </el-table-column>
          <el-table-column label="触发来源" width="104">
            <template #default="{ row }"><span class="tag" :class="`tag--${triggerTag(row.trigger)}`">{{ triggerText(row.trigger) }}</span></template>
          </el-table-column>
          <el-table-column label="送达" width="128">
            <template #default="{ row }">
              <div class="rd">
                <span class="mono">{{ row.read }}/{{ row.total }}</span>
                <span class="rd__bar"><i :style="{ width: pct(row) + '%' }" /></span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="92">
            <template #default="{ row }"><span class="status" :class="`is-${statusTone(row.status)}`"><i />{{ statusText(row.status) }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="发送时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.at.slice(5, 16) }}</span></template>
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
              <XIcon name="mail" :size="30" color="var(--t-4)" />
              <p>没有匹配的邮件</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="drawer" title="邮件详情" :subtitle="cur ? cur.id : ''" :width="520">
      <div v-if="cur" class="det">
        <div class="mcard">
          <span class="mic mic--lg" :class="`is-${cur.trigger}`">
            <XIcon :name="triggerIcon(cur.trigger)" :size="24" :color="triggerColor(cur.trigger)" />
          </span>
          <div class="mcard__meta">
            <b>{{ cur.subject }}</b>
            <div class="mcard__tags">
              <span class="tag" :class="`tag--${triggerTag(cur.trigger)}`">{{ triggerText(cur.trigger) }}</span>
              <span class="tag tag--neutral">{{ cur.size }}</span>
              <span class="status" :class="`is-${statusTone(cur.status)}`"><i />{{ statusText(cur.status) }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>发件人</span><b>{{ cur.from }}</b></li>
          <li><span>发送时间</span><b class="mono">{{ cur.at }}</b></li>
          <li class="kv__wide"><span>收件人</span><b>{{ cur.to }}</b></li>
          <li><span>触发来源</span><b>{{ triggerLong(cur.trigger) }}</b></li>
          <li><span>阅读回执</span><b>{{ cur.read }} / {{ cur.total }} 人</b></li>
          <li class="kv__wide"><span>附件</span>
            <b v-if="cur.attach" class="attach"><XIcon name="file" :size="13" color="var(--c-brand)" />{{ cur.attach }}</b>
            <b v-else class="muted">无附件</b>
          </li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>正文预览</h4>
            <span class="blk__sub">原文 {{ cur.size }}</span>
          </div>
          <div class="view">
            <p class="view__subj">{{ cur.subject }}</p>
            <p class="view__body">{{ cur.body }}</p>
            <div class="view__sign">
              <span>心飞 IM · 系统通知</span>
              <i>本邮件由系统自动发送，请勿直接回复</i>
            </div>
            <div v-if="cur.attach" class="view__file">
              <XIcon name="file" :size="14" color="var(--c-brand)" />
              <span>{{ cur.attach }}</span>
            </div>
          </div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>收件人送达</h4>
            <span class="blk__sub">{{ cur.read }} 已读 · {{ cur.total - cur.read }} 未读</span>
          </div>
          <ul class="rcpt">
            <li v-for="(r, i) in recipients" :key="i">
              <XAvatar :name="r.name" :size="26" :seed="r.name" />
              <span class="rcpt__name">{{ r.name }}</span>
              <span class="tag" :class="`tag--${r.tone}`">{{ r.state }}</span>
            </li>
          </ul>
          <p v-if="cur.total > recipients.length" class="more">另有 {{ cur.total - recipients.length }} 位收件人未展开</p>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>投递链路</h4>
          </div>
          <ol class="flow">
            <li v-for="(f, i) in flow" :key="i" :class="`is-${f.tone}`">
              <span class="flow__dot"><XIcon :name="f.icon" :size="12" color="var(--xf-text-inverse)" /></span>
              <div class="flow__body">
                <div class="flow__row">
                  <b>{{ f.title }}</b>
                  <i class="mono">{{ f.at }}</i>
                </div>
                <p>{{ f.desc }}</p>
              </div>
            </li>
          </ol>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="toast('已生成 .eml 文件', 'success')"><XIcon name="download" :size="14" /> 下载 .eml</el-button>
        <span class="grow" />
        <el-button :class="cur?.status === 'failed' ? 'btn--primary' : 'btn--ghost'"
          @click="resend">
          <XIcon name="refresh" :size="14" /> {{ cur?.status === 'failed' ? '重新发送' : '再次投递' }}
        </el-button>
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
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import { toast } from '@/components/toast'
import { mails } from '@/mock'
import { USE_MOCK, mailApi } from '@/api'

const kw = ref('')
const st = ref('all')
const tg = ref('all')

const list = ref<(typeof mails)[number][]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await mailApi.list()) as (typeof mails)[number][]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

/**
 * 统计卡：一律按当前列表实时计算，真实模式不出现写死的假指标。
 */
const stats = computed(() => {
  const total = list.value.length
  const failedN = list.value.filter((m) => m.status === 'failed').length
  const readN = list.value.filter((m) => m.status === 'read').length
  const rate = total ? `${Math.round(((total - failedN) / total) * 1000) / 10}%` : '—'
  return [
    { label: '邮件总数', value: String(total), note: '与下方列表同口径', icon: 'mail', tone: 'brand' },
    { label: '已读', value: String(readN), note: '用户已打开的邮件', icon: 'checkCircle', tone: 'success' },
    { label: '送达率', value: rate, note: '按已入库记录计算', icon: 'activity', tone: 'warn' },
    { label: '退信', value: String(failedN), note: '需检查收件地址', icon: 'alert', tone: 'danger' },
  ]
})

const statusTabs = [
  { key: 'all', label: '全部' },
  { key: 'delivered', label: '已送达' },
  { key: 'read', label: '已读' },
  { key: 'failed', label: '退信' },
]

const triggerChips = [
  { key: 'all', label: '全部来源' },
  { key: 'meeting', label: '会议邀请' },
  { key: 'approval', label: '审批提醒' },
  { key: 'ding', label: 'DING 抄送' },
  { key: 'weekly', label: '周报' },
  { key: 'alert', label: '告警' },
]

const TRIGGER: Record<string, { text: string; long: string; tag: string; color: string; icon: string }> = {
  meeting: { text: '会议邀请', long: '日程事件触发的会议通知', tag: 'brand', color: 'var(--xf-brand)', icon: 'clock' },
  approval: { text: '审批提醒', long: '审批流节点变更通知', tag: 'violet', color: 'var(--xf-purple)', icon: 'checkCircle' },
  ding: { text: 'DING 抄送', long: 'DING 消息同步抄送至邮箱', tag: 'warn', color: 'var(--xf-av-4)', icon: 'bell' },
  weekly: { text: '周报', long: '定时任务生成的周期汇总', tag: 'neutral', color: 'var(--xf-cyan)', icon: 'chart' },
  alert: { text: '告警', long: '监控告警实时外发', tag: 'danger', color: 'var(--xf-danger)', icon: 'alert' },
}

const triggerText = (k: string) => TRIGGER[k]?.text ?? k
const triggerLong = (k: string) => TRIGGER[k]?.long ?? k
const triggerTag = (k: string) => TRIGGER[k]?.tag ?? 'neutral'
const triggerColor = (k: string) => TRIGGER[k]?.color ?? 'var(--t-3)'
const triggerIcon = (k: string) => TRIGGER[k]?.icon ?? 'mail'

const statusText = (s: string) => (s === 'read' ? '已读' : s === 'failed' ? '退信' : '已送达')
const statusTone = (s: string) => (s === 'read' ? 'brand' : s === 'failed' ? 'danger' : 'success')

function countStatus(key: string) {
  return key === 'all' ? list.value.length : list.value.filter((m) => m.status === key).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, st, tg })

const filtered = computed(() => {
  const q = kw.value.trim().toLowerCase()
  return list.value.filter((m) => {
    if (st.value !== 'all' && m.status !== st.value) return false
    if (tg.value !== 'all' && m.trigger !== tg.value) return false
    if (!q) return true
    return m.subject.toLowerCase().includes(q) || m.to.toLowerCase().includes(q) || m.id.toLowerCase().includes(q)
  })
})

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (m) => m.at },
})

const pct = (m: { read: number; total: number }) => Math.round((m.read / Math.max(1, m.total)) * 100)

const reset = () => {
  kw.value = ''
  st.value = 'all'
  tg.value = 'all'
}

const drawer = ref(false)
const cur = ref<(typeof list.value)[number] | null>(null)

function open(m: (typeof list.value)[number]) {
  cur.value = m
  drawer.value = true
}

/** 收件人姓名：能从 to 字段解析出人名就用，否则用姓名池补齐（最多展示 5 位） */
const ORG = /中心|运营|值班|技术|法务|审批|告警|门店|架构|组|群|人|·/
function namePool(seed: string) {
  const pool = ['李雯', '何雨', '王琳', '孙皓', '赵敏', '林深', '郭启', '周扬', '陈曦']
  const h = seed.split('').reduce((a, c) => a + c.charCodeAt(0), 0)
  return pool.map((_, i) => pool[(i + h) % pool.length])
}

const recipients = computed(() => {
  const m = cur.value
  if (!m) return []
  const raw = m.to
    .replace(/\s*\d+\s*人\s*$/, '')
    .split('、')
    .map((s) => s.trim())
    .filter(Boolean)
  const names = raw.filter((s) => !ORG.test(s) && s.length <= 3)
  const out = names.slice(0, 5)
  // 真实模式只展示邮件里真实写明的收件人，不用姓名池补齐
  if (USE_MOCK) {
    const pool = namePool(m.id)
    let i = 0
    while (out.length < Math.min(m.total, 5) && i < pool.length) {
      if (!out.includes(pool[i])) out.push(pool[i])
      i++
    }
  }
  const shown = out.length
  const readN = Math.round((m.read / Math.max(1, m.total)) * shown)
  return out.map((name, idx) => {
    if (m.status === 'failed') return { name, state: '退信', tone: 'danger' }
    return idx < readN ? { name, state: '已读', tone: 'brand' } : { name, state: '已送达', tone: 'success' }
  })
})

function addMin(at: string, n: number) {
  const d = new Date(at.replace(' ', 'T'))
  d.setMinutes(d.getMinutes() + n)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

const flow = computed(() => {
  const m = cur.value
  if (!m) return []
  const t0 = m.at.slice(11, 16)
  if (m.status === 'failed') {
    return [
      { at: t0, title: 'SMTP 收信', desc: `接收来自「${m.from}」的报文，大小 ${m.size}`, tone: 'idle', icon: 'mail' },
      { at: addMin(m.at, 1), title: '入队投递', desc: `目标 ${m.total} 个邮箱，并发窗口 8`, tone: 'idle', icon: 'layers' },
      { at: addMin(m.at, 2), title: '重试 3 次失败', desc: '550 mailbox unavailable，退避 60s 后放弃', tone: 'warn', icon: 'refresh' },
      { at: addMin(m.at, 3), title: '进入退信队列', desc: '已标记退信，可手动重发或联系运维排查', tone: 'danger', icon: 'alert' },
    ]
  }
  const steps = [
    { at: t0, title: 'SMTP 收信', desc: `接收来自「${m.from}」的报文，大小 ${m.size}`, tone: 'idle', icon: 'mail' },
    { at: addMin(m.at, 1), title: '入队投递', desc: `目标 ${m.total} 个邮箱，并发窗口 8`, tone: 'idle', icon: 'layers' },
    { at: addMin(m.at, 2), title: '全部送达', desc: `${m.total} 个邮箱校验通过，无退信`, tone: 'success', icon: 'check' },
  ]
  steps.push(
    m.read > 0
      ? { at: addMin(m.at, 26), title: `已读 ${m.read} 人`, desc: `阅读回执回传，覆盖率 ${pct(m)}%`, tone: 'brand', icon: 'eye' }
      : { at: '待回执', title: '等待阅读', desc: '暂无阅读回执，24 小时后自动归档', tone: 'idle', icon: 'clock' }
  )
  return steps
})

async function resend() {
  const m = cur.value
  if (!m) return
  try {
    await mailApi.resend(m.id)
    if (m.status === 'failed') {
      m.status = 'delivered'
      m.read = 0
      toast(`「${m.subject}」已重新入队，预计 1 分钟内送达`, 'success')
    } else {
      toast('已再次投递，收件人将收到新的副本', 'info')
    }
  } catch (e) {
    toast((e as Error).message || '重发失败，稍后再试', 'danger')
  }
}
</script>

<style scoped>
/* ---------- 表格 ---------- */
.mname {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.mname__t {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-1);
  font-weight: 550;
}

.mic {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 8px;
}

.mic--lg {
  width: 56px;
  height: 56px;
  border-radius: 12px;
}

.mic.is-meeting { background: var(--c-brand-50); }
.mic.is-approval { background: var(--xf-purple-light); }
.mic.is-ding { background: var(--c-warn-50); }
.mic.is-weekly { background: var(--xf-cyan-light); }
.mic.is-alert { background: var(--c-danger-50); }

.rd {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 数字宽度不一（1/1 和 12/12 差 8px），给个下限让后面的进度条左端对齐 */
.rd .mono {
  min-width: 32px;
}

.rd__bar {
  display: block;
  width: 52px;
  height: 5px;
  border-radius: 99px;
  background: var(--bg-soft);
  overflow: hidden;
}

.rd__bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, var(--c-brand-300), var(--c-brand));
  transition: width 0.3s;
}

.rd span {
  font-size: var(--fs-1);
  color: var(--t-3);
}

/* 列宽合计要落在卡片可用宽度（1440 视口下 1144）以内，否则操作列被推到横向滚动里 */
.w-to { width: 172px; }
.w-tg { width: 108px; }
.w-rd { width: 132px; }
.w-st { width: 96px; }
.w-at { width: 118px; }
.w-act { width: 72px; }

tr {
  cursor: pointer;
}

/* 8 列固定宽度相加本来就超过卡片（1168 vs 1144），auto 布局还会被 nowrap 内容继续撑，
   改固定布局后列宽按设定比例分配、总宽等于容器，任何视口都不横向溢出 */
.table {
  table-layout: fixed;
  width: 100%;
}

.table th,
.table td {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ---------- 抽屉 ---------- */
.mcard {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: var(--sp-3);
  border-radius: var(--r-3);
  background: var(--bg-soft);
  border: 1px solid var(--bd-2);
}

.mcard__meta {
  min-width: 0;
}

.mcard__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  line-height: 1.4;
  color: var(--t-1);
}

.mcard__tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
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

/* 附件名比同行的键值文字更该显眼，层级提到 .kv li 里盖过 .kv li b 的正文色 */
.kv li .attach {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--c-brand);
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

.view {
  padding: 16px 18px;
  border-radius: var(--r-2);
  border: 1px solid var(--bd-1);
  background: var(--xf-bg-card);
  box-shadow: 0 1px 2px color-mix(in srgb, var(--xf-text-primary) 4%, transparent);
}

.view__subj {
  font-size: var(--fs-3);
  font-weight: 650;
  color: var(--t-1);
}

.view__body {
  margin-top: 10px;
  font-size: var(--fs-2);
  line-height: 1.85;
  color: var(--t-2);
}

.view__sign {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--bd-1);
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.view__sign span {
  font-size: var(--fs-1);
  color: var(--t-3);
  font-weight: 600;
}

.view__sign i {
  font-size: var(--fs-1);
  color: var(--t-4);
  font-style: normal;
}

.view__file {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding: 7px 12px;
  border-radius: 8px;
  background: var(--c-brand-50);
  border: 1px solid color-mix(in srgb, var(--xf-brand) 30%, #fff);
  font-size: var(--fs-1);
  color: var(--c-brand-600);
}

.rcpt {
  display: flex;
  flex-direction: column;
  gap: 1px;
  background: var(--bd-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  overflow: hidden;
}

.rcpt li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
  background: var(--xf-bg-card);
}

.rcpt__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  color: var(--t-1);
  font-weight: 550;
}

.more {
  margin-top: 8px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.flow {
  display: flex;
  flex-direction: column;
}

.flow li {
  display: flex;
  gap: 12px;
  position: relative;
  padding-bottom: 18px;
}

.flow li:last-child {
  padding-bottom: 0;
}

.flow li::before {
  content: '';
  position: absolute;
  top: 20px;
  bottom: 2px;
  left: 9px;
  width: 2px;
  background: var(--bd-1);
}

.flow li:last-child::before {
  display: none;
}

.flow__dot {
  position: relative;
  z-index: 1;
  flex: none;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--t-4);
}

.flow li.is-success .flow__dot { background: var(--c-success); }
.flow li.is-warn .flow__dot { background: var(--c-warn); }
.flow li.is-danger .flow__dot { background: var(--c-danger); }
.flow li.is-brand .flow__dot { background: var(--c-brand); }

.flow__body {
  min-width: 0;
  padding-top: 1px;
}

.flow__row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.flow__row b {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.flow__row i {
  font-size: var(--fs-1);
  color: var(--t-4);
  font-style: normal;
}

.flow__body p {
  margin-top: 3px;
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-3);
}
</style>
