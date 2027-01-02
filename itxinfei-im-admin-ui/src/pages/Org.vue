<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>组织架构</h1>
      </div>
      <div class="pg-head__act">
        <el-button plain @click="openImp"><XIcon name="upload" :size="15" /> 批量导入</el-button>
        <el-button type="primary" @click="openCreate(tree[0]?.id ?? '')"><XIcon name="plus" :size="15" /> 新建部门</el-button>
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

    <div class="org">
      <aside class="card tree">
        <div class="tree__head">
          <h3>部门结构</h3>
          <span class="muted">{{ deptTotal }} 个部门</span>
        </div>
        <el-input v-model="tkw" class="search-el tree__search" placeholder="搜索部门" clearable>
          <template #prefix><XIcon name="search" :size="15" color="var(--t-4)" /></template>
        </el-input>

        <ul class="tnodes">
          <li
            v-for="r in flat"
            :key="r.node.id"
            class="trow"
            :class="{ 'is-on': selId === r.node.id }"
            :style="{ paddingLeft: 8 + r.level * 16 + 'px' }"
            @click="pick(r.node.id)"
          >
            <button v-if="r.has" class="caret" :class="{ 'is-open': expanded.includes(r.node.id) }" @click.stop="toggle(r.node.id)">
              <XIcon name="chevronRight" :size="13" color="var(--t-3)" />
            </button>
            <span v-else class="caret caret--ph" />
            <span class="trow__n">{{ r.node.name }}</span>
            <span class="trow__c mono">{{ r.node.staff }}</span>
          </li>
          <li v-if="treeLoading" class="trow trow--empty">正在加载部门结构…</li>
          <li v-else-if="treeFailed" class="trow trow--empty">部门结构加载失败</li>
          <li v-else-if="!flat.length" class="trow trow--empty">{{ tkw ? '没有匹配的部门' : '暂无部门数据' }}</li>
        </ul>
      </aside>

      <section class="card main">
        <div class="dhead">
          <div class="dhead__txt">
            <div class="path">
              <span v-for="(c, i) in crumbs" :key="c.id">
                {{ c.name }}<i v-if="i < crumbs.length - 1">/</i>
              </span>
            </div>
            <h2>{{ sel.name }}</h2>
            <p class="dmeta">
              负责人 <b>{{ sel.head }}</b>
              <i>·</i>{{ sel.staff }} 人
              <i>·</i>{{ sel.children?.length ?? 0 }} 个下级部门
            </p>
          </div>
          <div class="dhead__act">
            <el-button plain size="small" @click="openEdit(sel.id)"><XIcon name="sliders" :size="14" /> 部门设置</el-button>
            <el-button type="primary" size="small" @click="openCreate(sel.id)"><XIcon name="plus" :size="14" /> 子部门</el-button>
          </div>
        </div>

        <div class="tabs main__tabs">
          <button :class="{ 'is-on': tab === 'members' }" @click="tab = 'members'">
            成员<span class="tabs__n">{{ members.length }}</span>
          </button>
          <button :class="{ 'is-on': tab === 'sub' }" @click="tab = 'sub'">
            子部门<span class="tabs__n">{{ sel.children?.length ?? 0 }}</span>
          </button>
        </div>

        <span id="org-mem-cap" class="sr-only">组织成员列表</span>
        <div v-if="tab === 'members'" class="table-wrap" role="region" tabindex="0" aria-labelledby="org-mem-cap">
          <XTable class="clickable" :data="pagedMem" row-key="id" @row-click="openMem">
            <el-table-column label="成员" min-width="230">
              <template #default="{ row }">
                <div class="mem">
                  <XAvatar :name="row.name" :size="30" :seed="row.id" />
                  <div class="mem__txt">
                    <b>{{ row.name }}<span v-if="row.name === sel.head" class="tag tag--brand lead">主管</span></b>
                    <i class="mono">{{ row.id }}</i>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="岗位" width="128">
              <template #default="{ row }"><span class="muted">{{ row.post }}</span></template>
            </el-table-column>
            <el-table-column label="手机号" width="128">
              <template #default="{ row }"><span class="mono muted">{{ row.phone }}</span></template>
            </el-table-column>
            <el-table-column width="116">
              <template #header><SortTh label="入职时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" /></template>
              <template #default="{ row }"><span class="mono muted">{{ row.at }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="92">
              <template #default="{ row }"><span class="status" :class="`is-${row.state === '在职' ? 'success' : 'warn'}`"><i />{{ row.state }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="84">
              <template #default="{ row }">
                <div class="acts"><el-button link type="primary" @click.stop="openMem(row)">详情</el-button></div>
              </template>
            </el-table-column>

            <template #empty>
              <div v-if="staffFailed" class="empty">
                <p>没取到成员数据</p>
                <el-button plain size="small" @click="loadStaff">重试</el-button>
              </div>
              <div v-else class="empty"><p>该部门还没有成员，等待成员调入</p></div>
            </template>
          </XTable>
        </div>

        <div v-else class="subs">
          <template v-if="sel.children?.length">
            <button v-for="c in sel.children" :key="c.id" class="subcard" @click="pick(c.id)">
              <div class="subcard__top">
                <span class="subcard__ic"><XIcon name="building" :size="15" color="var(--c-brand)" /></span>
                <b>{{ c.name }}</b>
                <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
              </div>
              <p>负责人 {{ c.head }} · {{ c.children?.length ?? 0 }} 个下级</p>
              <span class="tag tag--neutral">{{ c.staff }} 人</span>
            </button>
          </template>
          <div v-else class="empty empty--sub">
            <XIcon name="building" :size="28" color="var(--t-4)" />
            <p>该部门暂无下级部门</p>
          </div>
        </div>

        <Pager
          v-if="tab === 'members'"
          :total="totalMem"
          :page="memPage"
          :pages="memPages"
          :size="memSize"
          :size-options="memSizeOptions"
          unit="位"
          @size="setMemSize"
          @page="setMemPage"
        />
        <footer v-else class="pager">
          <span class="muted">共 {{ sel.children ? sel.children.length : 0 }} 个下级部门</span>
        </footer>
      </section>
    </div>

    <XDrawer v-model="drawer" title="成员详情" :subtitle="curMem ? curMem.id : ''" :width="480">
      <div v-if="curMem" class="det">
        <div class="mhero">
          <XAvatar :name="curMem.name" :size="56" :seed="curMem.id" />
          <div class="mhero__txt">
            <b>{{ curMem.name }}</b>
            <div class="mhero__tags">
              <span class="tag tag--brand">{{ curMem.post }}</span>
              <span class="tag tag--neutral">{{ sel.name }}</span>
              <span class="status" :class="`is-${curMem.state === '在职' ? 'success' : 'warn'}`"><i />{{ curMem.state }}</span>
            </div>
          </div>
        </div>

        <ul class="kv">
          <li><span>工号</span><b class="mono">{{ curMem.id }}</b></li>
          <li><span>手机号</span><b class="mono">{{ curMem.phone }}</b></li>
          <li><span>入职时间</span><b class="mono">{{ curMem.at }}</b></li>
          <li><span>在职状态</span><b>{{ curMem.state }}</b></li>
          <li class="kv__wide"><span>所属部门</span><b>{{ crumbs.map((c) => c.name).join(' / ') }}</b></li>
          <li class="kv__wide"><span>直属上级</span><b>{{ curMem.name === sel.head ? '—' : sel.head }}</b></li>
        </ul>

        <section class="blk">
          <div class="blk__head">
            <h4>岗位调整</h4>
            <span class="blk__sub">保存后立即生效</span>
          </div>
          <div class="post-row">
            <el-select v-model="draftPost" class="sel-el field--sel">
              <el-option v-for="p in postOptions" :key="p" :value="p" :label="p" />
            </el-select>
            <el-button type="primary" size="small" :disabled="draftPost === curMem.post || memBusy" @click="savePost">保存岗位</el-button>
          </div>
        </section>

        <section class="blk">
          <div class="blk__head">
            <h4>组织关系</h4>
          </div>
          <div class="rel">
            <span class="rel__k">汇报线</span>
            <span class="rel__v">{{ curMem.name === sel.head ? '本人即部门负责人，直接向中心负责人汇报' : `${sel.head} → ${curMem.name}` }}</span>
            <span class="rel__k">协作部门</span>
            <span class="rel__v">产品与设计 / 交付中心</span>
            <span class="rel__k">账号状态</span>
            <span class="rel__v">IM 账号已激活，可收发消息</span>
          </div>
        </section>
      </div>

      <template #footer>
        <el-button plain @click="toast('已打开成员档案', 'info')"><XIcon name="file" :size="14" /> 查看档案</el-button>
        <span class="grow" />
        <el-button :class="curMem?.name === sel.head ? 'btn--ghost' : 'btn--primary'"
          :disabled="curMem?.name === sel.head || memBusy"
          @click="setHead">
          <XIcon name="shield" :size="14" /> {{ curMem?.name === sel.head ? '当前主管' : '设为主管' }}
        </el-button>
      </template>
    </XDrawer>

    <XDrawer
      v-model="deptDrawer"
      :title="deptMode === 'create' ? '新建部门' : '部门设置'"
      :subtitle="deptMode === 'create' ? '新部门挂在选中的上级下' : sel.name"
      :width="460"
    >
      <div class="dfm">
        <div class="fm">
          <span class="fm__lb">部门名称</span>
          <el-input
            v-model="deptForm.name"
            class="field-el"
            :class="{ 'is-err': deptErr }"
            maxlength="20"
            show-word-limit
            placeholder="如：内容运营"
            @input="deptErr = ''"
          />
          <span v-if="deptErr" class="fm__err">{{ deptErr }}</span>
        </div>
        <div v-if="deptMode === 'create'" class="fm">
          <span class="fm__lb">上级部门</span>
          <el-select v-model="deptForm.parentId" class="sel-el field--sel">
            <el-option v-for="p in parentOptions" :key="p.id" :value="p.id" :label="p.label" />
          </el-select>
        </div>
        <div class="fm">
          <span class="fm__lb">负责人</span>
          <el-input v-model="deptForm.head" class="field-el" placeholder="姓名，留空则待指定" />
        </div>
        <p class="form__tip">保存后部门树、用户管理的部门筛选和部门人数一起更新。</p>
      </div>
      <template #footer>
        <el-button plain class="del" v-if="deptMode === 'edit'" @click="askDelete">
          <XIcon name="trash" :size="14" /> 删除部门
        </el-button>
        <span class="grow" />
        <el-button plain @click="deptDrawer = false">取消</el-button>
        <el-button type="primary" :disabled="saving" @click="submitDept">{{ deptMode === 'create' ? '创建部门' : '保存' }}</el-button>
      </template>
    </XDrawer>

    <XDialog v-model="delOpen" title="删除部门" :desc="delDesc" confirm-text="删除" tone="danger" @confirm="doDelete" />

    <XDrawer v-model="impOpen" title="批量导入部门" :width="700">
      <div class="imp">
        <div class="imp__bar">
          <el-button plain size="small" @click="downloadTpl"><XIcon name="download" :size="14" /> 下载模板</el-button>
          <el-button type="primary" size="small" @click="impFileInput?.click()">
            <XIcon name="upload" :size="14" color="var(--xf-text-inverse)" /> 选择文件
          </el-button>
          <input ref="impFileInput" type="file" accept=".csv,text/csv" class="imp__file" @change="onImpFile" />
          <span v-if="impFileName" class="imp__name mono">{{ impFileName }}</span>
          <span class="grow" />
          <span v-if="impRows.length" class="imp__sum">{{ impGood }} 条可导入 · {{ impBad }} 条待修正</span>
        </div>

        <div v-if="impRows.length" class="table-wrap" role="region" tabindex="0" aria-labelledby="org-imp-cap">
          <span id="org-imp-cap" class="sr-only">导入预览</span>
          <XTable :data="impRows" row-key="idx" :row-class-name="impRowClass">
            <el-table-column label="#" width="64">
              <template #default="{ row }"><span class="mono muted">{{ row.idx }}</span></template>
            </el-table-column>
            <el-table-column label="部门名称" min-width="140">
              <template #default="{ row }">{{ row.name || '—' }}</template>
            </el-table-column>
            <el-table-column label="上级部门" min-width="120">
              <template #default="{ row }"><span class="muted"><span class="imp__dept">{{ row.parent || '—' }}</span></span></template>
            </el-table-column>
            <el-table-column label="负责人" min-width="100">
              <template #default="{ row }"><span class="muted">{{ row.head || '待指定' }}</span></template>
            </el-table-column>
            <el-table-column label="校验" min-width="140">
              <template #default="{ row }">
                <span v-if="row.err" class="imp__err">{{ row.err }}</span>
                <span v-else class="status is-success"><i />可导入</span>
              </template>
            </el-table-column>
          </XTable>
        </div>

        <div v-else class="empty empty--imp">
          <XIcon name="upload" :size="28" color="var(--t-4)" />
          <p>选一个 CSV，每行一个部门，逐行先校验</p>
        </div>
      </div>

      <template #footer>
        <el-button plain @click="impOpen = false">取消</el-button>
        <span class="grow" />
        <el-button type="primary" :disabled="!impGood || impBusy" @click="doImp">
          {{ impBusy ? '导入中…' : `导入 ${impGood} 条` }}
        </el-button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import SortTh from '@/components/SortTh.vue'
import Pager from '@/components/Pager.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import XDialog from '@/components/XDialog.vue'
import { toast } from '@/components/toast'
import { exportCsv } from '@/components/download'
import { parseCsv } from '@/components/csv'
import { deptTree, orgPosts, type DeptNode } from '@/mock'
import { USE_MOCK, orgApi, userApi } from '@/api'

/**
 * 部门树：真实模式初值为空，接口回来再填充；只有演示模式才预置本地树。
 * 接口失败时保持空态并提示，不回落到演示数据。
 */
const tree = ref<DeptNode[]>(USE_MOCK ? (JSON.parse(JSON.stringify(deptTree)) as DeptNode[]) : [])
const treeLoading = ref(false)
const treeFailed = ref(false)

async function loadTree(): Promise<void> {
  if (USE_MOCK) return
  treeLoading.value = true
  treeFailed.value = false
  try {
    tree.value = (await orgApi.tree()) as unknown as DeptNode[]
  } catch {
    tree.value = []
    treeFailed.value = true
  } finally {
    treeLoading.value = false
  }
}

onMounted(loadTree)

const tkw = ref('')
const selId = ref('D11')
const expanded = ref<string[]>(['D1', 'D11'])
const tab = ref<'members' | 'sub'>('members')

useFilterQuery({ dept: selId }, { defaults: { dept: 'D11' } })

const allNodes = computed(() => {
  const list: DeptNode[] = []
  const walk = (nodes: DeptNode[]) => {
    nodes.forEach((n) => {
      list.push(n)
      if (n.children) walk(n.children)
    })
  }
  walk(tree.value)
  return list
})

const sel = computed(() => allNodes.value.find((n) => n.id === selId.value) ?? tree.value[0])

const crumbs = computed(() => {
  const path: DeptNode[] = []
  const walk = (nodes: DeptNode[], trail: DeptNode[]): boolean => {
    for (const n of nodes) {
      const t = [...trail, n]
      if (n.id === sel.value.id) {
        path.push(...t)
        return true
      }
      if (n.children && walk(n.children, t)) return true
    }
    return false
  }
  walk(tree.value, [])
  return path
})

const matchDeep = (n: DeptNode, q: string): boolean =>
  n.name.includes(q) || !!n.children?.some((c) => matchDeep(c, q))

const flat = computed(() => {
  const q = tkw.value.trim()
  const out: { node: DeptNode; level: number; has: boolean }[] = []
  const walk = (nodes: DeptNode[], level: number) => {
    for (const n of nodes) {
      const hit = !q || matchDeep(n, q)
      if (!hit) continue
      out.push({ node: n, level, has: !!n.children?.length })
      if (n.children?.length && (q || expanded.value.includes(n.id))) walk(n.children, level + 1)
    }
  }
  walk(tree.value, 0)
  return out
})

function toggle(id: string) {
  const i = expanded.value.indexOf(id)
  i >= 0 ? expanded.value.splice(i, 1) : expanded.value.push(id)
}

function pick(id: string) {
  selId.value = id
  const n = allNodes.value.find((x) => x.id === id)
  if (n?.children?.length && !expanded.value.includes(id)) expanded.value.push(id)
}

/* ---------- 成员：数据走 orgApi.staff()，岗位与负责人改动走接口 ---------- */
interface Mem {
  id: string
  name: string
  post: string
  phone: string
  at: string
  state: string
}

const members = ref<Mem[]>([])
/** 成员表取数失败：区分「这个部门真没人」和「接口挂了」，两者文案不能共用 */
const staffFailed = ref(false)
const drawer = ref(false)
const curMem = ref<Mem | null>(null)
const curMemId = ref('')
const draftPost = ref('')
const memBusy = ref(false)

/** 岗位下拉：接口来的岗位可能不在固定清单里（架构师、SRE、HRBP 等），先补上当前这个人自己的 */
const postOptions = computed(() => {
  const cur = curMem.value?.post
  return cur && !orgPosts.includes(cur) ? [cur, ...orgPosts] : orgPosts
})

/**
 * 成员表原来写死不分页：真实部门 400+ 人时全量铺开，表头随页面滚走。
 * 改成 20 条一页；「下级部门」那个 tab 是树形列表，不受影响。
 */
const {
  sorted: sortedMem,
  paged: pagedMem,
  total: totalMem,
  page: memPage,
  pages: memPages,
  size: memSize,
  sizeOptions: memSizeOptions,
  sortKey,
  sortDir,
  sortBy,
  setPage: setMemPage,
  setSize: setMemSize,
} = useTable(members, {
  pageSize: 20,
  sorters: { at: (m) => m.at },
})

async function loadStaff() {
  try {
    const rows = (await orgApi.staff(sel.value.id)) as unknown as Mem[]
    members.value = rows
    staffFailed.value = false
    if (curMemId.value) curMem.value = rows.find((m) => m.id === curMemId.value) ?? null
  } catch {
    /* 取不到成员就明确报错，别让上一部门的名单挂在新部门下面 */
    members.value = []
    staffFailed.value = true
  }
}

watch(
  () => sel.value.id,
  () => {
    curMemId.value = ''
    tab.value = 'members'
    void loadStaff()
  },
  { immediate: true }
)

function openMem(m: Mem) {
  curMemId.value = m.id
  curMem.value = m
  draftPost.value = m.post
  drawer.value = true
}

async function savePost() {
  const mem = curMem.value
  if (!mem || memBusy.value || draftPost.value === mem.post) return
  memBusy.value = true
  try {
    const res = await orgApi.memberPost({ deptId: sel.value.id, memberId: mem.id, post: draftPost.value })
    members.value = res.staff as unknown as Mem[]
    curMem.value = members.value.find((m) => m.id === mem.id) ?? null
    toast(`${mem.name} 的岗位已更新为「${draftPost.value}」`, 'success')
  } catch (e) {
    toast((e as Error).message, 'danger')
  } finally {
    memBusy.value = false
  }
}

async function setHead() {
  const mem = curMem.value
  if (!mem || memBusy.value) return
  const prev = sel.value.head
  if (prev === mem.name) return
  memBusy.value = true
  try {
    const res = await orgApi.leader({ deptId: sel.value.id, memberId: mem.id })
    tree.value = res.tree as unknown as DeptNode[]
    members.value = res.staff as unknown as Mem[]
    curMem.value = members.value.find((m) => m.id === mem.id) ?? null
    draftPost.value = curMem.value?.post ?? ''
    toast(
      prev && prev !== '待指定'
        ? `${mem.name} 已设为「${sel.value.name}」负责人，原负责人 ${prev} 卸任`
        : `${mem.name} 已设为「${sel.value.name}」负责人`,
      'success'
    )
  } catch (e) {
    toast((e as Error).message, 'danger')
  } finally {
    memBusy.value = false
  }
}

/* ---------- 指标：全部按当前树算，不再写死 ---------- */
const deptTotal = computed(() => {
  let n = 0
  const walk = (nodes: DeptNode[]) =>
    nodes.forEach((x) => {
      n++
      if (x.children) walk(x.children)
    })
  walk(tree.value[0]?.children ?? [])
  return n
})

const leafGroups = computed(() => {
  let n = 0
  const walk = (nodes: DeptNode[]) =>
    nodes.forEach((x) => {
      if (x.children?.length) walk(x.children)
      else n++
    })
  walk(tree.value[0]?.children ?? [])
  return n
})

const pendingHeads = computed(() => {
  let n = 0
  const walk = (nodes: DeptNode[]) =>
    nodes.forEach((x) => {
      if (!x.head || x.head === '待指定') n++
      if (x.children) walk(x.children)
    })
  walk(tree.value[0]?.children ?? [])
  return n
})

const stats = computed(() => [
  {
    label: '部门总数',
    value: String(deptTotal.value),
    note: `含 ${tree.value[0]?.children?.length ?? 0} 个中心`,
    icon: 'building',
    tone: 'brand',
  },
  {
    label: '在职人数',
    value: (tree.value[0]?.staff ?? 0).toLocaleString(),
    note: '按组织架构统计',
    icon: 'users',
    tone: 'success',
  },
  { label: '直属小组', value: String(leafGroups.value), note: '没有下级部门的组', icon: 'folder', tone: 'warn' },
  {
    label: '待指定负责人',
    value: String(pendingHeads.value),
    note: '新建部门默认待指定',
    icon: 'alert',
    tone: 'danger',
  },
])

/* ---------- 部门增删改 ---------- */
const deptDrawer = ref(false)
const deptMode = ref<'create' | 'edit'>('create')
const editingId = ref('')
const deptErr = ref('')
const saving = ref(false)
const deptForm = reactive({ name: '', head: '', parentId: '' })
const delOpen = ref(false)

const parentOptions = computed(() => {
  const out: { id: string; label: string }[] = []
  const walk = (nodes: DeptNode[], trail: string[]) =>
    nodes.forEach((n) => {
      const p = [...trail, n.name]
      out.push({ id: n.id, label: p.join(' / ') })
      if (n.children) walk(n.children, p)
    })
  walk(tree.value, [])
  return out
})

function openCreate(parentId: string) {
  deptMode.value = 'create'
  deptErr.value = ''
  deptForm.name = ''
  deptForm.head = ''
  deptForm.parentId = parentId || tree.value[0]?.id || ''
  deptDrawer.value = true
}

function openEdit(id: string) {
  const n = allNodes.value.find((x) => x.id === id)
  if (!n) return
  deptMode.value = 'edit'
  editingId.value = id
  deptErr.value = ''
  deptForm.name = n.name
  deptForm.head = n.head === '待指定' ? '' : n.head
  deptDrawer.value = true
}

async function submitDept() {
  const name = deptForm.name.trim()
  if (!name) {
    deptErr.value = '请填写部门名称'
    return
  }
  saving.value = true
  try {
    const res =
      deptMode.value === 'create'
        ? await orgApi.create({ parentId: deptForm.parentId, name, head: deptForm.head.trim() })
        : await orgApi.update({ id: editingId.value, name, head: deptForm.head.trim() })
    tree.value = res as unknown as DeptNode[]
    if (deptMode.value === 'create') {
      const parent = allNodes.value.find((n) => n.id === deptForm.parentId)
      const made = parent?.children?.find((c) => c.name === name)
      if (!expanded.value.includes(deptForm.parentId)) expanded.value.push(deptForm.parentId)
      if (made) selId.value = made.id
      toast(`已创建「${name}」`, 'success')
    } else {
      toast(`「${name}」已保存`, 'success')
    }
    deptDrawer.value = false
  } catch (e) {
    deptErr.value = (e as Error).message
  } finally {
    saving.value = false
  }
}

const delDesc = computed(() => {
  const n = sel.value
  const sub = n.children?.length ?? 0
  return sub
    ? `「${n.name}」下还有 ${sub} 个下级部门，需要先删下级。`
    : `删除后「${n.name}」从组织架构里移除，成员要先调岗。`
})

function askDelete() {
  delOpen.value = true
}

async function doDelete() {
  const name = sel.value.name
  try {
    const res = await orgApi.remove(selId.value)
    tree.value = res as unknown as DeptNode[]
    selId.value = tree.value[0]?.id ?? ''
    deptDrawer.value = false
    toast(`已删除「${name}」`, 'success')
  } catch (e) {
    toast((e as Error).message, 'danger')
  }
}

/* ---------- 部门批量导入：CSV 三列，先校验再落库 ---------- */
interface ImpRow {
  idx: number
  name: string
  parent: string
  parentPath: string
  head: string
  err: string
}

const impOpen = ref(false)
const impFileInput = ref<HTMLInputElement | null>(null)
const impFileName = ref('')
const impRows = ref<ImpRow[]>([])
const impBusy = ref(false)
const contactNames = ref<string[]>([])

const impGood = computed(() => impRows.value.filter((r) => !r.err).length)
const impBad = computed(() => impRows.value.filter((r) => r.err).length)

function impRowClass({ row }: { row: ImpRow }): string {
  return row.err ? 'is-bad' : ''
}

const normPath = (s: string) => s.replace(/\s+/g, '').replace(/／/g, '/')

/** 路径索引：path（'心飞科技/技术中心'）→ id，末级名 → id[]，父 id → 已有子部门名 */
function makeIndex() {
  const byPath = new Map<string, string>()
  const byName = new Map<string, string[]>()
  const children = new Map<string, Set<string>>()
  const walk = (nodes: DeptNode[], trail: string[]) =>
    nodes.forEach((n) => {
      const p = [...trail, n.name]
      byPath.set(p.join('/'), n.id)
      byName.set(n.name, [...(byName.get(n.name) ?? []), n.id])
      const set = children.get(n.id) ?? new Set<string>()
      ;(n.children ?? []).forEach((c) => set.add(c.name))
      children.set(n.id, set)
      if (n.children) walk(n.children, p)
    })
  walk(tree.value, [])
  return { byPath, byName, children }
}

function pathOfId(byPath: Map<string, string>, id: string) {
  for (const [p, v] of byPath) if (v === id) return p
  return ''
}

/** 上级留空挂根；写全路径按路径查（允许省略根节点名）；只写末级名时要求全树唯一 */
function resolveParent(raw: string, idx: ReturnType<typeof makeIndex>) {
  const root = tree.value[0]
  const rootName = root?.name ?? ''
  const text = normPath(raw)
  if (!text) return { ok: true, id: root?.id ?? '', path: rootName }
  const direct = idx.byPath.get(text) ?? (rootName ? idx.byPath.get(`${rootName}/${text}`) : undefined)
  if (direct) {
    return { ok: true, id: direct, path: pathOfId(idx.byPath, direct) || `${rootName}/${text}` }
  }
  const ids = idx.byName.get(raw.trim()) ?? []
  if (ids.length === 1) return { ok: true, id: ids[0], path: pathOfId(idx.byPath, ids[0]) }
  return { ok: false, id: '', path: raw.trim() }
}

function openImp() {
  impRows.value = []
  impFileName.value = ''
  impOpen.value = true
  if (!contactNames.value.length) {
    void userApi.list().then((rows) => {
      contactNames.value = (rows as unknown as { name: string }[]).map((u) => u.name)
    })
  }
}

async function onImpFile(e: Event) {
  const input = e.target as HTMLInputElement
  const f = input.files?.[0]
  if (!f) return
  impFileName.value = f.name
  try {
    const grid = parseCsv(await f.text())
    const body = grid[0] && grid[0].join('').includes('部门') ? grid.slice(1) : grid
    const index = makeIndex()
    const out: ImpRow[] = []
    body.forEach((cells, i) => {
      const [nameRaw = '', parentRaw = '', headRaw = ''] = cells.map((c) => c.trim())
      const base = { idx: i + 1, name: nameRaw, parent: parentRaw, parentPath: '', head: headRaw, err: '' }
      if (!nameRaw) {
        out.push({ ...base, err: '缺部门名称' })
        return
      }
      if (nameRaw.length > 20) {
        out.push({ ...base, err: '名称超过 20 字' })
        return
      }
      const p = resolveParent(parentRaw, index)
      if (!p.ok) {
        out.push({ ...base, err: '上级部门不存在' })
        return
      }
      const kids = index.children.get(p.id) ?? new Set<string>()
      if (kids.has(nameRaw)) {
        out.push({ ...base, parent: p.path, err: '同级已有同名部门' })
        return
      }
      if (headRaw && contactNames.value.length && !contactNames.value.includes(headRaw)) {
        out.push({ ...base, parent: p.path, err: '负责人不在通讯录' })
        return
      }
      /* 通过的行先登记进索引，让后面的行能把它当上级 */
      kids.add(nameRaw)
      index.children.set(p.id, kids)
      const parentFull = normPath(p.path) || normPath(tree.value[0]?.name ?? '')
      const path = parentFull ? `${parentFull}/${nameRaw}` : nameRaw
      index.byPath.set(path, `tmp-${i}`)
      index.byName.set(nameRaw, [...(index.byName.get(nameRaw) ?? []), `tmp-${i}`])
      out.push({ ...base, parent: p.path ? p.path.replace(/\//g, ' / ') : '', parentPath: normPath(p.path), err: '' })
    })
    impRows.value = out
  } catch {
    toast('文件读不出来，确认是 CSV 吗', 'danger')
  } finally {
    input.value = ''
  }
}

async function doImp() {
  const good = impRows.value.filter((r) => !r.err)
  if (!good.length) {
    toast('没有可导入的行', 'danger')
    return
  }
  impBusy.value = true
  let added = 0
  let failed = 0
  let firstNew: { parentId: string; name: string } | null = null
  const touchedParents = new Set<string>()
  try {
    for (const r of good) {
      const index = makeIndex()
      const parentId = r.parentPath ? index.byPath.get(normPath(r.parentPath)) : tree.value[0]?.id
      if (!parentId) {
        failed++
        continue
      }
      try {
        tree.value = (await orgApi.create({ parentId, name: r.name, head: r.head })) as unknown as DeptNode[]
        if (!firstNew) firstNew = { parentId, name: r.name }
        touchedParents.add(parentId)
        added++
      } catch {
        failed++
      }
    }
    /* 导入完把新部门所在的父级都展开，结果立刻看得见 */
    touchedParents.forEach((id) => {
      if (!expanded.value.includes(id)) expanded.value.push(id)
    })
    const anchor = firstNew as { parentId: string; name: string } | null
    if (anchor) {
      const parent = allNodes.value.find((n) => n.id === anchor.parentId)
      const made = parent?.children?.find((c) => c.name === anchor.name)
      if (!expanded.value.includes(anchor.parentId)) expanded.value.push(anchor.parentId)
      if (made) selId.value = made.id
    }
    impOpen.value = false
    impRows.value = []
    impFileName.value = ''
    toast(
      failed ? `已导入 ${added} 个部门，${failed} 个没能建（上级或名称冲突）` : `已导入 ${added} 个部门`,
      failed ? 'warn' : 'success',
    )
  } catch (e) {
    toast((e as Error).message || '导入失败，稍后再试', 'danger')
  } finally {
    impBusy.value = false
  }
}

function downloadTpl() {
  exportCsv('部门导入模板.csv', ['部门名称', '上级部门', '负责人'], [
    ['智能硬件部', '技术中心', '郭启'],
    ['硬件测试组', '技术中心 / 智能硬件部', ''],
  ])
}
</script>

<style scoped>
.org {
  display: grid;
  grid-template-columns: 312px minmax(0, 1fr);
  gap: var(--sp-3);
  align-items: start;
}

/* ---------- 左：部门树 ---------- */
.tree {
  padding: var(--sp-3) 12px var(--sp-2);
  position: sticky;
  top: calc(var(--h-top) + var(--sp-3));
}

.tree__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 6px 10px;
}

.tree__head h3 {
  font-size: var(--fs-3);
  font-weight: 650;
  color: var(--t-1);
}

.tree__head span {
  font-size: var(--fs-1);
}

.tree__search {
  width: 100%;
  height: 32px;
  margin-bottom: 8px;
}

.tnodes {
  display: flex;
  flex-direction: column;
  gap: 1px;
  max-height: 560px;
  overflow-y: auto;
  padding-bottom: 4px;
}

.trow {
  display: flex;
  align-items: center;
  gap: 4px;
  height: 34px;
  border-radius: 8px;
  padding-right: 8px;
  cursor: pointer;
  color: var(--t-2);
  transition: background 0.16s, color 0.16s;
}

.trow:hover {
  background: var(--bg-soft);
}

.trow.is-on {
  background: var(--c-brand-50);
  color: var(--c-brand-600);
  font-weight: 600;
}

.trow.is-on .trow__c {
  color: var(--c-brand-600);
}

.caret {
  flex: none;
  width: 18px;
  height: 18px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  color: var(--t-3);
  transition: transform 0.18s;
}

.caret.is-open {
  transform: rotate(90deg);
}

.caret--ph {
  display: inline-block;
}

.trow__n {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.trow__c {
  flex: none;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.trow--empty {
  justify-content: center;
  font-size: var(--fs-2);
  color: var(--t-4);
  cursor: default;
}

.trow--empty:hover {
  background: none;
}

/* ---------- 右：部门主体 ---------- */
.main {
  padding: 0 0 var(--sp-2);
  min-width: 0;
}

.dhead {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-3) 0;
}

.path {
  display: flex;
  gap: 6px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.path i {
  margin-left: 6px;
  font-style: normal;
  color: var(--t-4);
}

.dhead h2 {
  margin-top: 6px;
  font-size: var(--fs-5);
  font-weight: 650;
  letter-spacing: -0.3px;
  color: var(--t-1);
}

.dmeta {
  margin-top: 6px;
  font-size: var(--fs-2);
  color: var(--t-3);
}

.dmeta b {
  color: var(--t-1);
  font-weight: 600;
}

.dmeta i {
  margin: 0 6px;
  font-style: normal;
  color: var(--t-4);
}

.dhead__act {
  display: flex;
  gap: 8px;
  flex: none;
}

.main__tabs {
  width: max-content;
  margin: var(--sp-3);
}

.mem {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.mem__txt b {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.mem__txt i {
  display: block;
  margin-top: 2px;
  font-size: var(--fs-1);
  font-style: normal;
  color: var(--t-4);
}

.lead {
  height: 18px;
  font-size: 11px;
}

.w-post { width: 138px; }
.w-phone { width: 128px; }
.w-at { width: 108px; }
.w-st { width: 88px; }
.w-act { width: 118px; }

tr {
  cursor: pointer;
}

.acts {
  flex-wrap: nowrap;
}

.linkbtn {
  white-space: nowrap;
}

/* ---------- 子部门 ---------- */
.subs {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-3) var(--sp-3);
}

.subcard {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding: 14px;
  text-align: left;
  border-radius: var(--r-2);
  border: 1px solid var(--bd-1);
  background: var(--xf-bg-card);
  cursor: pointer;
  transition: border-color 0.18s, box-shadow 0.18s, transform 0.18s;
}

.subcard:hover {
  border-color: var(--line-brand);
  box-shadow: var(--sd-2);
  transform: translateY(-1px);
}

.subcard__top {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.subcard__ic {
  display: inline-flex;
  width: 26px;
  height: 26px;
  border-radius: 7px;
  align-items: center;
  justify-content: center;
  background: var(--c-brand-50);
  flex: none;
}

.subcard__top b {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.subcard p {
  font-size: var(--fs-1);
  color: var(--t-3);
}

.empty--sub {
  grid-column: 1 / -1;
  padding: var(--sp-5) 0;
}

/* ---------- 抽屉 ---------- */
.mhero {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: var(--sp-3);
  border-radius: var(--r-3);
  background: var(--bg-soft);
  border: 1px solid var(--bd-2);
}

.mhero__txt b {
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.mhero__tags {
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

.post-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.field--sel {
  position: relative;
  flex: 1;
  padding: 0;
  display: flex;
  align-items: center;
}

.field--sel select {
  width: 100%;
  height: 34px;
  padding: 0 34px 0 12px;
  font-size: var(--fs-2);
  color: var(--t-1);
  background: none;
  border: 0;
  outline: none;
  appearance: none;
  cursor: pointer;
}

.field--sel svg {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
}

.rel {
  display: grid;
  grid-template-columns: 92px 1fr;
  gap: 1px;
  background: var(--bd-2);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  overflow: hidden;
}

.rel span {
  padding: 11px 14px;
  background: var(--xf-bg-card);
  font-size: var(--fs-2);
}

.rel span.rel__k {
  color: var(--t-3);
  background: var(--bg-brand-ghost);
}

.rel__v {
  color: var(--t-1);
}

/* ---------- 部门表单 ---------- */
.dfm {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.fm {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.fm__lb {
  font-size: var(--fs-1);
  font-weight: 600;
  color: var(--t-2);
}

.fm__err {
  font-size: var(--fs-1);
  color: var(--c-danger);
}

.form__tip {
  font-size: var(--fs-1);
  line-height: 1.7;
  color: var(--t-4);
}

.del {
  color: var(--c-danger);
}

/* 1024 下左侧部门树固定 312px，右侧成员表只剩 580px 左右；
   六个列全塞进去会把姓名、岗位、状态都压成单字换行。收起手机号和入职时间，
   保留成员、岗位、状态、操作，联系方式去成员详情里看。 */
@media (max-width: 1200px) {
  .table .w-phone,
  .table .w-at {
    display: none;
  }
}
</style>
