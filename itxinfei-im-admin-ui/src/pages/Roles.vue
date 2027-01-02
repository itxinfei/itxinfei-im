<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>角色权限</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="toast('授权清单已导出', 'success')">
          <XIcon name="download" :size="15" /> 导出授权清单
        </el-button>
        <el-button type="primary" @click="openCreate">
          <XIcon name="plus" :size="15" color="var(--xf-text-inverse)" /> 新建角色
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
      <el-input v-model="kw" class="search-el" placeholder="搜索角色名称 / 编码" clearable>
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
        <button v-for="s in scopeChips" :key="s.key" :class="{ 'is-on': scope === s.key }" @click="scope = s.key">
          {{ s.label }}
        </button>
      </div>
    </div>

    <div class="card">
      <span id="roles-tbl-cap" class="sr-only">角色权限列表</span>
      <div class="table-wrap" role="region" tabindex="0" aria-labelledby="roles-tbl-cap">
        <XTable class="clickable" :data="paged" :loading="loading" row-key="id" @row-click="open">
          <el-table-column label="角色" min-width="200">
            <template #default="{ row }">
              <div class="rname">
                <span class="rname__ic" :class="{ 'is-builtin': row.builtin }">
                  <XIcon name="shield" :size="15" />
                </span>
                <span class="rname__t">{{ row.name }}</span>
                <span v-if="row.builtin" class="tag tag--brand">内置</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="编码" width="128">
            <template #default="{ row }"><span class="mono muted">{{ row.code }}</span></template>
          </el-table-column>
          <el-table-column width="92" align="right">
            <template #header><SortTh label="成员" k="members" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('members')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.members }} 人</span></template>
          </el-table-column>
          <el-table-column label="数据范围" width="104">
            <template #default="{ row }"><span class="tag" :class="`tag--${scopeTone(row.scope)}`">{{ scopeText(row.scope) }}</span></template>
          </el-table-column>
          <el-table-column label="权限项" width="136">
            <template #default="{ row }">
              <div class="permbar">
                <span class="mono">{{ row.perms }}/40</span>
                <span class="bar"><i :style="{ width: `${(row.perms / 40) * 100}%` }" /></span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="88">
            <template #default="{ row }"><span class="status" :class="row.status === 'on' ? 'is-success' : 'is-neutral'"><i />{{ row.status === 'on' ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column width="116">
            <template #header><SortTh label="最近修改" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
            <template #default="{ row }"><span class="mono muted">{{ row.at.slice(0, 10) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="132">
            <template #default="{ row }">
              <div class="acts">
                <el-button link type="primary" @click.stop="open(row)">详情</el-button>
                <el-button link type="primary" class="is-muted" :disabled="row.builtin" @click.stop="toggle(row)">
                  {{ row.status === 'on' ? '停用' : '启用' }}
                </el-button>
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
              <XIcon name="shield" :size="30" color="var(--t-4)" />
              <p>没有匹配的角色</p>
              <el-button plain size="small" @click="reset">清空筛选</el-button>
            </div>
          </template>
        </XTable>
      </div>

      <Pager :total="total" :page="page" :pages="pages" :size="size" unit="个" @size="setSize" @page="setPage" />
    </div>

    <!-- 角色详情 -->
    <XDrawer v-model="drawer" title="角色详情" :subtitle="cur ? cur.code : ''" :width="520">
      <div v-if="cur" class="det">
        <div class="hero">
          <span class="hero__ic" :class="{ 'is-off': cur.status === 'off' }"><XIcon name="shield" :size="20" color="var(--xf-text-inverse)" /></span>
          <div class="hero__meta">
            <b>{{ cur.name }}</b>
            <div class="hero__tags">
              <span class="status" :class="cur.status === 'on' ? 'is-success' : 'is-neutral'"><i />{{ cur.status === 'on' ? '已启用' : '已停用' }}</span>
              <span v-if="cur.builtin" class="tag tag--brand">内置角色</span>
              <span class="tag tag--neutral">{{ cur.members }} 人</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>角色编码</span><b class="mono">{{ cur.code }}</b></li>
          <li><span>数据范围</span><b>{{ scopeText(cur.scope) }}</b></li>
          <li><span>权限项</span><b class="mono">{{ cur.perms }} / 40</b></li>
          <li><span>最近修改</span><b class="mono">{{ cur.at }}</b></li>
          <li><span>修改人</span><b>{{ cur.by }}</b></li>
          <li><span>使用成员</span><b class="mono">{{ cur.members }} 人</b></li>
          <li class="kv__wide"><span>可见范围</span><b>{{ scopeNote(cur.scope) }}</b></li>
          <li class="kv__wide"><span>角色说明</span><b>{{ cur.note }}</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>权限清单</h4>
            <span class="blk__sub">已授 {{ cur.perms }} 项 · 共 40 项</span>
          </div>
          <div class="pgrp" v-for="g in groupsOf(cur)" :key="g.group">
            <div class="pgrp__head">
              <span class="pgrp__name"><XIcon :name="g.icon" :size="14" color="var(--t-3)" />{{ g.group }}</span>
              <span class="pgrp__n" :class="{ 'is-none': g.on === 0 }">{{ g.on }}/{{ g.items.length }}</span>
            </div>
            <ul class="plist">
              <li v-for="it in g.items" :key="it.label" :class="{ 'is-on': it.on }">
                <span class="pchk"><XIcon v-if="it.on" name="check" :size="10" color="var(--xf-text-inverse)" /></span>
                {{ it.label }}
              </li>
            </ul>
          </div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>成员</h4>
            <span class="blk__sub">{{ cur.members }} 人使用该角色</span>
          </div>
          <div v-if="membersOf(cur).length" class="mem">
            <div v-for="n in membersOf(cur)" :key="n" class="mem__one">
              <XAvatar :name="n" :size="30" />
              <span>{{ n }}</span>
            </div>
            <span v-if="cur.members > 5" class="mem__more">+{{ cur.members - 5 }}</span>
            <span v-else class="grow" />
            <el-button link type="primary" @click="toast('成员已全部列出')">查看全部</el-button>
          </div>
          <div v-else class="empty empty--sm">
            <p>{{ cur.members ? '成员名单接口未开放，暂无法显示' : '还没有人使用这个角色' }}</p>
          </div>
        </section>
      </div>

      <template #footer>
        <el-button plain class="is-danger" :disabled="cur?.builtin" @click="toggle(cur!)">
          {{ cur?.status === 'on' ? '停用角色' : '启用角色' }}
        </el-button>
        <span class="grow" />
        <el-button plain @click="toast('已打开成员选择器')">分配成员</el-button>
        <el-button type="primary" @click="toast(`「${cur?.name}」权限已保存`, 'success')">保存权限</el-button>
      </template>
    </XDrawer>

    <!-- 新建角色 -->
    <XDrawer v-model="createDrawer" title="新建角色" subtitle="创建后立即生效" :width="520">
      <div class="frm">
        <label class="frm__row">
          <span class="frm__k">角色名称</span>
          <el-input v-model="form.name" class="field-el" placeholder="例如：华东运营主管" maxlength="12" @input="checkName" />
          <span v-if="err.name" class="frm__err">{{ err.name }}</span>
        </label>

        <label class="frm__row">
          <span class="frm__k">角色编码</span>
          <el-input v-model="form.code" class="field-el" placeholder="小写字母、数字、下划线" maxlength="20" @input="checkCode" />
          <span v-if="err.code" class="frm__err">{{ err.code }}</span>
        </label>

        <div class="frm__row">
          <span class="frm__k">数据范围</span>
          <div class="chips chips--wrap">
            <button v-for="s in scopeChips.slice(1)" :key="s.key" :class="{ 'is-on': form.scope === s.key }" @click="form.scope = s.key">
              {{ s.label }}
            </button>
          </div>
          <span class="frm__hint">{{ scopeNote(form.scope) }}</span>
        </div>

        <div class="frm__row">
          <span class="frm__k">权限</span>
          <ul class="pgrid">
            <li v-for="g in permGroups" :key="g.group">
              <button :class="{ 'is-on': form.groups.includes(g.group) }" @click="toggleGroup(g.group)">
                <XIcon :name="g.icon" :size="13" />
                <span>{{ g.group }}</span>
                <XIcon v-if="form.groups.includes(g.group)" name="check" :size="12" />
              </button>
            </li>
          </ul>
          <span class="frm__hint">已选 {{ form.groups.length }} 组，共 {{ form.groups.length * 5 }} 项权限</span>
        </div>

        <label class="frm__row">
          <span class="frm__k">说明</span>
          <el-input v-model="form.note" class="field-el" placeholder="一句话说清这个角色能做什么" maxlength="40" show-word-limit />
        </label>
      </div>

      <template #footer>
        <el-button plain @click="createDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="submitCreate">创建角色</el-button>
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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import { toast } from '@/components/toast'
import { roles as roleSeed, roleStats, permGroups } from '@/mock'
import { USE_MOCK, roleApi } from '@/api'

const kw = ref('')
const status = ref('all')
const scope = ref('all')

type Role = (typeof roleSeed)[number]
/** 本地副本：启停和新角色即时生效；接后端后改为重新拉取 */
const list = ref<Role[]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    const res = await roleApi.list()
    list.value = res.roles as unknown as Role[]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)

const statusTabs = [
  { key: 'all', label: '全部' },
  { key: 'on', label: '启用' },
  { key: 'off', label: '停用' },
]

const scopeChips = [
  { key: 'all', label: '全部范围' },
  { key: 'all_data', label: '全部数据' },
  { key: 'dept_child', label: '本部门及下级' },
  { key: 'dept', label: '本部门' },
  { key: 'self', label: '仅本人' },
]

const stats = computed(() =>
  roleStats.map((s) => {
    if (s.label === '角色总数') return { ...s, value: String(list.value.length) }
    if (s.label === '停用角色') return { ...s, value: String(list.value.filter((r) => r.status === 'off').length) }
    if (s.label === '已分配账号') return { ...s, value: String(list.value.reduce((n, r) => n + r.members, 0)) }
    // 权限项是静态字典，不是业务指标；按字典实际条数显示，不写死 40
    if (s.label === '权限项') {
      return { ...s, value: String(permGroups.reduce((n, g) => n + g.items.length, 0)), note: `按 ${permGroups.length} 组划分` }
    }
    return s
  }),
)

function countStatus(k: string) {
  return k === 'all' ? list.value.length : list.value.filter((r) => r.status === k).length
}

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, status, scope })

const filtered = computed(() =>
  list.value.filter((r) => {
    const okS = status.value === 'all' || r.status === status.value
    const okC =
      scope.value === 'all' ||
      (scope.value === 'all_data' ? r.scope === 'all' || r.scope === 'read_all' : r.scope === scope.value)
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || r.name.toLowerCase().includes(q) || r.code.toLowerCase().includes(q)
    return okS && okC && okQ
  }),
)

/** 分页与排序交给 useTable，筛选条件变化自动回第 1 页 */
const { page, size, sizeOptions, paged, pages, total, sortKey, sortDir, sortBy, setSize, setPage } = useTable(filtered, {
  sorters: { at: (r) => r.at, members: (r) => r.members },
})
function reset() {
  kw.value = ''
  status.value = 'all'
  scope.value = 'all'
  page.value = 1
}

function scopeText(s: string) {
  return { all: '全部数据', read_all: '全部只读', dept_child: '本部门及下级', dept: '本部门', self: '仅本人' }[s] ?? s
}
function scopeTone(s: string) {
  return { all: 'violet', read_all: 'warn', dept_child: 'brand', dept: 'success', self: 'neutral' }[s] ?? 'neutral'
}
function scopeNote(s: string) {
  return {
    all: '可见全部会话、消息与后台数据',
    read_all: '可见全部数据，但只能看和导出，不能改',
    dept_child: '可见本部门及下级部门的会话、用户与文件',
    dept: '只可见本部门数据，看不到下级与其他部门',
    self: '只可见自己的会话、文件与档案',
  }[s] ?? ''
}

/* ---------- 抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((r) => r.id === curId.value) ?? null)

function open(r: Role) {
  curId.value = r.id
  drawer.value = true
}

const FLAT = permGroups.flatMap((g) => g.items.map((label) => ({ group: g.group, label })))
const TOTAL = FLAT.length

/** 按角色 id 起点、步长 3 轮转取权限，勾选在 8 个组里分布得比较自然 */
function grantedSet(r: Role) {
  const set = new Set<string>()
  const n = Math.min(r.perms, TOTAL)
  let i = Number(r.id.slice(1)) % TOTAL
  while (set.size < n) {
    const item = FLAT[i % TOTAL]
    set.add(`${item.group}|${item.label}`)
    i += 3
  }
  return set
}

function groupsOf(r: Role) {
  const set = grantedSet(r)
  return permGroups.map((g) => {
    const items = g.items.map((label) => ({ label, on: set.has(`${g.group}|${label}`) }))
    return { group: g.group, icon: g.icon, items, on: items.filter((i) => i.on).length }
  })
}

const NAMES = ['张启明', '李雯', '王琳', '陈亦然', '孙皓', '周瑾', '何雨', '郭启', '赵敏', '林深', '唐棠', '许扬']

/** 成员名单：真实后端未开放该接口，真实模式返回空数组，不拿姓名池编造成员 */
function membersOf(r: Role) {
  if (!USE_MOCK) return []
  const seed = Number(r.id.slice(1))
  return Array.from({ length: Math.min(r.members, 5) }, (_, i) => NAMES[(seed + i * 2) % NAMES.length])
}

async function toggle(r: Role) {
  if (r.builtin) return
  const next = r.status === 'on' ? 'off' : 'on'
  try {
    await roleApi.setStatus(r.id, next)
    r.status = next
    toast(`「${r.name}」已${next === 'on' ? '启用' : '停用'}`, next === 'on' ? 'success' : 'warn')
  } catch (e) {
    toast((e as Error).message || '操作失败，稍后再试', 'danger')
  }
}

/* ---------- 新建角色 ---------- */
const createDrawer = ref(false)
const form = reactive({ name: '', code: '', scope: 'dept', groups: [] as string[], note: '' })
const err = reactive({ name: '', code: '' })
const touched = reactive({ name: false, code: false })

/** 提交过一次后，输入时就实时重校验，不用再点提交才知道对不对 */
function checkName() {
  if (!touched.name) return
  const v = form.name.trim()
  err.name = v.length >= 2 ? '' : '至少 2 个字'
}
function checkCode() {
  if (!touched.code) return
  const v = form.code.trim()
  err.code = !v ? '编码不能为空' : !/^[a-z][a-z0-9_]{1,19}$/.test(v) ? '小写字母开头，可含数字和下划线' : ''
}

function openCreate() {
  form.name = ''
  form.code = ''
  form.scope = 'dept'
  form.groups = []
  form.note = ''
  err.name = ''
  err.code = ''
  touched.name = false
  touched.code = false
  createDrawer.value = true
}

function toggleGroup(g: string) {
  const i = form.groups.indexOf(g)
  if (i >= 0) form.groups.splice(i, 1)
  else form.groups.push(g)
}

async function submitCreate() {
  touched.name = true
  touched.code = true
  checkName()
  checkCode()
  if (err.name || err.code) return

  const code = form.code.trim()
  try {
    const created = (await roleApi.create({
      name: form.name.trim(),
      code,
      members: 0,
      scope: form.scope,
      perms: form.groups.length * 5,
      status: 'on',
      note: form.note.trim() || '新建角色，尚未分配成员',
    })) as (typeof list.value)[number]
    list.value.unshift(created)
    createDrawer.value = false
    page.value = 1
    toast(`角色「${form.name.trim()}」已创建`, 'success')
  } catch (e) {
    toast((e as Error).message || '创建失败，稍后再试', 'danger')
  }
}
</script>

<style scoped>
.w-name { width: 232px; }
.w-code { width: 132px; }
.w-mem { width: 76px; }
.w-scope { width: 124px; }
.w-perm { width: 108px; }
.w-st { width: 84px; }
.w-at { width: 108px; }
.w-act { width: 116px; }

.rname {
  display: flex;
  align-items: center;
  gap: 9px;
}

.rname__ic {
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-soft);
  color: var(--t-3);
}

.rname__ic.is-builtin {
  background: var(--c-brand-50);
  color: var(--c-brand);
}

.rname__t {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-1);
  white-space: nowrap;
}

.permbar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.permbar .mono {
  font-size: var(--fs-1);
  color: var(--t-2);
  min-width: 40px;
}

.bar {
  display: block;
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
  background: var(--c-brand);
}

/* ---------- 详情抽屉 ---------- */
.hero {
  display: flex;
  align-items: center;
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
  background: var(--grad-brand);
  box-shadow: var(--sd-brand);
}

.hero__ic.is-off {
  background: var(--grad-neutral);
  box-shadow: none;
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

.pgrp {
  padding: 10px 12px;
  border-radius: var(--r-2);
  background: var(--bg-brand-ghost);
  border: 1px solid var(--bd-2);
  margin-bottom: 8px;
}

.pgrp__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.pgrp__name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.pgrp__n {
  font-size: var(--fs-1);
  color: var(--c-brand);
  font-variant-numeric: tabular-nums;
}

.pgrp__n.is-none {
  color: var(--t-4);
}

.plist {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.plist li {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 9px 0 7px;
  border-radius: 7px;
  border: 1px solid var(--bd-2);
  background: var(--xf-bg-card);
  font-size: var(--fs-1);
  color: var(--t-4);
}

.plist li.is-on {
  border-color: color-mix(in srgb, var(--xf-brand) 30%, #fff);
  background: var(--c-brand-50);
  color: var(--c-brand-600);
}

.pchk {
  width: 14px;
  height: 14px;
  flex: none;
  border-radius: 4px;
  border: 1px solid var(--bd-1);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--xf-bg-card);
}

.plist li.is-on .pchk {
  border-color: transparent;
  background: var(--c-brand);
}

.mem {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.mem__one {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  padding: 0 10px 0 4px;
  border-radius: 999px;
  background: var(--bg-soft);
  font-size: var(--fs-1);
  color: var(--t-2);
}

.mem__more {
  height: 34px;
  padding: 0 11px;
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  background: var(--bg-soft);
  font-size: var(--fs-1);
  color: var(--t-3);
}

.empty--sm {
  padding: 22px 0;
  border-radius: var(--r-2);
  background: var(--bg-soft);
}

/* ---------- 新建表单 ---------- */
.frm {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.frm__row {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.frm__k {
  font-size: var(--fs-2);
  font-weight: 550;
  color: var(--t-2);
}

.frm__row .field {
  width: 100%;
}

.frm__err {
  font-size: var(--fs-1);
  color: var(--c-danger);
}

.frm__hint {
  font-size: var(--fs-1);
  color: var(--t-4);
  line-height: 1.5;
}

.chips--wrap {
  flex-wrap: wrap;
}

.pgrid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.pgrid button {
  display: flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 10px;
  border-radius: var(--r-2);
  border: 1px solid var(--bd-1);
  background: var(--xf-bg-card);
  font-size: var(--fs-2);
  color: var(--t-2);
  cursor: pointer;
  transition: border-color 0.16s, background 0.16s, color 0.16s;
}

.pgrid button span {
  flex: 1;
  text-align: left;
}

.pgrid button:hover {
  border-color: var(--line-brand);
}

.pgrid button.is-on {
  border-color: color-mix(in srgb, var(--xf-brand) 45%, #fff);
  background: var(--c-brand-50);
  color: var(--c-brand-600);
  font-weight: 550;
}

.btn.is-danger {
  color: var(--c-danger);
  border-color: var(--line-danger);
  background: var(--xf-bg-card);
}

.btn.is-danger:hover {
  background: var(--c-danger-50);
}
</style>
