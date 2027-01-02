<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>用户管理</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="openImport"><XIcon name="upload" :size="15" /> 批量导入</el-button>
        <el-button type="primary" @click="openNew"><XIcon name="plus" :size="15" color="var(--xf-text-inverse)" /> 新增用户</el-button>
      </div>
    </header>

    <div class="layout">
      <aside class="card dept">
        <div class="dept__head">
          <span>组织架构</span>
          <el-button text circle title="按最新用户数据重算部门人数" @click="refreshDepts"><XIcon name="refresh" :size="15" /></el-button>
        </div>
        <ul v-if="depts.length" class="dept__list">
          <li
            v-for="d in flatDepts"
            :key="d.id"
            :class="{ 'is-on': isOn(d) }"
            :style="{ paddingLeft: `${10 + d.depth * 14}px` }"
            @click="pickDept(d)"
          >
            <XIcon
              v-if="d.hasChildren"
              name="chevronDown"
              :size="13"
              :color="isOn(d) ? 'var(--c-brand)' : 'var(--t-4)'"
              :class="{ 'is-fold': folded.has(d.id) }"
              @click.stop="fold(d.id)"
            />
            <span v-else class="dept__gap" />
            <XIcon :name="d.depth === 0 ? 'building' : 'folder'" :size="15" :color="isOn(d) ? 'var(--c-brand)' : 'var(--t-3)'" />
            <span class="dept__name">{{ d.name }}</span>
            <span class="dept__n">{{ countOf(d.id) }}</span>
          </li>
        </ul>
        <div v-else class="dept__ph">{{ deptsLoading ? '部门加载中…' : '暂无部门数据' }}</div>
      </aside>

      <section class="card main">
        <div class="bar">
          <el-input v-model="kw" class="search-el" placeholder="搜索姓名 / 手机号 / 工号" clearable>
            <template #prefix><XIcon name="search" :size="16" color="var(--t-4)" /></template>
          </el-input>
          <div class="tabs">
            <button v-for="s in statusTabs" :key="s.key" :class="{ 'is-on': status === s.key }" @click="status = s.key">
              {{ s.label }}
            </button>
          </div>
          <span class="grow" />
        </div>

        <div v-if="sel.count.value" class="bulk">
          <span class="bulk__n">已选 <b>{{ sel.count.value }}</b> 位</span>
          <el-button plain size="small" class="is-danger" :disabled="bulkBusy" @click="bulkSetStatus('disabled')">
            停用
          </el-button>
          <el-button plain size="small" :disabled="bulkBusy" @click="bulkSetStatus('active')">启用</el-button>
          <el-button plain size="small" @click="sel.clear()">取消选择</el-button>
        </div>

        <span id="users-tbl-cap" class="sr-only">用户列表</span>
        <div class="tbl-scroll table-wrap" role="region" tabindex="0" aria-labelledby="users-tbl-cap">
          <XTable
            class="clickable"
            :data="paged"
            :loading="loading"
            row-key="id"
            :row-class-name="(row: any) => (sel.has(row.id) ? 'is-picked' : '')"
            @row-click="openDrawer"
          >
            <el-table-column width="52">
              <template #header><XCheck label="全选当前页" :checked="sel.allOn.value" :mixed="sel.partOn.value" @toggle="sel.toggleAll()" /></template>
              <template #default="{ row }"><XCheck :label="`选择 ${row.name}`" :checked="sel.has(row.id)" @toggle="sel.toggle(row.id)" /></template>
            </el-table-column>
            <el-table-column label="用户" min-width="230">
              <template #default="{ row }">
                <div class="usr">
                  <XAvatar :name="row.name" :seed="row.id" :size="34" />
                  <div class="usr__meta">
                    <span class="usr__name clip" :title="row.name">{{ row.name }}</span>
                    <span class="usr__id mono">{{ row.id }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="部门" width="132">
              <template #default="{ row }"><span class="muted clip" :title="row.dept">{{ row.dept }}</span></template>
            </el-table-column>
            <el-table-column label="角色" width="96">
              <template #default="{ row }"><span class="tag tag--neutral">{{ row.role }}</span></template>
            </el-table-column>
            <el-table-column label="手机号" width="128">
              <template #default="{ row }"><span class="mono muted">{{ row.phone }}</span></template>
            </el-table-column>
            <el-table-column width="116">
              <template #header><SortTh label="入职日期" k="joined" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('joined')" /></template>
              <template #default="{ row }"><span class="mono muted">{{ row.joined }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="92">
              <template #default="{ row }"><span class="status" :class="`is-${row.status}`"><i />{{ statusText(row.status) }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <div class="acts">
                  <el-button link type="primary" @click.stop="openDrawer(row)">编辑</el-button>
                  <el-button link type="primary" class="is-muted" @click.stop>更多</el-button>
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
                <p>该筛选条件下没有用户</p>
              </div>
            </template>
          </XTable>
        </div>

        <Pager :total="total" :page="page" :pages="pages" :size="size" :size-options="sizeOptions" unit="位" @size="setSize" @page="setPage" />
      </section>
    </div>

    <XDrawer
      v-model="drawer"
      title="用户详情"
      :subtitle="cur ? `${cur.id} · ${cur.role}` : ''"
      :width="480"
    >
      <div v-if="cur" class="det">
        <div class="det__hero">
          <XAvatar :name="cur.name" :seed="cur.id" :size="50" />
          <div class="det__meta">
            <b>{{ cur.name }}</b>
            <div class="det__tags">
              <span class="status" :class="`is-${cur.status}`"><i />{{ statusText(cur.status) }}</span>
              <span class="tag tag--neutral">{{ cur.role }}</span>
            </div>
          </div>
        </div>

        <template v-if="!editing">
          <ul class="kv">
          <li><span>工号</span><b class="mono">{{ cur.id }}</b></li>
          <li><span>部门</span><b>{{ cur.dept }}</b></li>
          <li><span>手机号</span><b class="mono">{{ cur.phone }}</b></li>
          <li><span>入职日期</span><b class="mono">{{ cur.joined }}</b></li>
          <li><span>最近登录</span><b class="mono">{{ lastLogin }}</b></li>
          <li><span>登录 IP</span><b class="mono">{{ loginIp }}</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>可访问模块</h4>
            <el-button link type="primary" @click="gotoRoles">调整权限</el-button>
          </div>
          <div class="perms">
            <span v-for="m in MODULES[cur.role] ?? ['会话管理']" :key="m" class="tag tag--brand">{{ m }}</span>
          </div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>最近操作</h4>
            <span class="blk__sub">近 7 天</span>
          </div>
          <ul class="acts-log">
            <li><XIcon name="checkCircle" :size="15" color="var(--c-success)" /><span>审核外部联系人申请</span><i>今天 14:02</i></li>
            <li><XIcon name="checkCircle" :size="15" color="var(--c-success)" /><span>导出华东区会话报表</span><i>今天 11:26</i></li>
            <li><XIcon name="alert" :size="15" color="var(--c-warn)" /><span>修改群公告权限</span><i>昨天 17:40</i></li>
          </ul>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>登录设备</h4>
            <span class="blk__sub">共 3 台</span>
          </div>
          <ul class="dev">
            <li>
              <span class="dev__ic"><XIcon name="globe" :size="15" color="var(--t-3)" /></span>
              <span class="dev__t">macOS · Chrome 131</span>
              <span class="tag tag--success">本机</span>
            </li>
            <li>
              <span class="dev__ic"><XIcon name="user" :size="15" color="var(--t-3)" /></span>
              <span class="dev__t">iOS 18 · 心飞 App</span>
              <span class="tag tag--neutral">2 天前</span>
            </li>
            <li>
              <span class="dev__ic"><XIcon name="layers" :size="15" color="var(--t-3)" /></span>
              <span class="dev__t">Windows 11 · 桌面端</span>
              <span class="tag tag--neutral">5 天前</span>
            </li>
          </ul>
        </section>
        </template>

        <form v-else class="form" @submit.prevent="saveEdit">
          <label class="fm">
            <span class="fm__lb">姓名</span>
            <el-input
              v-model="form.name"
              class="field-el"
              :class="{ 'is-err': errors.name }"
              placeholder="请输入真实姓名"
              @input="errors.name && checkOne('name')"
              @blur="checkOne('name')"
            />
            <span v-if="errors.name" class="fm__err">{{ errors.name }}</span>
          </label>

          <label class="fm">
            <span class="fm__lb">部门</span>
            <el-select v-model="form.dept" class="sel-el" :class="{ 'is-err': errors.dept }" @change="checkOne('dept')">
              <el-option v-for="d in deptOptions" :key="d" :value="d" :label="d" />
            </el-select>
            <span v-if="errors.dept" class="fm__err">{{ errors.dept }}</span>
          </label>

          <label class="fm">
            <span class="fm__lb">角色</span>
            <el-select v-model="form.role" class="sel-el">
              <el-option v-for="r in roleOptions" :key="r" :value="r" :label="r" />
            </el-select>
          </label>

          <label class="fm">
            <span class="fm__lb">手机号</span>
            <el-input
              v-model="form.phone"
              class="field-el"
              :class="{ 'is-err': errors.phone }"
              maxlength="11"
              placeholder="11 位手机号"
              @input="errors.phone && checkOne('phone')"
              @blur="checkOne('phone')"
            />
            <span v-if="errors.phone" class="fm__err">{{ errors.phone }}</span>
          </label>

          <p class="form__tip">工号 {{ cur.id }} 由系统生成，不可修改；手机号保存后仍按脱敏规则展示。</p>
        </form>
      </div>

      <template #footer>
        <template v-if="!editing">
          <el-button plain @click="pwdDialog = true">重置密码</el-button>
          <span class="grow" />
          <el-button plain class="is-danger" @click="dialog = true">
            {{ cur?.status === 'active' ? '停用账号' : '启用账号' }}
          </el-button>
          <el-button type="primary" @click="startEdit">编辑资料</el-button>
        </template>
        <template v-else>
          <el-button plain @click="cancelEdit">取消</el-button>
          <span class="grow" />
          <el-button type="primary" @click="saveEdit">保存资料</el-button>
        </template>
      </template>
    </XDrawer>

    <XDialog
      v-model="dialog"
      :tone="cur?.status === 'active' ? 'danger' : 'primary'"
      :title="cur?.status === 'active' ? '停用该账号？' : '启用该账号？'"
      :desc="
        cur?.status === 'active'
          ? `停用后 ${cur?.name} 将立即退出所有终端，无法登录后台与 IM。`
          : `启用后 ${cur?.name} 可重新登录，历史会话与文件保留不变。`
      "
      :confirm-text="cur?.status === 'active' ? '确认停用' : '确认启用'"
      @confirm="toggleStatus"
    />

    <XDialog
      v-model="pwdDialog"
      tone="primary"
      :title="cur ? `重置 ${cur.name} 的密码？` : '重置该账号密码？'"
      desc="系统会给他发一条含重置链接的短信，24 小时内有效；原密码立即作废。"
      confirm-text="发送重置链接"
      @confirm="resetPwd"
    />

    <!-- 新增用户 -->
    <XDrawer v-model="newUserDrawer" title="新增用户" subtitle="建好发短信激活，不用手动发密码" :width="460">
      <form class="form" @submit.prevent="createUser">
        <label class="fm">
          <span class="fm__lb">姓名</span>
          <el-input
            v-model="form.name"
            class="field-el"
            :class="{ 'is-err': errors.name }"
            placeholder="请输入真实姓名"
            @input="errors.name && checkOne('name')"
            @blur="checkOne('name')"
          />
          <span v-if="errors.name" class="fm__err">{{ errors.name }}</span>
        </label>

        <label class="fm">
          <span class="fm__lb">部门</span>
          <el-select v-model="form.dept" class="sel-el" :class="{ 'is-err': errors.dept }" @change="checkOne('dept')">
            <el-option value="" label="请选择" />
            <el-option v-for="d in deptOptions" :key="d" :value="d" :label="d" />
          </el-select>
          <span v-if="errors.dept" class="fm__err">{{ errors.dept }}</span>
        </label>

        <label class="fm">
          <span class="fm__lb">角色</span>
          <el-select v-model="form.role" class="sel-el">
            <el-option v-for="r in roleOptions" :key="r" :value="r" :label="r" />
          </el-select>
        </label>

        <label class="fm">
          <span class="fm__lb">手机号</span>
          <el-input
            v-model="form.phone"
            class="field-el"
            :class="{ 'is-err': errors.phone }"
            maxlength="11"
            placeholder="11 位手机号，用来收激活短信"
            @input="errors.phone && checkOne('phone')"
            @blur="checkOne('phone')"
          />
          <span v-if="errors.phone" class="fm__err">{{ errors.phone }}</span>
        </label>

        <p class="form__tip">保存后会发激活短信，员工点链接设置密码即可登录。</p>
      </form>
      <template #footer>
        <el-button plain @click="newUserDrawer = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" @click="createUser">新增并发送激活</el-button>
      </template>
    </XDrawer>

    <XDrawer v-model="impOpen" title="批量导入用户" subtitle="先校验，再导入" :width="760">
      <div class="imp">
        <div class="imp__bar">
          <el-button plain size="small" @click="downloadTpl"><XIcon name="download" :size="14" /> 下载模板</el-button>
          <el-button type="primary" size="small" @click="pickFile"><XIcon name="upload" :size="14" color="var(--xf-text-inverse)" /> 选择文件</el-button>
          <input ref="fileInput" type="file" accept=".csv,text/csv" class="imp__file" @change="onFile" />
          <span v-if="impFile" class="imp__name mono">{{ impFile }}</span>
          <span class="grow" />
          <span v-if="impRows.length" class="imp__sum">{{ impGood }} 条可导入 · {{ impBad }} 条待修正</span>
        </div>

        <div v-if="impRows.length" class="table-wrap" role="region" tabindex="0" aria-labelledby="users-imp-cap">
          <span id="users-imp-cap" class="sr-only">用户导入预览</span>
          <XTable :data="impRows" row-key="idx" :row-class-name="impRowClass">
            <el-table-column label="#" width="64">
              <template #default="{ row }"><span class="mono muted">{{ row.idx }}</span></template>
            </el-table-column>
            <el-table-column label="姓名" min-width="110">
              <template #default="{ row }">{{ row.name || '—' }}</template>
            </el-table-column>
            <el-table-column label="部门" min-width="120">
              <template #default="{ row }"><span class="imp__dept">{{ row.dept || '—' }}</span></template>
            </el-table-column>
            <el-table-column label="角色" min-width="110">
              <template #default="{ row }"><span class="muted">{{ row.role || '普通成员' }}</span></template>
            </el-table-column>
            <el-table-column label="手机号" min-width="130">
              <template #default="{ row }"><span class="mono muted">{{ row.phone || '—' }}</span></template>
            </el-table-column>
            <el-table-column label="校验" min-width="150">
              <template #default="{ row }">
                <span v-if="row.err" class="imp__err">{{ row.err }}</span>
                <span v-else class="status is-success"><i />可导入</span>
              </template>
            </el-table-column>
          </XTable>
        </div>

        <div v-else class="empty empty--imp">
          <XIcon name="upload" :size="28" color="var(--t-4)" />
          <p>选一个 CSV 文件，这里会先列出每一行的问题</p>
        </div>
      </div>
      <template #footer>
        <el-button plain @click="impOpen = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" :disabled="!impGood || impBusy" @click="doImport">导入 {{ impGood }} 条</el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import { useSelection } from '@/composables/useSelection'
import SortTh from '@/components/SortTh.vue'
import Pager from '@/components/Pager.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XCheck from '@/components/XCheck.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { exportCsv } from '@/components/download'
import { parseCsv } from '@/components/csv'
import { users } from '@/mock'
import { orgApi, userApi, USE_MOCK } from '@/api'

const router = useRouter()

/** 权限在角色页统一配，这里直接跳过去 */
function gotoRoles() {
  drawer.value = false
  router.push('/roles')
}

/** 部门树来自组织架构接口，与「组织架构」页共用同一份数据 */
type DeptNode = { id: string; name: string; head?: string; staff?: number; children?: DeptNode[] }
type Dept = { id: string; name: string; alias?: string[]; children?: Dept[] }

const depts = ref<Dept[]>([])
const deptsLoading = ref(true)

/** 页面只关心 id / 名称 / 下级，主管与人头数不参与筛选 */
function slimDept(nodes: DeptNode[]): Dept[] {
  return nodes.map((n) => ({
    id: n.id,
    name: n.name,
    children: n.children?.length ? slimDept(n.children) : undefined,
  }))
}

async function loadDepts() {
  deptsLoading.value = true
  try {
    depts.value = slimDept((await orgApi.tree()) as unknown as DeptNode[])
  } catch {
    /* 接口失败时保留已加载的树，错误提示由 http 层统一给 */
  } finally {
    deptsLoading.value = false
  }
}

const rootId = computed(() => depts.value[0]?.id ?? '')
type FlatDept = { id: string; name: string; depth: number; hasChildren: boolean; parent: string }

function flatten(nodes: Dept[], depth = 0, parent = ''): FlatDept[] {
  return nodes.flatMap((n) => [
    { id: n.id, name: n.name, depth, hasChildren: !!n.children?.length, parent },
    ...(n.children ? flatten(n.children, depth + 1, n.id) : []),
  ])
}

const flatAll = computed(() => flatten(depts.value))
const folded = ref(new Set<string>())

const flatDepts = computed(() =>
  flatAll.value.filter((d) => {
    // 父级折叠时隐藏子孙
    let p = d.parent
    while (p) {
      if (folded.value.has(p)) return false
      p = flatAll.value.find((x) => x.id === p)?.parent ?? ''
    }
    return true
  }),
)

function fold(id: string) {
  const s = new Set(folded.value)
  s.has(id) ? s.delete(id) : s.add(id)
  folded.value = s
}

const dept = ref('')
const kw = ref('')
const status = ref('all')
const statusTabs = [
  { key: 'all', label: '全部' },
  { key: 'active', label: '启用' },
  { key: 'disabled', label: '停用' },
  { key: 'pending', label: '待激活' },
]

/** 本地副本：停用/启用即时生效；接后端时改为重新拉取 */
const list = ref<(typeof users)[number][]>([])
const loading = ref(true)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    list.value = (await userApi.list()) as (typeof users)[number][]
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadDepts()
  void load()
})

/** 筛选条件同步到 URL，刷新和分享都不丢 */
useFilterQuery({ q: kw, status, dept }, { defaults: { dept: '' } })

/** 某个部门节点自己 + 所有下级的名称，用来把「技术中心」展开成四个组 */
function deptNamesOf(id: string): string[] {
  const out = new Set<string>()
  const walk = (nodes: Dept[]) => {
    for (const n of nodes) {
      if (n.id === id) {
        const grab = (x: Dept) => {
          out.add(x.name)
          x.alias?.forEach((a) => out.add(a))
          x.children?.forEach(grab)
        }
        grab(n)
      } else if (n.children) {
        walk(n.children)
      }
    }
  }
  walk(depts.value)
  return [...out]
}

const deptScope = computed(() => (dept.value ? deptNamesOf(dept.value) : []))

function countOf(id: string) {
  if (!id || id === rootId.value) return list.value.length
  const names = deptNamesOf(id)
  return list.value.filter((u) => names.some((n) => u.dept.includes(n))).length
}

/** 点根节点表示「全部」，其余按 id 筛 */
function pickDept(d: FlatDept) {
  dept.value = d.depth === 0 ? '' : d.id
}

const isOn = (d: FlatDept) => (d.depth === 0 ? !dept.value : dept.value === d.id)

async function refreshDepts() {
  await Promise.all([loadDepts(), load()])
  toast(`部门人数已按最新用户数据重算，共 ${list.value.length} 位`, 'success')
}

const filtered = computed(() =>
  list.value.filter((u) => {
    const okS = status.value === 'all' || u.status === status.value
    const q = kw.value.trim().toLowerCase()
    const okQ = !q || u.name.toLowerCase().includes(q) || u.phone.includes(q) || u.id.toLowerCase().includes(q)
    const okD = !dept.value || deptScope.value.some((n) => u.dept.includes(n))
    return okS && okQ && okD
  }),
)

/* ---------- 详情抽屉 ---------- */
const drawer = ref(false)
const curId = ref('')
const cur = computed(() => list.value.find((u) => u.id === curId.value) ?? null)

const dialog = ref(false)
const pwdDialog = ref(false)
const newUserDrawer = ref(false)

async function resetPwd() {
  const u = cur.value
  if (!u) return
  try {
    const { expireHours } = await userApi.resetPwd(u.id)
    pwdDialog.value = false
    toast(`重置链接已发给 ${u.name}，${expireHours} 小时内有效`, 'success')
  } catch (e) {
    pwdDialog.value = false
    toast((e as Error).message || '重置失败，稍后再试', 'danger')
  }
}

/* ---------- 批量导入：下载模板 / 读 CSV / 逐行校验 / 导入 ---------- */
const impOpen = ref(false)
const impFile = ref('')
const impBusy = ref(false)
const impRows = ref<ImpRow[]>([])
const fileInput = ref<HTMLInputElement | null>(null)

interface ImpRow {
  idx: number
  name: string
  dept: string
  role: string
  phone: string
  err: string
}

const impGood = computed(() => impRows.value.filter((r) => !r.err).length)
const impBad = computed(() => impRows.value.filter((r) => r.err).length)

function impRowClass({ row }: { row: ImpRow }): string {
  return row.err ? 'is-bad' : ''
}

/** 部门树展开成「全路径」和「名称 → 路径」，导入表的部门列两种写法都认 */
const deptIndex = computed(() => {
  const byPath = new Map<string, string>()
  const byName = new Map<string, string[]>()
  const walk = (nodes: Dept[], trail: string[]) => {
    nodes.forEach((n) => {
      const path = [...trail, n.name].slice(1)
      if (path.length) byPath.set(path.join('/').replace(/\s+/g, ''), path.join(' / '))
      const arr = byName.get(n.name) ?? []
      if (path.length) arr.push(path.join(' / '))
      byName.set(n.name, arr)
      if (n.children) walk(n.children, [...trail, n.name])
    })
  }
  walk(depts.value, [])
  return { byPath, byName }
})

function deptCheck(raw: string): { ok: boolean; path: string } {
  const text = raw.trim()
  const hit = deptIndex.value.byPath.get(text.replace(/\s+/g, '').replace(/／/g, '/'))
  if (hit) return { ok: true, path: hit }
  const names = deptIndex.value.byName.get(text) ?? []
  if (names.length === 1) return { ok: true, path: names[0] }
  return { ok: false, path: text }
}

/** 库里手机号是脱敏的（138****2201），去重要按前 3 后 4 比 */
function phoneLike(masked: string, phone: string): boolean {
  if (!masked || masked === '—') return false
  if (!masked.includes('*')) return masked === phone
  const [pre, post] = masked.split('****')
  return phone.startsWith(pre) && phone.endsWith(post)
}

function validateCells(cells: string[], idx: number): ImpRow {
  const [name = '', deptRaw = '', role = '', phone = ''] = cells.map((c) => c.trim())
  const base: ImpRow = { idx, name, dept: deptRaw, role: role || '普通成员', phone, err: '' }
  if (!name) return { ...base, err: '缺姓名' }
  if (name.length > 20) return { ...base, err: '姓名超过 20 字' }
  if (!/^1[3-9]\d{9}$/.test(phone)) return { ...base, err: '手机号格式不对' }
  if (list.value.some((u) => phoneLike(u.phone, phone))) return { ...base, err: '手机号已存在' }
  const d = deptCheck(deptRaw)
  if (!d.ok) return { ...base, err: '部门不存在' }
  return { ...base, dept: d.path }
}

function openImport() {
  impRows.value = []
  impFile.value = ''
  impOpen.value = true
}

function pickFile() {
  fileInput.value?.click()
}

async function onFile(e: Event) {
  const input = e.target as HTMLInputElement
  const f = input.files?.[0]
  if (!f) return
  impFile.value = f.name
  try {
    const grid = parseCsv(await f.text())
    /* 首行是表头就跳过，不是也照常当数据 */
    const body = grid[0] && grid[0].join('').includes('姓名') ? grid.slice(1) : grid
    const seen = new Set<string>()
    impRows.value = body.map((cells, i) => {
      const row = validateCells(cells, i + 1)
      if (!row.err && seen.has(row.phone)) return { ...row, err: '文件里手机号重复' }
      if (!row.err) seen.add(row.phone)
      return row
    })
  } catch {
    toast('文件读不出来，确认是 CSV 吗', 'danger')
  } finally {
    /* 清空 value，重选同一个文件也能触发 change */
    input.value = ''
  }
}

async function doImport() {
  const good = impRows.value.filter((r) => !r.err)
  if (!good.length) {
    toast('没有可导入的行', 'danger')
    return
  }
  impBusy.value = true
  try {
    const res = (await userApi.import(good.map(({ name, dept, role, phone }) => ({ name, dept, role, phone })))) as {
      added: number
      skipped: number
    }
    await load()
    impOpen.value = false
    impRows.value = []
    impFile.value = ''
    toast(
      res.skipped ? `已导入 ${res.added} 个用户，${res.skipped} 条因手机号重复被跳过` : `已导入 ${res.added} 个用户`,
      'success',
    )
  } catch (e) {
    toast((e as Error).message || '导入失败，稍后再试', 'danger')
  } finally {
    impBusy.value = false
  }
}

function downloadTpl() {
  /* 示例行是演示数据：真实模式只给表头，避免假用户被当成模板内容 */
  const rows = USE_MOCK
    ? [
        ['张三', '技术中心 / IM 平台组', '研发工程师', '13800000000'],
        ['李四', '产品与设计 / 产品组', '产品经理', '13900000000'],
      ]
    : []
  exportCsv('用户导入模板.csv', ['姓名', '部门', '角色', '手机号'], rows)
  toast(
    USE_MOCK ? '模板已下载，填完选文件就能导入' : '模板已下载（仅表头），填完选文件就能导入',
    'success',
  )
}

function openNew() {
  form.name = ''
  form.dept = ''
  form.role = '产品经理'
  form.phone = ''
  errors.name = ''
  errors.dept = ''
  errors.phone = ''
  newUserDrawer.value = true
}

async function createUser() {
  checkOne('name')
  checkOne('dept')
  checkOne('phone')
  if (errors.name || errors.dept || errors.phone) {
    toast('有字段没填对，看标红的地方', 'danger')
    return
  }
  const name = form.name.trim()
  try {
    const created = (await userApi.save({
      name,
      dept: form.dept,
      role: form.role,
      phone: `${form.phone.slice(0, 3)}****${form.phone.slice(7)}`,
      joined: '2026-11-22',
      status: 'pending',
    })) as (typeof list.value)[number]
    list.value.unshift(created)
    newUserDrawer.value = false
    toast(`已新增 ${name}，激活短信已发出`, 'success')
  } catch (e) {
    toast((e as Error).message || '新增失败，稍后再试', 'danger')
  }
}

function openDrawer(u: { id: string }) {
  curId.value = u.id
  drawer.value = true
}

const MODULES: Record<string, string[]> = {
  超级管理员: ['全部模块', '系统配置', '数据导出'],
  产品经理: ['会话管理', '消息审计', 'DING 管理'],
  人事专员: ['用户管理', '组织架构', '操作日志'],
  研发工程师: ['会话管理', '云盘与文件', '在线用户'],
  运营专员: ['会话管理', '群组与公告', '邮件服务'],
  财务主管: ['消息审计', '操作日志'],
  外部联系人: ['仅会话（外部）'],
  客服组长: ['会话管理', '消息审计', 'DING 管理'],
  测试工程师: ['会话管理', '消息审计'],
}

const lastLogin = computed(() => {
  const u = cur.value
  if (!u) return ''
  const seed = Number(u.id.slice(-1)) || 1
  return `2026-11-${String(18 + (seed % 5)).padStart(2, '0')} ${String(9 + seed).padStart(2, '0')}:${String(seed * 7 % 60).padStart(2, '0')}`
})

const loginIp = computed(() => {
  const seed = Number(cur.value?.id.slice(-2) ?? 1) % 200
  return `10.20.${seed % 9}.${40 + seed}`
})

async function toggleStatus() {
  const u = cur.value
  if (!u) return
  const next = u.status === 'active' ? 'disabled' : 'active'
  try {
    await userApi.setStatus(u.id, next)
    u.status = next
  } catch (e) {
    toast((e as Error).message || '状态修改失败，稍后再试', 'danger')
  } finally {
    dialog.value = false
  }
}

function statusText(s: string) {
  return { active: '启用', disabled: '停用', pending: '待激活' }[s] ?? s
}

/* ---------- 资料编辑 ---------- */
const editing = ref(false)
const form = reactive({ name: '', dept: '', role: '', phone: '' })
const errors = reactive({ name: '', dept: '', phone: '' })

const roleOptions = [
  '超级管理员', '产品经理', '人事专员', '研发工程师', '运营专员', '财务主管',
  '外部联系人', '客服组长', '测试工程师', '前端开发', '后端开发', '运维', 'HRBP', '销售经理',
]

/** 部门下拉直接用组织架构树的全路径，新增/调岗都落在真实部门上 */
const deptPaths = computed(() => {
  const out: string[] = []
  const walk = (nodes: Dept[], trail: string[]) => {
    for (const n of nodes) {
      const t = [...trail, n.name]
      if (t.length > 1) out.push(t.join(' / '))
      if (n.children) walk(n.children, t)
    }
  }
  walk(depts.value, [])
  return out
})

const deptOptions = computed(() => {
  const d = cur.value?.dept
  return d && !deptPaths.value.includes(d) ? [d, ...deptPaths.value] : deptPaths.value
})

function startEdit() {
  const u = cur.value
  if (!u) return
  form.name = u.name
  form.dept = u.dept
  form.role = u.role
  form.phone = u.phone.replace(/\*/g, '0')
  errors.name = ''
  errors.dept = ''
  errors.phone = ''
  editing.value = true
}

function cancelEdit() {
  editing.value = false
}

function checkOne(k: 'name' | 'dept' | 'phone') {
  if (k === 'name') {
    const v = form.name.trim()
    errors.name = v.length < 2 ? '姓名至少 2 个字' : v.length > 12 ? '姓名不超过 12 个字' : ''
  }
  if (k === 'dept') errors.dept = form.dept ? '' : '请选择部门'
  if (k === 'phone') errors.phone = /^1[3-9]\d{9}$/.test(form.phone) ? '' : '请输入 11 位有效手机号'
}

async function saveEdit() {
  const u = cur.value
  if (!u) return
  checkOne('name')
  checkOne('dept')
  checkOne('phone')
  if (errors.name || errors.dept || errors.phone) {
    toast('有字段未通过校验，请检查标红项', 'danger')
    return
  }
  const patch = {
    name: form.name.trim(),
    dept: form.dept,
    role: form.role,
    phone: `${form.phone.slice(0, 3)}****${form.phone.slice(7)}`,
  }
  try {
    await userApi.save({ id: u.id, ...patch })
    Object.assign(u, patch)
    editing.value = false
    toast(`已保存 ${u.name} 的资料`)
  } catch (e) {
    toast((e as Error).message || '保存失败，稍后再试', 'danger')
  }
}

watch(drawer, (v) => {
  if (!v) editing.value = false
})
/**
 * 用户表原来写死不分页：真实组织 400+ 人时一次性渲染 400 多行 DOM，
 * 滚动卡、表头也保不住（.table-wrap 没有纵向滚动条，sticky 等于失效）。
 * 改成默认 20 条一页，筛选结果再多也只有一屏的量。
 */
const { sorted, paged, total, page, pages, size, sizeOptions, sortKey, sortDir, sortBy, setPage, setSize } = useTable(filtered, {
  pageSize: 20,
  sorters: { joined: (u) => u.joined },
})

/* ---------- 多选与批量启停 ---------- */
const sel = useSelection(paged)
const bulkBusy = ref(false)

watch([kw, status, dept], () => sel.clear())

async function bulkSetStatus(to: 'active' | 'disabled') {
  const ids = sel.picked.value
  if (!ids.length || bulkBusy.value) return
  const todo = list.value.filter((u) => ids.includes(u.id) && u.status !== to)
  const skipped = ids.length - todo.length
  if (!todo.length) {
    toast(`选中的用户都已是「${statusText(to)}」状态`, 'info')
    return
  }
  bulkBusy.value = true
  try {
    await Promise.all(todo.map((u) => userApi.setStatus(u.id, to)))
    todo.forEach((u) => {
      u.status = to
    })
    sel.clear()
    toast(
      `已${statusText(to)} ${todo.length} 位用户${skipped ? `，另有 ${skipped} 位状态未变` : ''}`,
      to === 'active' ? 'success' : 'warn',
    )
  } catch (e) {
    toast((e as Error).message || '批量修改失败，稍后再试', 'danger')
  } finally {
    bulkBusy.value = false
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

.card {
  overflow: hidden;
}

.table {
  table-layout: fixed;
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

.layout {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: var(--sp-3);
  align-items: start;
}

.dept {
  padding: 10px;
  position: sticky;
  top: calc(var(--h-top) + var(--sp-4));
}

.dept__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 6px 10px;
  font-size: var(--fs-1);
  color: var(--t-4);
  letter-spacing: 0.4px;
}

.dept__list {
  display: flex;
  flex-direction: column;
  gap: 1px;
  max-height: calc(100vh - 310px);
  overflow-y: auto;
  padding-right: 2px;
  scrollbar-width: thin;
}

.dept__ph {
  padding: 12px 8px;
  font-size: var(--fs-2);
  color: var(--t-4);
}

.dept__list li {
  display: flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  padding-right: 8px;
  border-radius: 8px;
  cursor: pointer;
  font-size: var(--fs-2);
  color: var(--t-2);
  transition: background 0.16s, color 0.16s;
}

.dept__list li:hover {
  background: var(--bg-soft);
}

.dept__list li.is-on {
  background: var(--c-brand-50);
  color: var(--c-brand-600);
  font-weight: 600;
}

.dept__list li svg {
  transition: transform 0.2s;
}

.dept__list li svg.is-fold {
  transform: rotate(-90deg);
}

.dept__gap {
  width: 13px;
}

.dept__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dept__n {
  font-size: 11px;
  color: var(--t-4);
  font-variant-numeric: tabular-nums;
}

.dept__list li.is-on .dept__n {
  color: var(--c-brand);
}

.main {
  min-width: 0;
}

.bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px var(--sp-3);
}

.search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  width: 280px;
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
  height: 28px;
  padding: 0 11px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-3);
  cursor: pointer;
}

.tabs button.is-on {
  background: var(--xf-bg-card);
  color: var(--t-1);
  font-weight: 600;
  box-shadow: var(--sd-1);
}

.grow {
  flex: 1;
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

.usr {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.usr__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.usr__name {
  font-size: var(--fs-3);
  font-weight: 550;
  color: var(--t-1);
}

.usr__id {
  font-size: 11px;
  color: var(--t-4);
}

.mono {
  font-variant-numeric: tabular-nums;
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
.status.is-disabled i { background: var(--t-4); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-text-secondary) 12%, transparent); }
.status.is-pending i { background: var(--c-warn); box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-av-4) 12%, transparent); }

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
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--xf-text-inverse);
  background: var(--c-brand);
  font-weight: 600;
}

.w-status { width: 80px; }
/**
 * 用户列原来没写死，被其他列挤到 129px：头像 34 + 间距 10 之后只剩 ~50px，
 * 四个字的名字会截成两个字加省略号。这里给它 146（能容下五个汉字的名字），
 * 部门列让 6px 出来，两边都还收得住。
 */
.w-usr { width: 146px; }
.w-dept { width: 150px; }
.w-act { width: 96px; }

.table th,
.table td {
  white-space: nowrap;
}

/* 左树占掉 248px 后右侧只剩六百来宽，表格该自己横滚，
   否则 td 内容会压到邻列上（部门、角色、手机号互相盖住） */
.tbl-scroll {
  overflow-x: auto;
  overflow-y: hidden;
}

/* 1366 的笔记本上右侧列表卡只有 802px 内宽，8 列按 18px 内边距排不下会横滚；
   这页单独收到 12px，首末列留 18px 贴卡片边 */
.tbl-scroll .table th,
.tbl-scroll .table td {
  padding-left: 12px;
  padding-right: 12px;
}

.tbl-scroll .table th:first-child,
.tbl-scroll .table td:first-child {
  padding-left: 18px;
}

.tbl-scroll .table th:last-child,
.tbl-scroll .table td:last-child {
  padding-right: 18px;
}

.tbl-scroll .table {
  min-width: 800px;
}

/* ---------- 抽屉内容 ---------- */
.det__hero {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: var(--sp-3);
  border-bottom: 1px dashed var(--bd-1);
}

.det__meta {
  min-width: 0;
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

.perms {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.acts-log {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.acts-log li {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 6px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

.acts-log li:hover {
  background: var(--bg-soft);
}

.acts-log li span {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.acts-log li i {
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

.dev {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.dev li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 8px;
  border-radius: 9px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

.dev li:hover {
  background: var(--bg-soft);
}

.dev__ic {
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 7px;
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.dev__t {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 1080px) {
  .layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .dept {
    position: static;
  }
}

/* ---------- 编辑表单 ---------- */
.form {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding-top: var(--sp-3);
  animation: fmIn 0.28s cubic-bezier(0.22, 0.82, 0.24, 1);
}

@keyframes fmIn {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
}

.fm {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.fm__lb {
  font-size: var(--fs-2);
  font-weight: 500;
  color: var(--t-2);
}

.fm .field {
  width: 100%;
  font-size: var(--fs-2);
}

.fm .field.is-err {
  border-color: var(--c-danger);
  background: color-mix(in srgb, var(--xf-danger) 2%, #fff);
}

.fm .field.is-err:focus {
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--xf-danger) 12%, transparent);
}

.fm__err {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: var(--fs-1);
  color: var(--c-danger);
  line-height: 1.4;
}

.sel {
  position: relative;
}

.sel .field {
  appearance: none;
  padding-right: 30px;
  cursor: pointer;
}

.sel__ic {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
}

.form__tip {
  font-size: var(--fs-1);
  color: var(--t-4);
  line-height: 1.6;
  padding-top: 2px;
}

/* ---------- 批量导入 ---------- */
.imp__bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 14px;
  margin-bottom: 4px;
  border-bottom: 1px solid var(--bd-2);
}

.imp__file {
  display: none;
}

.imp__name {
  font-size: var(--fs-2);
  color: var(--t-3);
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.imp__sum {
  font-size: var(--fs-2);
  color: var(--t-3);
}

.table--imp {
  margin-top: 8px;
  table-layout: fixed;
}

.table--imp tbody td {
  height: 56px;
  padding: 0 12px;
  vertical-align: middle;
}

.imp__dept {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--t-2);
}

.table--imp .w-i {
  width: 40px;
}

.table--imp .w-name {
  width: 84px;
}

.table--imp .w-role {
  width: 104px;
}

.table--imp .w-tel {
  width: 124px;
}

.table--imp .w-chk {
  width: 148px;
}

.table--imp tbody tr.is-bad td {
  background: color-mix(in srgb, var(--xf-danger) 1%, #fff);
}

.imp__err {
  font-size: var(--fs-1);
  color: var(--c-danger);
}

.empty--imp {
  padding: 56px 0;
  gap: 10px;
}

.empty--imp p {
  font-size: var(--fs-2);
  color: var(--t-4);
}
</style>
