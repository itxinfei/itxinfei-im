<template>
  <div class="wrap">
    <header class="pg-head">
      <div>
        <h1>组织架构</h1>
      </div>
      <div class="pg-head__act">
        <button class="btn btn--ghost" @click="toast('已打开批量导入向导', 'info')"><XIcon name="upload" :size="15" /> 批量导入</button>
        <button class="btn btn--primary" @click="toast('已打开新建部门表单', 'info')"><XIcon name="plus" :size="15" /> 新建部门</button>
      </div>
    </header>

    <section class="stats">
      <div v-for="s in orgStats" :key="s.label" class="mini" :class="`is-${s.tone}`">
        <span class="mini__ic"><XIcon :name="s.icon" :size="16" color="#fff" /></span>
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
          <span class="muted">42 个部门</span>
        </div>
        <label class="search tree__search">
          <XIcon name="search" :size="15" color="var(--t-4)" />
          <input v-model="tkw" placeholder="搜索部门" />
        </label>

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
          <li v-if="!flat.length" class="trow trow--empty">没有匹配的部门</li>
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
            <button class="btn btn--sm btn--ghost" @click="toast('已打开部门设置', 'info')"><XIcon name="sliders" :size="14" /> 部门设置</button>
            <button class="btn btn--sm btn--primary" @click="toast('已打开新建子部门表单', 'info')"><XIcon name="plus" :size="14" /> 子部门</button>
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

        <table v-if="tab === 'members'" class="table">
          <thead>
            <tr>
              <th>成员</th>
              <th class="w-post">岗位</th>
              <th class="w-phone">手机号</th>
              <SortTh cls="w-at" label="入职时间" k="at" :sort-key="sortKey" :sort-dir="sortDir" @sort="sortBy('at')" />
              <th class="w-st">状态</th>
              <th class="w-act">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="m in sortedMem" :key="m.id" @click="openMem(m)">
              <td>
                <div class="mem">
                  <XAvatar :name="m.name" :size="30" :seed="m.id" />
                  <div class="mem__txt">
                    <b>{{ m.name }}<span v-if="m.name === sel.head" class="tag tag--brand lead">主管</span></b>
                    <i class="mono">{{ m.id }}</i>
                  </div>
                </div>
              </td>
              <td class="muted">{{ m.post }}</td>
              <td class="mono muted">{{ m.phone }}</td>
              <td class="mono muted">{{ m.at }}</td>
              <td><span class="status" :class="`is-${m.state === '在职' ? 'success' : 'warn'}`"><i />{{ m.state }}</span></td>
              <td>
                <div class="acts">
                  <button class="linkbtn" @click.stop="openMem(m)">详情</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>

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

        <footer class="pager">
          <span class="muted">
            {{ tab === 'members'
              ? `共 ${totalMem} 位直属成员`
              : `共 ${sel.children ? sel.children.length : 0} 个下级部门` }}
          </span>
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
            <label class="field field--sel">
              <select v-model="draftPost">
                <option v-for="p in orgPosts" :key="p" :value="p">{{ p }}</option>
              </select>
              <XIcon name="chevronDown" :size="14" color="var(--t-3)" />
            </label>
            <button class="btn btn--sm btn--primary" :disabled="draftPost === curMem.post" @click="savePost">保存岗位</button>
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
        <button class="btn btn--ghost" @click="toast('已打开成员档案', 'info')"><XIcon name="file" :size="14" /> 查看档案</button>
        <span class="grow" />
        <button
          class="btn"
          :class="curMem?.name === sel.head ? 'btn--ghost' : 'btn--primary'"
          :disabled="curMem?.name === sel.head"
          @click="setHead"
        >
          <XIcon name="shield" :size="14" /> {{ curMem?.name === sel.head ? '当前主管' : '设为主管' }}
        </button>
      </template>
    </XDrawer>
  </div>
</template>

<script setup lang="ts">
import { useFilterQuery } from '@/composables/useFilterQuery'
import { useTable } from '@/composables/useTable'
import SortTh from '@/components/SortTh.vue'
import { computed, onMounted, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XDrawer from '@/components/XDrawer.vue'
import { toast } from '@/components/toast'
import { deptTree, orgStats, orgPosts, type DeptNode } from '@/mock'
import { orgApi } from '@/api'

/** 深拷贝，页面内改负责人 / 岗位不影响 mock 源数据 */
const tree = ref<DeptNode[]>(JSON.parse(JSON.stringify(deptTree)))

onMounted(async () => {
  try {
    tree.value = (await orgApi.tree()) as unknown as DeptNode[]
  } catch {
    /* 接口失败时保留本地树，错误提示由 http 层给出 */
  }
})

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

/* ---------- 成员：按部门稳定派生 ---------- */
interface Mem {
  id: string
  name: string
  post: string
  phone: string
  at: string
  state: string
}

const NAMES = ['李雯', '何雨', '王琳', '孙皓', '赵敏', '林深', '郭启', '周扬', '陈曦', '郑霖', '夏野', '苏禾', '程亦', '唐棠']
/** 部门名关键词 → 岗位序列（越靠前越先命中；门店放在运营前面，避免被「运营」抢走） */
const POSTS: Record<string, string[]> = {
  架构: ['技术专家', '架构师', '资深工程师'],
  平台: ['工程师', '高级工程师', '技术专家', 'IM 后端工程师'],
  移动: ['工程师', '高级工程师', 'Flutter 工程师'],
  质量: ['测试工程师', '自动化工程师', '质量主管'],
  运维: ['运维工程师', 'SRE', '值班主管'],
  技术: ['高级工程师', '工程师', '资深工程师', '技术专家'],
  产品: ['产品经理', '高级产品经理', '产品专家'],
  设计: ['设计师', '高级设计师', '交互设计师'],
  用研: ['用户研究员', '体验分析师'],
  门店: ['门店运营', '区域主管', '督导'],
  客服: ['客服专员', '客服主管'],
  内容: ['内容运营', '编辑'],
  实施: ['实施顾问', '实施主管'],
  培训: ['培训讲师', '培训主管'],
  人力: ['HRBP', '招聘专员', '行政专员'],
  财务: ['会计', '财务主管'],
  法务: ['法务专员', '合规经理'],
  运营: ['运营专员', '高级运营', '数据运营'],
}
const postsOf = (dept: DeptNode) => {
  const key = Object.keys(POSTS).find((k) => dept.name.includes(k))
  return key ? POSTS[key] : ['专员']
}

const fnv = (s: string) => {
  let h = 0x811c9dc5
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i)
    h = Math.imul(h, 0x01000193)
  }
  return Math.abs(h)
}

const members = ref<Mem[]>([])

/** 成员表不分页，只接排序 */
const { sorted: sortedMem, total: totalMem, sortKey, sortDir, sortBy } = useTable(members, {
  paging: false,
  sorters: { at: (m) => m.at },
})

function build(dept: DeptNode) {
  const h = fnv(dept.id)
  const total = Math.min(12, Math.max(5, Math.round(dept.staff / 14)))
  const pool = NAMES.filter((n) => n !== dept.head)
  const list: Mem[] = [
    {
      id: `XF${1000 + (h % 8000)}`,
      name: dept.head,
      post: '部门负责人',
      phone: `139****${String(1000 + (h % 9000)).slice(-4)}`,
      at: '2021-04-12',
      state: '在职',
    },
  ]
  for (let i = 1; i < total; i++) {
    const name = pool[(h + i * 3) % pool.length]
    const posts = postsOf(dept)
    list.push({
      id: `XF${1000 + ((h + i * 137) % 8000)}`,
      name,
      post: posts[(i - 1) % posts.length],
      phone: `138****${String(1000 + ((h + i * 41) % 9000)).slice(-4)}`,
      at: `202${(h + i) % 4}-0${1 + ((h + i) % 9)}-1${(h + i) % 9}`,
      state: i === total - 1 ? '试用' : '在职',
    })
  }
  // 去重（姓名池小于需要人数时）
  const uniq = new Map<string, Mem>()
  list.forEach((m) => uniq.set(m.name, m))
  return [...uniq.values()]
}

watch(
  () => sel.value.id,
  () => {
    members.value = build(sel.value)
    tab.value = 'members'
  },
  { immediate: true }
)

const drawer = ref(false)
const curMem = ref<Mem | null>(null)
const draftPost = ref('')

function openMem(m: Mem) {
  curMem.value = m
  draftPost.value = m.post
  drawer.value = true
}

function savePost() {
  if (!curMem.value) return
  curMem.value.post = draftPost.value
  toast(`${curMem.value.name} 的岗位已更新为「${draftPost.value}」`, 'success')
}

function setHead() {
  if (!curMem.value) return
  const old = sel.value.head
  if (old === curMem.value.name) return
  const oldMem = members.value.find((m) => m.name === old)
  if (oldMem) oldMem.post = postsOf(sel.value)[0]
  sel.value.head = curMem.value.name
  curMem.value.post = '部门负责人'
  draftPost.value = '部门负责人'
  toast(`${curMem.value.name} 已设为「${sel.value.name}」负责人，原负责人 ${old} 卸任`, 'success')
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
  background: #fff;
  cursor: pointer;
  transition: border-color 0.18s, box-shadow 0.18s, transform 0.18s;
}

.subcard:hover {
  border-color: #cfe1ff;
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
}

.field--sel select {
  width: 100%;
  height: 100%;
  padding: 0 34px 0 12px;
  font-size: var(--fs-2);
  color: var(--t-1);
  background: none;
  appearance: none;
  cursor: pointer;
}

.field--sel svg {
  position: absolute;
  right: 12px;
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
  background: #fff;
  font-size: var(--fs-2);
}

.rel__k {
  color: var(--t-3);
  background: #fbfcfd !important;
}

.rel__v {
  color: var(--t-1);
}
</style>
