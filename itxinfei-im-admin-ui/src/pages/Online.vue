<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>在线用户</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="refreshOnline"><XIcon name="refresh" :size="15" /> 刷新</el-button>
        <el-button plain class="is-danger" :disabled="!list.length" @click="allDialog = true">全部下线</el-button>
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
      <el-input v-model="kw" class="search-el" placeholder="搜索姓名 / 部门 / IP" clearable>
        <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
      </el-input>

      <div class="tabs">
        <button v-for="t in clientTabs" :key="t.key" :class="{ 'is-on': client === t.key }" @click="client = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countClient(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="c in riskChips" :key="c.key" :class="{ 'is-on': risk === c.key }" @click="risk = c.key">{{ c.label }}</button>
      </div>
    </div>

    <div class="card">
      <span id="online-tbl-cap" class="sr-only">在线用户列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="online-tbl-cap">
        <XTable class="clickable" :data="paged" :loading="loading" row-key="id" @row-click="open">
          <el-table-column label="用户" min-width="230">
            <template #default="{ row }">
              <div class="who">
                <XAvatar :name="row.name" :size="30" />
                <div class="who__t">
                  <b>{{ row.name }}</b>
                  <span>{{ row.dept }}</span>
                </div>
                <span v-if="row.abnormal" class="tag tag--danger">异地</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="IP 地址" width="126">
            <template #default="{ row }"><span class="mono muted">{{ row.ip }}</span></template>
          </el-table-column>
          <el-table-column label="登录地" width="110">
            <template #default="{ row }"><span class="muted">{{ row.place }}</span></template>
          </el-table-column>
          <el-table-column label="终端" width="92">
            <template #default="{ row }"><span class="tag tag--neutral">{{ row.ver }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="登录时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.at.slice(5, 16) }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="最后活跃" k="last" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('last')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.last }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <div class="acts">
                <el-button link type="primary" @click.stop="open(row)">详情</el-button>
                <el-button link type="primary" class="is-muted" @click.stop="askKick(row)">下线</el-button>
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
              <XIcon name="globe" :size="30" color="var(--t-4)" />
              <p>{{ list.length ? '没有匹配的在线用户' : '当前没有在线用户' }}</p>
              <el-button v-if="list.length" plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
    </div>

    <XDrawer v-model="drawer" title="会话详情" :subtitle="cur ? cur.id : ''" :width="480">
      <div v-if="cur" class="det">
        <div class="hero">
          <XAvatar :name="cur.name" :size="46" />
          <div class="hero__meta">
            <b>{{ cur.name }}</b>
            <div class="hero__tags">
              <span class="tag tag--neutral">{{ cur.dept }}</span>
              <span class="status is-success"><i />在线</span>
            </div>
          </div>
        </div>

        <div v-if="cur.abnormal" class="warn">
          <XIcon name="alert" :size="16" />
          <p>{{ cur.why }}。先电话确认是本人，再决定是否放行。</p>
        </div>

        <ul class="kv">
          <li><span>会话标识</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>IP 地址</span><b class="mono">{{ cur.ip }}</b></li>
          <li><span>登录地</span><b>{{ cur.place }}</b></li>
          <li><span>终端版本</span><b>{{ cur.ver }}</b></li>
          <li><span>登录方式</span><b>{{ cur.client === 'web' ? '扫码登录' : '账号密码' }}</b></li>
          <li><span>最后活跃</span><b class="mono">{{ cur.last }}</b></li>
          <li class="kv__wide"><span>登录时间</span><b class="mono">{{ cur.at }}</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>最近操作</h4>
            <span class="blk__sub">本次会话内 3 条</span>
          </div>
          <ul class="log">
            <li v-for="(l, i) in recent" :key="i">
              <span class="log__t">{{ l.what }}</span>
              <i class="mono">{{ l.at }}</i>
            </li>
          </ul>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="toast('已发送提醒消息')">发消息提醒</el-button>
        <span class="grow" />
        <el-button plain class="is-danger" @click="askKick(cur!)">强制下线</el-button>
      </template>
    </XDrawer>

    <XDialog
      v-model="kickDialog"
      tone="danger"
      :title="pending ? `让「${pending.name}」下线？` : '让该用户下线？'"
      desc="下线后该用户需要重新登录，未发出的消息会保留在草稿里。"
      confirm-text="确认下线"
      @confirm="doKick"
    />

    <XDialog
      v-model="allDialog"
      tone="danger"
      title="让全部在线用户下线？"
      desc="所有会话立即失效，用户需重新登录。通常只在系统维护时使用。"
      confirm-text="全部下线"
      @confirm="doKickAll"
    />
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable, relMinutes } from '@/composables/useTable'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { onlineUsers, onlineStats } from '@/mock'
import { onlineApi } from '@/api'

const kw = ref('')
const client = ref('all')
const risk = ref('all')

type Session = (typeof onlineUsers)[number]
const list = ref<Session[]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await onlineApi.list()) as unknown as Session[]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)
const removed = ref(0)

const clientTabs = [
  { key: 'all', label: '全部' },
  { key: 'pc', label: 'PC 端' },
  { key: 'mobile', label: '移动端' },
  { key: 'web', label: 'Web 端' },
]

const riskChips = [
  { key: 'all', label: '全部会话' },
  { key: 'abnormal', label: '异地登录' },
]

/**
 * 统计卡：一律按当前列表实时计算。真实接口没返回的口径（今日登录）显示「—」，
 * 不再用写死的基数（1286）冒充在线人数。
 */
const stats = computed(() =>
  onlineStats.map((s) => {
    if (s.label === '当前在线') {
      return { ...s, value: String(Math.max(list.value.length - removed.value, 0)) }
    }
    if (s.label === '移动端占比') {
      const mobileN = list.value.filter((u) => u.client === 'mobile').length
      const pct = list.value.length ? `${Math.round((mobileN / list.value.length) * 100)}%` : '—'
      return { ...s, value: pct, note: '按当前会话客户端类型' }
    }
    if (s.label === '今日登录') return { ...s, value: '—', note: '暂无统计口径' }
    if (s.label === '异地登录') {
      return { ...s, value: String(list.value.filter((u) => u.abnormal).length) }
    }
    return s
  }),
)

function countClient(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((u) => u.client === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, client, risk })

const filtered = computed(() =>
  list.value.filter((u) => {
    const okC = client.value === 'all' || u.client === client.value
    const okR = risk.value === 'all' || u.abnormal
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || u.name.includes(q) || u.dept.toLowerCase().includes(q) || u.ip.includes(q)
    return okC && okR && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (o) => o.at, last: (o) => relMinutes(o.last) },
})
function reset() {
  kw.value = ''
  client.value = 'all'
  risk.value = 'all'
  page.value = 1
}

/* ---------- 抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((u) => u.id === curId.value) ?? null)

function open(u: Session) {
  curId.value = u.id
  drawer.value = true
}

const recent = computed(() => {
  const u = cur.value
  if (!u) return []
  const hm = u.at.slice(11, 16)
  const t = (i: number) => {
    const [h, m] = hm.split(':').map(Number)
    const d = h * 60 + m + i * 9
    return `${String(Math.floor(d / 60) % 24).padStart(2, '0')}:${String(d % 60).padStart(2, '0')}`
  }
  return [
    { what: '登录成功，加载会话列表', at: t(0) },
    { what: `打开「${u.dept}」相关 3 个会话`, at: t(1) },
    { what: '发送 4 条消息，查看 1 个文件', at: t(2) },
  ]
})

/* ---------- 下线 ---------- */
const kickDialog = ref(false)
const allDialog = ref(false)
const pendingId = ref('')
const pending = computed(() => list.value.find((u) => u.id === pendingId.value) ?? null)

function refreshOnline() {
  const at = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  toast(`在线状态已刷新 · ${at}`, 'success')
}

function askKick(u: Session) {
  pendingId.value = u.id
  kickDialog.value = true
}

async function doKick() {
  const u = pending.value
  if (!u) return
  try {
    await onlineApi.kick(u.id)
    list.value = list.value.filter((x) => x.id !== u.id)
    removed.value++
    toast(`「${u.name}」已强制下线`, 'warn')
  } catch (e) {
    toast((e as Error).message || '下线失败，稍后再试', 'danger')
  } finally {
    kickDialog.value = false
    drawer.value = false
  }
}

async function doKickAll() {
  const before = list.value.length
  try {
    const res = (await onlineApi.kickAll()) as { kicked?: number } | void
    const kicked = (res && res.kicked) || before
    list.value = []
    removed.value += kicked
    page.value = 1
    allDialog.value = false
    drawer.value = false
    toast(`${kicked} 个会话已全部下线`, 'warn')
  } catch (e) {
    allDialog.value = false
    toast((e as Error).message || '操作失败，稍后再试', 'danger')
  }
}
</script>

<style scoped>
.w-user { width: 232px; }
.w-ip { width: 136px; }
.w-place { width: 90px; }
.w-client { width: 128px; }
.w-at { width: 124px; }
.w-last { width: 104px; }
.w-act { width: 104px; }

.who {
  display: flex;
  align-items: center;
  gap: 9px;
}

.who__t {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.who__t b {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
  white-space: nowrap;
}

.who__t span {
  font-size: 11px;
  color: var(--t-4);
  white-space: nowrap;
}

.hero {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.hero__meta b {
  display: block;
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.hero__tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
}

.warn {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: var(--sp-3);
  padding: 12px 14px;
  border-radius: var(--r-2);
  background: var(--c-danger-50);
  color: var(--text-danger);
  font-size: var(--fs-2);
  line-height: 1.6;
  box-shadow: inset 3px 0 0 var(--c-danger);
}

.warn :deep(svg) {
  flex: none;
  margin-top: 2px;
}

.warn p {
  flex: 1;
}

.log {
  display: flex;
  flex-direction: column;
}

.log li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 12px;
  border-radius: var(--r-1);
  font-size: var(--fs-2);
  color: var(--t-2);
}

.log li:nth-child(odd) {
  background: var(--bg-brand-ghost);
}

.log__t {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log li i {
  flex: none;
  font-style: normal;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}

.btn:disabled.is-danger {
  color: var(--c-danger);
}
</style>
