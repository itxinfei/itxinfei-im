<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>群组与公告</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="exportGroups"><XIcon name="download" :size="15" /> 导出群清单</el-button>
        <el-button type="primary" @click="newGroupDrawer = true"><XIcon name="plus" :size="15" color="var(--xf-text-inverse)" /> 新建群组</el-button>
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
      <el-input v-model="kw" class="search-el" placeholder="搜索群名称 / 群主 / 群号" clearable>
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
        <button v-for="p in policyChips" :key="p.key" :class="{ 'is-on': policy === p.key }" @click="policy = p.key">
          {{ p.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <span id="groups-tbl-cap" class="sr-only">群组列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="groups-tbl-cap">
        <XTable class="clickable" :data="paged" :loading="loading" row-key="id" @row-click="open">
          <el-table-column label="群号" width="104">
            <template #default="{ row }"><span class="mono muted">{{ row.id }}</span></template>
          </el-table-column>
          <el-table-column label="群名称" min-width="220">
            <template #default="{ row }">
              <div class="gname">
                <XAvatar :name="row.name" :seed="row.id" :size="30" square />
                <span class="gname__t">{{ row.name }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="群主" width="96">
            <template #default="{ row }"><span class="muted">{{ row.owner }}</span></template>
          </el-table-column>
          <el-table-column width="88" align="right">
            <template #header><SortTh label="成员" k="members" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('members')" /></template>
            <template #default="{ row }"><span class="mono muted num">{{ row.members }}</span></template>
          </el-table-column>
          <el-table-column label="类型" width="88">
            <template #default="{ row }"><span class="tag" :class="`tag--${typeTone(row.type)}`">{{ typeText(row.type) }}</span></template>
          </el-table-column>
          <el-table-column label="公告" width="72" align="right">
            <template #default="{ row }"><span class="mono muted num">{{ row.announcements || '—' }}</span></template>
          </el-table-column>
          <el-table-column label="发言策略" width="104">
            <template #default="{ row }"><span class="pol" :class="{ 'is-mute': row.policy !== '未禁言' }">{{ row.policy }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="创建时间" k="createdAt" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('createdAt')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.createdAt }}</span></template>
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
              <XIcon name="users" :size="30" color="var(--t-4)" />
              <p>没有匹配的群组</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" @size="setSize" @page="setPage" />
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
            <el-button link type="primary" @click="toast(`共 ${cur.announcements} 条公告，这里显示最近 3 条`, 'info')">全部 {{ cur.announcements }} 条</el-button>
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
        <el-button plain @click="memDrawer = true">成员管理</el-button>
        <span class="grow" />
        <el-button plain class="is-danger" @click="dialog = true">解散群组</el-button>
        <el-button type="primary" @click="openPub">发布公告</el-button>
      </template>
    </XDrawer>

    <!-- 新建群组 -->
    <XDrawer v-model="newGroupDrawer" title="新建群组" subtitle="建好后在客户端拉人进群" :width="460">
      <div class="pub">
        <div class="pub__lb">群名称</div>
        <el-input v-model="gf.name" class="pub__in" maxlength="24" show-word-limit placeholder="例如：华东区 Q4 冲刺群" />

        <div class="pub__lb">群类型</div>
        <div class="chips">
          <button
            v-for="t in groupTypes"
            :key="t.key"
            class="chip"
            :class="{ 'is-on': gf.type === t.key }"
            @click="gf.type = t.key"
          >
            {{ t.label }}
          </button>
        </div>

        <div class="pub__lb pub__lb--gap">初始成员数</div>
        <el-input-number v-model="gf.members" class="pub__in" :min="3" :max="500" :step="1" controls-position="right" />

        <div class="pub__row">
          <div class="pub__rt">
            <b>默认全员禁言</b>
            <span>只允许群主和管理员发言，适合公告型群</span>
          </div>
          <el-switch v-model="gf.muted" />
        </div>

        <p v-if="gfErr" class="pub__err">{{ gfErr }}</p>
      </div>
      <template #footer>
        <el-button plain @click="newGroupDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="createGroup">创建群组</el-button>
      </template>
    </XDrawer>

    <!-- 发布公告 -->
    <XDrawer v-model="pubDrawer" title="发布公告" :subtitle="cur ? cur.name : ''" :width="480">
      <div class="pub">
        <div class="pub__lb">公告标题</div>
        <el-input v-model="pubTitle" class="pub__in" maxlength="40" show-word-limit placeholder="本周工作重点与排期确认" />

        <div class="pub__lb">正文</div>
        <el-input
          v-model="pubBody"
          class="pub__ta"
          type="textarea"
          :rows="6"
          maxlength="500"
          show-word-limit
          placeholder="写清楚要谁做什么、什么时候截止。群公告会置顶在会话里。"
        />

        <div class="pub__row">
          <div class="pub__rt">
            <b>同时发一条 DING</b>
            <span>未设置免打扰的 {{ cur?.members }} 位成员会收到提醒</span>
          </div>
          <el-switch v-model="pubDing" />
        </div>

        <p v-if="pubErr" class="pub__err">{{ pubErr }}</p>
        <p v-else class="pub__tip">发布后成员可在群公告里查看，已读率会实时回传。</p>
      </div>

      <template #footer>
        <el-button plain @click="pubDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="publish">发布公告</el-button>
      </template>
    </XDrawer>

    <!-- 成员管理 -->
    <XDrawer v-model="memDrawer" title="成员管理" :subtitle="cur ? `${cur.name} · ${cur.members} 人` : ''" :width="480">
      <div class="mm">
        <el-button v-if="!memPick" class="mm__add" text bg @click="openPick">
          <XIcon name="plus" :size="14" /> 添加成员
        </el-button>

        <div v-else class="mpick">
          <div class="mpick__head">
            <span>从通讯录选人</span>
            <el-button link type="primary" @click="memPick = false">收起</el-button>
          </div>
          <ul class="mpick__list">
            <li v-for="c in candView" :key="c.id" :class="{ 'is-on': isPicked(c.id) }">
              <XCheck :label="`选择 ${c.name} 加入本群`" :checked="isPicked(c.id)" :disabled="memBusy" @toggle="togglePick(c.id)" />
              <XAvatar :name="c.name" :seed="c.id" :size="30" />
              <div class="mpick__t" @click="togglePick(c.id)">
                <b>{{ c.name }}</b>
                <span>{{ c.dept }}</span>
              </div>
            </li>
          </ul>
          <p v-if="cands.length > CAND_PREVIEW" class="mpick__more">
            <el-button link type="primary" @click="candOpen = !candOpen">
              {{ candOpen ? '收起' : `还有 ${cands.length - CAND_PREVIEW} 位，展开全部` }}
            </el-button>
          </p>
          <p v-if="!cands.length" class="mpick__empty">通讯录里的人都已在群里了</p>
          <div v-else class="mpick__act">
            <el-button link type="primary" @click="pickAll">{{ allPicked ? '取消全选' : '全选' }}</el-button>
            <span class="mpick__n">已选 {{ picks.length }} 位</span>
            <el-button type="primary" size="small" :disabled="!picks.length || memBusy" @click="addMany">
              {{ memBusy ? '加入中…' : picks.length ? `加入 ${picks.length} 位` : '加入' }}
            </el-button>
          </div>
        </div>

        <div class="mm__bar">
          <el-input v-model="memKw" class="search-el" placeholder="搜索成员姓名 / 部门" clearable>
            <template #prefix><XIcon name="search" :size="15" color="var(--t-3)" /></template>
          </el-input>
          <div class="chips">
            <button
              v-for="r in memRoles"
              :key="r.key"
              class="chip"
              :class="{ 'is-on': memRole === r.key }"
              @click="memRole = r.key"
            >
              {{ r.label }}
            </button>
          </div>
        </div>

        <div v-if="memLoading" class="loading" role="status">正在拉取成员…</div>
        <div v-else-if="memFailed" class="alert" role="alert">
          <p>没取到成员数据，这里的空不是「该群没有成员」</p>
          <el-button link type="primary" @click="loadMembers">重试</el-button>
        </div>
        <ul v-else class="mlist">
          <li v-for="m in memFiltered" :key="m.name">
            <XAvatar :name="m.name" :seed="m.id" :size="34" />
            <div class="mlist__t">
              <b>{{ m.name }}</b>
              <span>{{ m.dept }} · 加入于 {{ m.at }}</span>
            </div>
            <span class="tag" :class="`tag--${roleTone(m.role)}`">{{ m.role }}</span>
            <el-button link type="primary" :disabled="m.role === '群主' || memBusy"
              @click="removeMem(m)">
              移出
            </el-button>
          </li>
        </ul>
        <div v-if="!memLoading && !memFailed && !memFiltered.length" class="empty">
          {{ memberList.length ? '没有匹配的成员' : '该群还没有成员' }}
        </div>
      </div>

      <template #footer>
        <span class="grow" />
        <el-button plain @click="memDrawer = false">关闭</el-button>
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
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import Pager from '@/components/Pager.vue'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XCheck from '@/components/XCheck.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { exportCsv } from '@/components/download'
import { groups, announcements } from '@/mock'
import { USE_MOCK, groupApi, userApi } from '@/api'

const kw = ref('')
const type = ref('all')
const policy = ref('all')

/** 本地副本：解散后即时移除；接后端时改为重新拉取 */
const list = ref<(typeof groups)[number][]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await groupApi.list()) as (typeof groups)[number][]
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
const stats = computed(() => [
  { label: '群总数', value: String(list.value.length), note: '与下方列表同口径', icon: 'users', tone: 'brand' },
  {
    label: '全员群',
    value: String(list.value.filter((g) => g.type === 'all').length),
    note: '面向全公司的群',
    icon: 'chat',
    tone: 'success',
  },
  {
    label: '公告总数',
    value: String(list.value.reduce((n, g) => n + (g.announcements || 0), 0)),
    note: '含已撤回公告',
    icon: 'bell',
    tone: 'warn',
  },
  {
    label: '禁言中',
    value: String(list.value.filter((g) => g.policy !== '未禁言').length),
    note: '含全员禁言与仅管理员',
    icon: 'lock',
    tone: 'danger',
  },
])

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

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, type, policy })

const filtered = computed(() =>
  list.value.filter((g) => {
    const okT = type.value === 'all' || (type.value === 'allgroup' ? g.type === 'all' : g.type === type.value)
    const okP = policy.value === 'all' || g.policy === policy.value
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || g.name.toLowerCase().includes(q) || g.owner.toLowerCase().includes(q) || g.id.toLowerCase().includes(q)
    return okT && okP && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { members: (g) => g.members, createdAt: (g) => g.createdAt },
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

/**
 * 公告本地副本：发布后插到最前面；接后端时改为提交成功后回拉。
 * 真实模式不预置任何演示公告，空群就是空态，不拿占位公告冒充。
 */
const annsLocal = ref<Record<string, { title: string; by: string; at: string; read: number; total: number }[]>>(
  USE_MOCK ? Object.fromEntries(Object.entries(announcements).map(([k, v]) => [k, v.map((a) => ({ ...a }))])) : {},
)

const curAnns = computed(() => {
  const g = cur.value
  if (!g) return []
  return annsLocal.value[g.id] ?? []
})

function readColor(r: number) {
  return r >= 0.9 ? 'var(--c-success)' : r >= 0.6 ? 'var(--c-brand)' : 'var(--c-warn)'
}

/** 详情里的头像用成员管理同一份数据，两处名单不会打架 */
const memberPreview = computed(() => memberList.value.slice(0, 6).map((m) => m.name))

async function dissolve() {
  const g = cur.value
  if (!g) return
  try {
    await groupApi.remove(g.id)
    list.value = list.value.filter((x) => x.id !== g.id)
    dialog.value = false
    drawer.value = false
    toast(`已解散「${g.name}」`, 'danger')
  } catch (e) {
    dialog.value = false
    toast((e as Error).message || '解散失败，稍后再试', 'danger')
  }
}

/* ---------- 页头：导出群清单 ---------- */
function exportGroups() {
  exportCsv(
    '群清单.csv',
    ['群ID', '名称', '类型', '成员数', '群主', '发言策略', '群机器人', '公告数', '创建时间'],
    list.value.map((g) => [g.id, g.name, typeText(g.type), g.members, g.owner, g.policy, g.bots, g.announcements, g.createdAt]),
  )
  toast(`已导出 ${list.value.length} 个群`, 'success')
}

/* ---------- 新建群组 ---------- */
const groupTypes = [
  { key: 'all', label: '全员群' },
  { key: 'dept', label: '部门群' },
  { key: 'project', label: '项目群' },
  { key: 'external', label: '外部群' },
]
const newGroupDrawer = ref(false)
const gf = reactive({ name: '', type: 'dept', members: 20, muted: false })
const gfErr = ref('')

async function createGroup() {
  const n = gf.name.trim()
  if (n.length < 2) {
    gfErr.value = '群名称至少 2 个字'
    return
  }
  if (!Number.isFinite(gf.members) || gf.members < 3 || gf.members > 500) {
    gfErr.value = '成员数写 3 到 500 之间'
    return
  }
  try {
    const created = (await groupApi.create({
      name: n,
      owner: '管理员',
      members: gf.members,
      type: gf.type,
      policy: gf.muted ? '全员禁言' : '未禁言',
      desc: '刚建好的群，等成员进来',
    })) as (typeof list.value)[number]
    list.value.unshift(created)
    newGroupDrawer.value = false
    gf.name = ''
    gf.members = 20
    gf.muted = false
    gfErr.value = ''
    toast(`「${n}」已创建，去客户端拉人进群`, 'success')
  } catch (e) {
    gfErr.value = (e as Error).message || '创建失败，稍后再试'
  }
}

/* ---------- 发布公告 ---------- */
const pubDrawer = ref(false)
const pubTitle = ref('')
const pubBody = ref('')
const pubDing = ref(true)
const pubErr = ref('')

function openPub() {
  pubTitle.value = ''
  pubBody.value = ''
  pubDing.value = true
  pubErr.value = ''
  pubDrawer.value = true
}

async function publish() {
  const g = cur.value
  if (!g) return
  const t = pubTitle.value.trim()
  const b = pubBody.value.trim()
  if (t.length < 2) {
    pubErr.value = '标题至少 2 个字'
    return
  }
  if (b.length < 10) {
    pubErr.value = `正文还差 ${10 - b.length} 个字，写清楚要谁做什么`
    return
  }
  try {
    const { notified } = await groupApi.announce({ groupId: g.id, title: t, content: b })
    // 作者写「管理员」而不是某个具体人名：真实模式下没有可靠来源，宁可不署名也不伪造身份
    annsLocal.value[g.id] = [
      { title: t, by: '管理员', at: '刚刚', read: 0, total: g.members },
      ...curAnns.value.map((a) => ({ ...a })),
    ]
    g.announcements += 1
    pubDrawer.value = false
    toast(pubDing.value ? `公告已发布，DING 已推给 ${notified} 位成员` : '公告已发布', 'success')
  } catch (e) {
    pubErr.value = (e as Error).message || '发布失败，稍后再试'
  }
}

/* ---------- 成员管理：名单走 groupApi.members()，增删走 memberAdd / memberRemove ---------- */
const memDrawer = ref(false)
const memKw = ref('')
const memRole = ref('all')
const memRoles = [
  { key: 'all', label: '全部' },
  { key: '群主', label: '群主' },
  { key: '管理员', label: '管理员' },
  { key: '成员', label: '成员' },
]

type Mem = { id: string; name: string; dept: string; role: string; at: string }

const memberList = ref<Mem[]>([])
const memPick = ref(false)
const cands = ref<Mem[]>([])
/** 候选超过 6 位时先只露 6 位，剩下的按需展开 */
const CAND_PREVIEW = 6
const candOpen = ref(false)
const candView = computed(() => (candOpen.value ? cands.value : cands.value.slice(0, CAND_PREVIEW)))
/** 候选区里勾中的人，攒够一批再一次提交 */
const picks = ref<string[]>([])
const memBusy = ref(false)

const allPicked = computed(() => cands.value.length > 0 && picks.value.length === cands.value.length)

function isPicked(id: string) {
  return picks.value.includes(id)
}

function togglePick(id: string) {
  picks.value = isPicked(id) ? picks.value.filter((x) => x !== id) : [...picks.value, id]
}

function pickAll() {
  picks.value = allPicked.value ? [] : cands.value.map((c) => c.id)
}

/** 群成员数在列表、详情、抽屉三处都显示，改完统一回写 */
function syncTotal(total: number) {
  const g = list.value.find((x) => x.id === cur.value?.id)
  if (g) g.members = total
}

/** 成员名单是抽屉里唯一的真接口，失败不能装成「该群还没有成员」 */
const memLoading = ref(false)
const memFailed = ref(false)

async function loadMembers() {
  if (!cur.value) return
  memLoading.value = true
  try {
    const res = (await groupApi.members(cur.value.id)) as { total: number; members: Mem[] }
    memberList.value = res.members
    memFailed.value = false
    syncTotal(res.total)
  } catch (e) {
    memberList.value = []
    memFailed.value = true
    toast((e as Error).message || '成员拉取失败', 'danger')
  } finally {
    memLoading.value = false
  }
}

watch(
  curId,
  () => {
    memKw.value = ''
    memRole.value = 'all'
    memberList.value = []
    memPick.value = false
    cands.value = []
    picks.value = []
    void loadMembers()
  },
  { immediate: true },
)

const memFiltered = computed(() => {
  const q = memKw.value.trim().toLowerCase()
  return memberList.value.filter(
    (m) => (memRole.value === 'all' || m.role === memRole.value) && (!q || m.name.toLowerCase().includes(q) || m.dept.toLowerCase().includes(q)),
  )
})

function roleTone(r: string) {
  return ({ 群主: 'brand', 管理员: 'violet', 成员: 'neutral' } as Record<string, string>)[r] ?? 'neutral'
}

async function removeMem(m: Mem) {
  if (!cur.value || memBusy.value) return
  memBusy.value = true
  try {
    const res = (await groupApi.memberRemove({ groupId: cur.value.id, userIds: [m.id] })) as { total: number; members: Mem[] }
    memberList.value = res.members
    syncTotal(res.total)
    toast(`已把「${m.name}」移出群`, 'info')
  } catch (e) {
    toast((e as Error).message || '移出失败', 'danger')
  } finally {
    memBusy.value = false
  }
}

/** 候选来自用户表，已经在该群里的人不再列出来 */
async function openPick() {
  if (!cur.value) return
  memPick.value = true
  picks.value = []
  candOpen.value = false
  try {
    const all = (await userApi.list()) as { id: string; name: string; dept: string }[]
    const inGroup = new Set(memberList.value.map((m) => m.name))
    cands.value = all
      .filter((u) => !inGroup.has(u.name))
      .map((u) => ({ id: u.id, name: u.name, dept: u.dept, role: '成员', at: '待加入' }))
  } catch (e) {
    toast((e as Error).message || '通讯录拉取失败', 'danger')
  }
}

async function addMany() {
  if (!cur.value || memBusy.value || !picks.value.length) return
  memBusy.value = true
  const ids = [...picks.value]
  const names = cands.value.filter((c) => ids.includes(c.id)).map((c) => c.name)
  try {
    const res = (await groupApi.memberAdd({ groupId: cur.value.id, userIds: ids })) as { total: number; members: Mem[] }
    memberList.value = res.members
    syncTotal(res.total)
    cands.value = cands.value.filter((c) => !ids.includes(c.id))
    picks.value = []
    if (!cands.value.length) memPick.value = false
    toast(names.length > 1 ? `已把 ${names.length} 位成员加进群` : `已把「${names[0]}」加进群`, 'success')
  } catch (e) {
    toast((e as Error).message || '加入失败', 'danger')
  } finally {
    memBusy.value = false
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
  color: var(--text-warn);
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
  background: color-mix(in srgb, var(--xf-brand) 8%, transparent);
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

.w-id { width: 84px; }
.w-owner { width: 92px; }
.w-mem { width: 76px; }
.w-type { width: 78px; }
.w-an { width: 68px; }
.w-pol { width: 128px; }

/* 成员数与公告数都是数值列，表头跟着数字右对齐 */
.table th.w-mem,
.table th.w-an {
  text-align: right;
}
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
  background: color-mix(in srgb, var(--xf-brand) 5%, var(--xf-bg-soft));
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
  background: color-mix(in srgb, var(--xf-brand) 4%, var(--xf-bg-soft));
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
  box-shadow: 0 3px 9px -3px color-mix(in srgb, var(--xf-text-primary) 30%, transparent);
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
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}

/* ---------- 成员管理 ---------- */
.mm__bar {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 12px;
}

.mm__bar .search {
  width: 100%;
}

.mlist li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px solid var(--bd-2);
}

.mlist li:last-child {
  border-bottom: none;
}

.mlist__t {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.mlist__t b {
  font-size: var(--fs-3);
  font-weight: 600;
  color: var(--t-1);
}

.mlist__t span {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.mm__add {
  width: 100%;
  height: 38px;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border: 1px dashed var(--bd-1);
  border-radius: var(--r-2);
  font-size: var(--fs-2);
  color: var(--t-2);
  background: var(--bg-brand-ghost);
  transition: all 0.16s;
}

.mm__add:hover {
  border-color: var(--c-brand-300);
  color: var(--c-brand);
  background: var(--c-brand-50);
}

.mpick {
  margin-bottom: 12px;
  padding: 10px 12px;
  border: 1px solid var(--bd-1);
  border-radius: var(--r-2);
  background: var(--bg-brand-ghost);
}

.mpick__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--bd-2);
  font-size: var(--fs-1);
  color: var(--t-3);
}

.mpick__list li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  margin: 0 -6px;
  border-radius: var(--r-1);
  transition: background 0.15s;
}

.mpick__list li.is-on {
  background: var(--c-brand-50);
}

.mpick__t {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
  cursor: pointer;
}

.mpick__t b {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.mpick__t span {
  font-size: var(--fs-1);
  color: var(--t-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mpick__empty {
  padding: 10px 0 2px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.mpick__more {
  padding-top: 6px;
  text-align: center;
}

.mpick__act {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-top: 10px;
  margin-top: 2px;
  border-top: 1px solid var(--bd-2);
}

.mpick__n {
  flex: 1;
  font-size: var(--fs-1);
  color: var(--t-3);
}
</style>
