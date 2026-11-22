<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>群组与公告</h1>
        <p>群资料、成员规模、发言策略与群公告的统一入口，公告已读率可直接追踪。</p>
      </div>
      <div class="pg-head__act">
        <button class="btn btn--ghost"><XIcon name="download" :size="15" /> 导出群清单</button>
        <button class="btn btn--primary"><XIcon name="plus" :size="15" color="#fff" /> 新建群组</button>
      </div>
    </header>

    <section class="stats">
      <div v-for="s in groupStats" :key="s.label" class="mini" :class="`is-${s.tone}`">
        <span class="mini__ic"><XIcon :name="s.icon" :size="16" color="#fff" /></span>
        <div class="mini__body">
          <span class="mini__label">{{ s.label }}</span>
          <b class="mini__val">{{ s.value }}</b>
          <span class="mini__note">{{ s.note }}</span>
        </div>
      </div>
    </section>

    <div class="card toolbar">
      <label class="search">
        <XIcon name="search" :size="16" color="var(--t-4)" />
        <input v-model="kw" placeholder="搜索群名称 / 群主 / 群号" />
      </label>

      <div class="tabs">
        <button v-for="t in typeTabs" :key="t.key" :class="{ 'is-on': type === t.key }" @click="type = t.key">
          {{ t.label }}
          <span class="tabs__n">{{ countType(t.key) }}</span>
        </button>
      </div>

      <span class="grow" />

      <div class="chips">
        <button v-for="p in policyChips" :key="p.key" :class="{ 'is-on': policy === p.key }" @click="policy = p.key">
          {{ p.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <table class="table">
        <thead>
          <tr>
            <th class="w-id">群号</th>
            <th>群名称</th>
            <th class="w-owner">群主</th>
            <th class="w-mem">成员</th>
            <th class="w-type">类型</th>
            <th class="w-an">公告</th>
            <th class="w-pol">发言策略</th>
            <th class="w-at">创建时间</th>
            <th class="w-act">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="g in paged" :key="g.id" @click="open(g)">
            <td class="mono muted">{{ g.id }}</td>
            <td>
              <div class="gname">
                <XAvatar :name="g.name" :seed="g.id" :size="30" square />
                <span class="gname__t">{{ g.name }}</span>
              </div>
            </td>
            <td class="muted">{{ g.owner }}</td>
            <td class="mono muted">{{ g.members }}</td>
            <td><span class="tag" :class="`tag--${typeTone(g.type)}`">{{ typeText(g.type) }}</span></td>
            <td class="mono muted">{{ g.announcements || '—' }}</td>
            <td><span class="pol" :class="{ 'is-mute': g.policy !== '未禁言' }">{{ g.policy }}</span></td>
            <td class="mono muted">{{ g.createdAt }}</td>
            <td>
              <div class="acts">
                <button class="linkbtn" @click.stop="open(g)">详情</button>
                <button class="linkbtn is-muted" @click.stop><XIcon name="more" :size="14" /></button>
              </div>
            </td>
          </tr>
          <tr v-if="!paged.length">
            <td colspan="9">
              <div class="empty">
                <XIcon name="users" :size="30" color="var(--t-4)" />
                <p>没有匹配的群组</p>
                <button class="btn btn--sm btn--ghost" @click="reset">清空筛选</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <footer class="pager">
        <span class="muted">共 {{ filtered.length }} 条 · 每页 {{ size }} 条</span>
        <span class="grow" />
        <button class="ibtn" :disabled="page === 1" @click="page--"><XIcon name="chevronLeft" :size="15" /></button>
        <button v-for="p in pages" :key="p" class="pg" :class="{ 'is-on': p === page }" @click="page = p">{{ p }}</button>
        <button class="ibtn" :disabled="page === pages" @click="page++"><XIcon name="chevronRight" :size="15" /></button>
      </footer>
    </div>

    <XDrawer v-model="drawer" title="群组详情" :subtitle="cur ? `${cur.id} · ${typeText(cur.type)}群` : ''" :width="500">
      <div v-if="cur" class="det">
        <div class="det__hero">
          <XAvatar :name="cur.name" :seed="cur.id" :size="48" square />
          <div class="det__meta">
            <b>{{ cur.name }}</b>
            <p class="det__desc">{{ cur.desc }}</p>
            <div class="det__tags">
              <span class="tag" :class="`tag--${typeTone(cur.type)}`">{{ typeText(cur.type) }}</span>
              <span class="tag tag--neutral">{{ cur.members }} 位成员</span>
              <span class="tag tag--neutral">{{ cur.policy }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>群号</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>群主</span><b>{{ cur.owner }}</b></li>
          <li><span>成员数</span><b class="mono">{{ cur.members }}</b></li>
          <li><span>创建时间</span><b class="mono">{{ cur.createdAt }}</b></li>
          <li><span>发言策略</span><b>{{ cur.policy }}</b></li>
          <li><span>群机器人</span><b>{{ cur.bots }} 个</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>最近公告</h4>
            <button class="linkbtn">全部 {{ cur.announcements }} 条</button>
          </div>
          <ul v-if="curAnns.length" class="an">
            <li v-for="a in curAnns" :key="a.title">
              <div class="an__top">
                <b>{{ a.title }}</b>
                <span class="tag tag--neutral">{{ a.read }}/{{ a.total }}</span>
              </div>
              <div class="an__meta">{{ a.by }} · {{ a.at }}</div>
              <span class="bar">
                <i :style="{ width: `${(a.read / a.total) * 100}%`, background: readColor(a.read / a.total) }" />
              </span>
            </li>
          </ul>
          <div v-else class="an__none">该群还没有发布过公告</div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>成员预览</h4>
            <span class="blk__sub">共 {{ cur.members }} 位</span>
          </div>
          <div class="mem">
            <XAvatar v-for="(m, i) in memberPreview" :key="i" :name="m" :seed="m" :size="32" class="mem__av" />
            <span class="mem__more">+{{ cur.members - memberPreview.length }}</span>
          </div>
        </section>
      </div>

      <template #footer>
        <button class="btn btn--ghost">成员管理</button>
        <span class="grow" />
        <button class="btn btn--ghost is-danger" @click="dialog = true">解散群组</button>
        <button class="btn btn--primary">发布公告</button>
      </template>
    </XDrawer>

    <XDialog
      v-model="dialog"
      tone="danger"
      :title="cur ? `解散「${cur.name}」？` : '解散该群组？'"
      :desc="cur ? `解散后 ${cur.members} 位成员将立即失去访问，群内消息与文件按留存策略保留 180 天。` : ''"
      confirm-text="确认解散"
      @confirm="dissolve"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { groups, groupStats, announcements } from '@/mock'

const kw = ref('')
const type = ref('all')
const policy = ref('all')
const page = ref(1)
const size = 8

/** 本地副本：解散后即时移除；接后端时改为重新拉取 */
const list = ref(groups.map((g) => ({ ...g })))

const typeTabs = [
  { key: 'all', label: '全部' },
  { key: 'allgroup', label: '全员' },
  { key: 'dept', label: '部门' },
  { key: 'project', label: '项目' },
  { key: 'external', label: '外部' },
]

const policyChips = [
  { key: 'all', label: '全部策略' },
  { key: '未禁言', label: '未禁言' },
  { key: '全员禁言', label: '全员禁言' },
  { key: '仅管理员发言', label: '仅管理员' },
]

function countType(k: string) {
  if (k === 'all') return list.value.length
  if (k === 'allgroup') return list.value.filter((g) => g.type === 'all').length
  return list.value.filter((g) => g.type === k).length
}

const filtered = computed(() =>
  list.value.filter((g) => {
    const okT = type.value === 'all' || (type.value === 'allgroup' ? g.type === 'all' : g.type === type.value)
    const okP = policy.value === 'all' || g.policy === policy.value
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || g.name.toLowerCase().includes(q) || g.owner.toLowerCase().includes(q) || g.id.toLowerCase().includes(q)
    return okT && okP && okQ
  }),
)

const pages = computed(() => Math.max(1, Math.ceil(filtered.value.length / size)))
const paged = computed(() => filtered.value.slice((page.value - 1) * size, page.value * size))

watch([kw, type, policy], () => {
  page.value = 1
})

function reset() {
  kw.value = ''
  type.value = 'all'
  policy.value = 'all'
  page.value = 1
}

function typeText(t: string) {
  return { all: '全员', dept: '部门', project: '项目', external: '外部' }[t] ?? t
}
function typeTone(t: string) {
  return { all: 'brand', dept: 'neutral', project: 'violet', external: 'warn' }[t] ?? 'neutral'
}

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const dialog = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((g) => g.id === curId.value) ?? null)

function open(g: { id: string }) {
  curId.value = g.id
  drawer.value = true
}

const curAnns = computed(() => {
  const g = cur.value
  if (!g) return []
  return announcements[g.id] ?? (g.announcements > 0 ? PLACEHOLDER_ANNS(g.announcements) : [])
})

function PLACEHOLDER_ANNS(n: number) {
  const pool = [
    '本周工作重点与排期确认',
    '系统例行维护通知',
    '本月绩效自评提交提醒',
    '新版操作规范已发布',
  ]
  return pool.slice(0, Math.min(n, 4)).map((title, i) => ({
    title,
    by: '管理员',
    at: `11-1${8 + i} 09:30`,
    read: 12 + i * 3,
    total: 24,
  }))
}

function readColor(r: number) {
  return r >= 0.9 ? 'var(--c-success)' : r >= 0.6 ? 'var(--c-brand)' : 'var(--c-warn)'
}

const MEMBERS = ['张启明', '李雯', '王琳', '陈亦然', '孙皓', '周瑾', '何雨', '郭启']
const memberPreview = computed(() => {
  const g = cur.value
  if (!g) return []
  const seed = Number(g.id.slice(-1))
  const n = Math.min(g.members, 6)
  return Array.from({ length: n }, (_, i) => MEMBERS[(seed + i) % MEMBERS.length])
})

function dissolve() {
  const g = cur.value
  if (!g) return
  list.value = list.value.filter((x) => x.id !== g.id)
  dialog.value = false
  drawer.value = false
  toast(`已解散「${g.name}」`, 'danger')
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
  flex: none;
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
  background: #fff;
  cursor: pointer;
  transition: color 0.16s, border-color 0.16s, background 0.16s;
}

.chips button:hover {
  color: var(--t-1);
}

.chips button.is-on {
  color: var(--c-brand-600);
  border-color: #cfe1ff;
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

.gname {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.gname__t {
  min-width: 0;
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-1);
  font-weight: 550;
}

.pol {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.pol.is-mute {
  color: #94520a;
  background: var(--c-warn-50);
  padding: 3px 7px;
  border-radius: 6px;
}

.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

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
  background: rgba(27, 125, 255, 0.08);
}

.linkbtn.is-muted {
  color: var(--t-3);
}

.linkbtn.is-muted:hover {
  background: var(--bg-soft);
  color: var(--t-1);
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
  color: #fff;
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

.w-id { width: 84px; }
.w-owner { width: 92px; }
.w-mem { width: 76px; }
.w-type { width: 78px; }
.w-an { width: 68px; }
.w-pol { width: 128px; }
.w-at { width: 108px; }
.w-act { width: 92px; }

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
  line-height: 1.4;
  color: var(--t-1);
}

.det__desc {
  margin-top: 5px;
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-3);
}

.det__tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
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
  background: #fff;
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

.an {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.an li {
  padding: 11px 13px;
  border-radius: var(--r-2);
  background: var(--bg-soft);
  transition: background 0.18s;
}

.an li:hover {
  background: #eef2f9;
}

.an__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.an__top b {
  min-width: 0;
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.an__meta {
  margin-top: 4px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.bar {
  display: block;
  margin-top: 9px;
  height: 4px;
  border-radius: 999px;
  background: #e9eef6;
  overflow: hidden;
}

.bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
}

.an__none {
  padding: 22px 0;
  text-align: center;
  font-size: var(--fs-2);
  color: var(--t-4);
  background: var(--bg-soft);
  border-radius: var(--r-2);
}

.mem {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.mem__av {
  box-shadow: 0 3px 9px -3px rgba(16, 24, 40, 0.3);
}

.mem__more {
  height: 32px;
  padding: 0 10px;
  border-radius: 50px;
  display: inline-flex;
  align-items: center;
  font-size: var(--fs-1);
  color: var(--t-3);
  background: var(--bg-soft);
  border: 1px solid var(--bd-1);
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: #fbd4d4;
  background: #fff;
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}
</style>
