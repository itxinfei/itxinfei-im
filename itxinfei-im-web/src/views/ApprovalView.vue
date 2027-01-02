<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import DModal from '@/components/base/DModal.vue'
import { APPROVAL_ITEMS, APPROVAL_TYPE, TEMPLATES, type ApprovalItem } from '@/mock/approval'
import { USE_MOCK, approvalApi } from '@/api'

type Scope = 'pending' | 'mine' | 'done'

const scope = ref<Scope>('pending')
const keyword = ref('')
/** 审批列表：真实模式初值为空，接口回来再填充；只有演示模式才用本地种子 */
const items = ref<ApprovalItem[]>(USE_MOCK ? [...APPROVAL_ITEMS] : [])
const approvalsLoading = ref(false)
const approvalsError = ref('')

const SCOPES: { key: Scope; label: string; icon: 'checkCircle' | 'edit' | 'check' }[] = [
  { key: 'pending', label: '待我审批', icon: 'checkCircle' },
  { key: 'mine', label: '我发起的', icon: 'edit' },
  { key: 'done', label: '已处理', icon: 'check' },
]

const pendingCount = computed(() => items.value.filter((i) => i.status === 'pending' && !i.mine).length)

const visible = computed<ApprovalItem[]>(() => {
  let list = items.value
  if (scope.value === 'pending') list = list.filter((i) => i.status === 'pending' && !i.mine)
  else if (scope.value === 'mine') list = list.filter((i) => (USE_MOCK ? i.applicant === '张三' : i.mine))
  else list = list.filter((i) => i.status !== 'pending')

  const k = keyword.value.trim().toLowerCase()
  if (k) list = list.filter((i) => i.title.toLowerCase().includes(k) || i.applicant.toLowerCase().includes(k))
  return list
})

const scopeLabel = computed(() => SCOPES.find((s) => s.key === scope.value)?.label ?? '审批')

/** 左栏底部统计：mock 用固定文案，真实模式按当前数据算，避免假数字 */
const footSummary = computed(() => {
  if (USE_MOCK) return '本月已处理 12 条 · 平均耗时 3.2 小时'
  const waiting = items.value.filter((i) => i.status === 'pending' && !i.mine).length
  const mine = items.value.filter((i) => i.mine).length
  const done = items.value.filter((i) => i.status !== 'pending').length
  return `待我审批 ${waiting} 条 · 我发起 ${mine} 条 · 已处理 ${done} 条`
})

const active = ref<ApprovalItem | null>(null)

function open(item: ApprovalItem) {
  active.value = item
}

/** 同意 / 拒绝：真实模式先提交后端，再就地改状态并关掉详情，列表随之刷新 */
async function decide(result: 'approved' | 'rejected') {
  const target = active.value
  if (!target) return

  if (!USE_MOCK) {
    try {
      if (result === 'approved') await approvalApi.approve(target.id)
      else await approvalApi.reject(target.id)
    } catch {
      return
    }
    target.status = result
    target.flow = [
      ...target.flow,
      {
        name: '我',
        role: '审批人',
        action: result === 'approved' ? '同意' : '拒绝',
        time: '刚刚',
        state: 'done' as const,
      },
    ]
    active.value = null
    return
  }

  target.status = result
  target.flow = target.flow.map((n, i) => {
    if (i === 1) return { ...n, action: result === 'approved' ? '同意' : '拒绝', time: '刚刚', state: 'done' as const }
    if (i === 2) return { ...n, action: result === 'approved' ? '待审批' : '流程终止', time: '—', state: 'wait' as const }
    return n
  })
  active.value = null
}

/* 真实后端模式：拉待办 / 我发起 / 已处理。失败保持空态 + 提示，不回落演示数据 */
async function loadPage(): Promise<void> {
  if (USE_MOCK) return
  approvalsLoading.value = true
  approvalsError.value = ''
  try {
    items.value = await approvalApi.list()
  } catch {
    items.value = []
    approvalsError.value = '审批列表加载失败'
  } finally {
    approvalsLoading.value = false
  }
}

onMounted(loadPage)

/* 新建审批 */
const createOpen = ref(false)
const form = ref({ type: 'leave', reason: '' })

async function submitCreate() {
  const reason = form.value.reason.trim()
  if (!reason) return
  const meta = APPROVAL_TYPE[form.value.type as ApprovalItem['type']]
  const title = `${meta.label}申请 · ${reason.slice(0, 12)}`

  if (!USE_MOCK) {
    try {
      await approvalApi.create({ title, type: form.value.type, params: { 申请类型: meta.label, 申请事由: reason } })
      items.value = await approvalApi.list()
    } catch {
      return
    }
    createOpen.value = false
    scope.value = 'mine'
    return
  }

  items.value.unshift({
    id: `local-ap-${items.value.length + 10}`,
    type: form.value.type as ApprovalItem['type'],
    title,
    applicant: '张三',
    dept: '产品设计部',
    submittedAt: '刚刚',
    status: 'pending',
    mine: true,
    fields: [
      { label: '申请类型', value: meta.label },
      { label: '申请事由', value: reason },
    ],
    flow: [
      { name: '张三', role: '发起人', action: '提交申请', time: '刚刚', state: 'done' },
      { name: '徐静', role: '部门负责人', action: '审批中', time: '待处理', state: 'current' },
    ],
  })
  createOpen.value = false
  scope.value = 'mine'
}

function statusText(s: ApprovalItem['status']) {
  return s === 'pending' ? '待处理' : s === 'approved' ? '已通过' : '已拒绝'
}

/* 金额/预算只是明细字段之一，列表里只展示一行「标签 + 值」，
   宽窗靠右对齐，窄窗掉到标题下方（见 .ap-amount 的响应式规则）。 */
function amountText(i: ApprovalItem) {
  const f = i.fields.find((x) => x.label === '金额' || x.label === '预算')
  return f ? `${f.label} ${f.value}` : ''
}
</script>

<template>
  <div class="approval">
    <aside class="l2-panel">
      <div class="l2-head">
        <h2>审批</h2>
        <button class="new-btn" type="button" aria-label="发起审批" @click="createOpen = true">
          <DIcon name="plus" :size="16" />
        </button>
      </div>

      <div class="search">
        <DIcon name="search" :size="14" />
        <input v-model="keyword" type="text" placeholder="搜索审批标题、申请人" aria-label="搜索审批" />
      </div>

      <div class="tree">
        <button
          v-for="s in SCOPES"
          :key="s.key"
          class="scope-row"
          :class="{ active: scope === s.key }"
          type="button"
          @click="scope = s.key"
        >
          <DIcon :name="s.icon" :size="15" />
          <span class="scope-label">{{ s.label }}</span>
          <span v-if="s.key === 'pending'" class="scope-count">{{ pendingCount }}</span>
        </button>

        <div class="group-title">发起审批</div>
        <div class="tpl-grid">
          <button
            v-for="t in TEMPLATES"
            :key="t.key"
            class="tpl-item"
            type="button"
            @click="form.type = t.key; form.reason = ''; createOpen = true"
          >
            <span class="tpl-icon"><DIcon :name="t.icon" :size="16" /></span>
            <span>{{ t.label }}</span>
          </button>
        </div>
      </div>

      <div class="l2-foot">{{ footSummary }}</div>
    </aside>

    <main class="l3">
      <header class="view-head">
        <div class="head-main">
          <h1>{{ scopeLabel }}</h1>
          <span class="head-sub">{{ visible.length }} 条</span>
        </div>
        <div class="head-actions">
          <DButton variant="primary" size="sm" @click="createOpen = true">
            <DIcon name="plus" :size="14" />
            发起审批
          </DButton>
        </div>
      </header>

      <div class="list-scroll">
        <div
          v-for="i in visible"
          :key="i.id"
          class="ap-row"
          role="button"
          tabindex="0"
          @click="open(i)"
          @keydown.enter="open(i)"
        >
          <span class="type-icon" :class="`tone-${APPROVAL_TYPE[i.type].tone}`">
            <DIcon :name="i.type === 'leave' ? 'clock' : i.type === 'expense' ? 'file' : i.type === 'travel' ? 'briefcase' : 'grid'" :size="16" />
          </span>

          <span class="ap-main">
            <span class="ap-title">
              <span class="ap-title-text">{{ i.title }}</span>
              <span v-if="i.urgent" class="urgent">加急</span>
            </span>
            <span class="ap-meta">{{ i.applicant }}<span v-if="i.dept"> · {{ i.dept }}</span> · {{ i.submittedAt }}</span>
          </span>

          <span v-if="amountText(i)" class="ap-amount">{{ amountText(i) }}</span>

          <span class="status-chip" :class="`st-${i.status}`">{{ statusText(i.status) }}</span>

          <span class="ap-actions">
            <template v-if="i.status === 'pending'">
              <DButton class="ap-view" size="sm" variant="secondary" @click.stop="active = i">查看</DButton>
              <DButton size="sm" variant="primary" @click.stop="active = i">审批</DButton>
            </template>
            <DButton v-else size="sm" variant="text" @click.stop="open(i)">详情</DButton>
          </span>
        </div>

        <p v-if="approvalsLoading" class="list-empty">正在加载审批…</p>
        <p v-else-if="approvalsError" class="list-empty">{{ approvalsError }}</p>
        <div v-else-if="!visible.length" class="empty">
          <div class="empty-icon"><DIcon name="checkCircle" :size="28" /></div>
          <p>没有待处理的审批，先歇会儿</p>
        </div>
      </div>
    </main>

    <!-- 详情：选中才占位，避免空态白占 340px -->
    <aside v-if="active" class="detail">
      <template v-if="active">
        <div class="detail-head">
          <span class="type-icon lg" :class="`tone-${APPROVAL_TYPE[active.type].tone}`">
            <DIcon :name="active.type === 'leave' ? 'clock' : active.type === 'expense' ? 'file' : active.type === 'travel' ? 'briefcase' : 'grid'" :size="20" />
          </span>
          <div class="dh-main">
            <h2>{{ active.title }}</h2>
            <p>{{ APPROVAL_TYPE[active.type].label }} · {{ active.submittedAt }}</p>
          </div>
          <button class="icon-close" type="button" aria-label="关闭详情" @click="active = null">
            <DIcon name="close" :size="14" />
          </button>
        </div>

        <div class="detail-body">
          <div class="applicant">
            <DAvatar :name="active.applicant" size="md" />
            <div>
              <div class="ap-name">{{ active.applicant }}</div>
              <div v-if="active.dept" class="ap-dept">{{ active.dept }}</div>
            </div>
          </div>

          <dl v-if="active.fields.length" class="fields">
            <div v-for="f in active.fields" :key="f.label" class="field">
              <dt>{{ f.label }}</dt>
              <dd>{{ f.value }}</dd>
            </div>
          </dl>
          <div v-else class="fields-empty">该审批未填写表单明细</div>

          <div class="flow-title">审批流程</div>
          <ol class="flow">
            <li v-for="n in active.flow" :key="n.name + n.action" class="flow-node" :class="`ns-${n.state}`">
              <span class="node-dot" />
              <div class="node-main">
                <div class="node-head">
                  <span class="node-name">{{ n.name }}</span>
                  <span class="node-role">{{ n.role }}</span>
                  <span class="node-time">{{ n.time }}</span>
                </div>
                <div class="node-action">{{ n.action }}</div>
              </div>
            </li>
          </ol>
        </div>

        <div v-if="active.status === 'pending'" class="detail-foot">
          <DButton variant="secondary" block @click="decide('rejected')">拒绝</DButton>
          <DButton variant="primary" block @click="decide('approved')">同意</DButton>
        </div>
        <div v-else class="detail-foot">
          <DButton variant="text" block @click="active = null">关闭</DButton>
        </div>
      </template>

      <div v-else class="detail-empty">
        <div class="empty-icon"><DIcon name="checkCircle" :size="28" /></div>
        <p>选择一条审批查看详情</p>
      </div>
    </aside>

    <!-- 窄窗抽屉的遮罩；桌面端详情占列，遮罩不显示 -->
    <div v-if="active" class="detail-scrim" @click="active = null" />

    <!-- 发起审批 -->
    <DModal v-model="createOpen" title="发起审批" :width="480">
      <div class="form">
        <label class="field">
          <span class="label">审批类型</span>
          <select v-model="form.type" class="input">
            <option v-for="t in TEMPLATES" :key="t.key" :value="t.key">{{ t.label }}</option>
          </select>
        </label>
        <label class="field">
          <span class="label">申请事由</span>
          <textarea v-model="form.reason" class="input area" rows="4" placeholder="说明申请原因、时间范围等关键信息" />
        </label>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="createOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!form.reason.trim()" @click="submitCreate">提交审批</DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.approval {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100%;
  overflow: hidden;
  background: var(--dt-bg-body);
}

/* ---------- L2 ---------- */
.l2-panel {
  width: var(--dt-panel-w);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-panel);
  border-right: 1px solid var(--dt-border-light);
}

.l2-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--dt-space-4) var(--dt-space-4) var(--dt-space-2);
}

.l2-head h2 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.new-btn {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-md);
  color: var(--dt-brand);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
}

.new-btn:hover {
  border-color: var(--dt-brand);
  background: var(--dt-brand-light);
}

.search {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h);
  margin: 0 var(--dt-space-3) var(--dt-space-3);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.search:focus-within {
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-xs);
}

.tree {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--dt-space-2);
}

.scope-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  height: 36px;
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  text-align: left;
}

.scope-row svg {
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.scope-row:hover {
  background: var(--dt-bg-hover);
}

.scope-row.active {
  background: var(--dt-bg-active);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.scope-row.active svg {
  color: var(--dt-brand);
}

.scope-label {
  flex: 1;
}

.scope-count {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-danger);
  color: var(--dt-text-inverse);
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.group-title {
  padding: var(--dt-space-3) var(--dt-space-2) var(--dt-space-1);
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.tpl-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-2);
  padding: 0 var(--dt-space-1);
}

.tpl-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: 40px;
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
  text-align: left;
}

.tpl-item:hover {
  border-color: var(--dt-brand);
  color: var(--dt-brand);
}

.tpl-icon {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.l2-foot {
  flex-shrink: 0;
  padding: var(--dt-space-3) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
  font-size: 11px;
  color: var(--dt-text-secondary);
  line-height: var(--dt-lh-normal);
}

/* ---------- L3 ---------- */
.l3 {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
  padding: 0 var(--dt-space-5);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-main {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
}

.head-main h1 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.head-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}
.list-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--dt-space-5);
}

.ap-row {
  display: grid;
  /* 下限合计 370px + 间距 48px，1400 以下由媒体查询再收紧，
     最窄档改成两列两行（见文件末尾 @media）。 */
  grid-template-columns: 36px minmax(0, 1fr) 160px 60px 112px;
  align-items: center;
  gap: var(--dt-space-3);
  width: 100%;
  min-height: 68px;
  padding: var(--dt-space-3) var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-bottom: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  cursor: pointer;
}

.ap-row:hover {
  background: var(--dt-bg-hover);
}

.type-icon {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: var(--dt-radius-lg);
}

.type-icon.lg {
  width: 44px;
  height: 44px;
  border-radius: var(--dt-radius-xl);
}

.ap-main {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.ap-title {
  display: flex;
  align-items: center;
  gap: var(--dt-space-1);
  min-width: 0;
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

/* 标题文本单独成项，否则 flex 子项 min-width:auto 会顶住「加急」徽标不收缩 */
.ap-title-text {
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.urgent {
  flex-shrink: 0;
  padding: 0 var(--dt-space-1);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-danger-light);
  color: var(--dt-danger);
  font-size: 10px;
  font-weight: var(--dt-fw-regular);
}

.ap-meta {
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.ap-amount {
  min-width: 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  font-variant-numeric: tabular-nums;
  text-align: right;
  padding-right: var(--dt-space-2);
  line-height: var(--dt-lh-tight);
  /* 与标题同一口径：单行省略；换行会折断出「宿）」这类孤字悬挂 */
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.status-chip {
  justify-self: start;
  padding: 2px 8px;
  border-radius: var(--dt-radius-full);
  font-size: 11px;
}

.st-pending {
  background: var(--dt-warning-light);
  color: var(--dt-warning);
}
.st-approved {
  background: var(--dt-success-light);
  color: var(--dt-success);
}
.st-rejected {
  background: var(--dt-danger-light);
  color: var(--dt-danger);
}

.ap-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--dt-space-2);
}

/* 只打到子组件根节点，Vue scoped 本来就命中，不需要 :deep 穿透 */
.ap-actions .d-button {
  justify-content: center;
  min-width: 56px;
}

.empty {
  padding: var(--dt-space-8) 0;
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

/* 加载 / 错误提示：真实模式拉接口期间占位，不显示演示数据 */
.list-empty {
  margin: 0;
  padding: var(--dt-space-5) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  text-align: center;
}

.empty-icon {
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  margin: 0 auto var(--dt-space-3);
  border-radius: var(--dt-radius-2xl);
  background: var(--dt-bg-panel);
  color: var(--dt-text-tertiary);
}

/* ---------- 详情 ---------- */
.detail-scrim {
  display: none;
}

.detail {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-left: 1px solid var(--dt-border-light);
}

.detail-head {
  display: flex;
  gap: var(--dt-space-3);
  padding: var(--dt-space-4) var(--dt-space-4) var(--dt-space-3);
  border-bottom: 1px solid var(--dt-border-light);
}

.dh-main {
  flex: 1;
  min-width: 0;
}

.dh-main h2 {
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
  line-height: var(--dt-lh-tight);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dh-main p {
  margin-top: 3px;
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.icon-close {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.icon-close:hover {
  background: var(--dt-bg-hover);
}

.detail-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-4);
}

.applicant {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding-bottom: var(--dt-space-3);
}

.ap-name {
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

.ap-dept {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.fields {
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
}

.fields-empty {
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  text-align: center;
}

.field {
  display: flex;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2) 0;
  font-size: var(--dt-fs-xs);
  border-bottom: 1px dashed var(--dt-border-light);
}

.field:last-child {
  border-bottom: none;
}

.field dt {
  width: 64px;
  flex-shrink: 0;
  color: var(--dt-text-secondary);
}

.field dd {
  margin: 0;
  flex: 1;
  color: var(--dt-text-primary);
  word-break: break-word;
}

.flow-title {
  margin: var(--dt-space-4) 0 var(--dt-space-2);
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.flow {
  position: relative;
  padding-left: var(--dt-space-4);
}

.flow::before {
  content: '';
  position: absolute;
  left: 5px;
  top: 6px;
  bottom: 10px;
  width: 1px;
  background: var(--dt-border);
}

.flow-node {
  position: relative;
  padding-bottom: var(--dt-space-3);
}

.node-dot {
  position: absolute;
  left: calc(var(--dt-space-4) * -1 + 1px);
  top: 4px;
  width: 9px;
  height: 9px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border);
  border: 2px solid var(--dt-bg-card);
  box-sizing: content-box;
}

.ns-done .node-dot {
  background: var(--dt-success);
}
.ns-current .node-dot {
  background: var(--dt-brand);
  box-shadow: 0 0 0 3px var(--dt-brand-glow);
}
.ns-wait .node-dot {
  background: var(--dt-text-tertiary);
}

.node-head {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
}

.node-name {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-medium);
}

.node-role {
  font-size: 10px;
  color: var(--dt-text-secondary);
}

.node-time {
  margin-left: auto;
  font-size: 10px;
  color: var(--dt-text-tertiary);
  font-variant-numeric: tabular-nums;
}

.node-action {
  margin-top: 2px;
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.detail-foot {
  display: flex;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.detail-foot > * {
  flex: 1;
}

.detail-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--dt-space-2);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
}

/* ---------- 表单 ---------- */
.form {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

.form .field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form .label {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.input {
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  border: 1px solid var(--dt-border);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-base);
  outline: none;
}

.input:focus {
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.input.area {
  height: auto;
  padding: var(--dt-space-2) var(--dt-space-3);
  resize: vertical;
  line-height: var(--dt-lh-normal);
}

/* ---------- 色调 ---------- */
.tone-brand {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}
.tone-success {
  background: var(--dt-success-light);
  color: var(--dt-success);
}
.tone-warning {
  background: var(--dt-warning-light);
  color: var(--dt-warning);
}
.tone-purple {
  background: var(--dt-purple-light);
  color: var(--dt-purple);
}

/* 1400 以下详情占第三列时，主区变窄；先收紧金额和操作列，
   保留「查看 / 审批」，避免 1280/1366 打开详情后按钮被裁掉。 */
@media (max-width: 1400px) {
  .ap-row {
    grid-template-columns: 36px minmax(0, 1fr) 148px 56px 92px;
    gap: var(--dt-space-2);
  }

  .ap-actions .d-button {
    min-width: 0;
    padding-inline: var(--dt-space-2);
  }
}

/* 窄窗：详情不再占第三列，改成右侧抽屉盖在列表上，否则点「审批」只会
   设置 active 却看不到任何东西。遮罩可点击关闭，抽屉里仍保留同意/拒绝。
   1181–1279 若改回静态第三列，列表主区只剩 477–575px，标题和金额会被压扁；
   1280 起才切回静态详情。 */
@media (max-width: 1279px) {
  .approval {
    position: relative;
  }

  .detail-scrim {
    display: block;
    position: absolute;
    inset: 0;
    z-index: 2;
    background: var(--dt-bg-mask);
  }

  .detail {
    display: flex;
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    z-index: 3;
    width: 340px;
    max-width: 92%;
    box-shadow: var(--xf-shadow-3);
  }
}

/* 窄窗（Electron 最小 720）：左栏 260 + 列表内边距后主区只剩约 340px，
   五行网格会把标题压成 3px 竖排。改成两列两行：图标跨两行，中列放标题/申请人，
   金额落到中列第二行，右列上状态、下操作；隐藏的「查看」与整行点击重复。 */
@media (max-width: 1020px) {
  .ap-row {
    grid-template-columns: 32px minmax(0, 1fr) auto;
    grid-template-rows: auto auto;
    gap: var(--dt-space-1) var(--dt-space-2);
  }

  .ap-row .type-icon {
    grid-column: 1;
    grid-row: 1 / span 2;
    width: 32px;
    height: 32px;
  }

  .ap-main {
    grid-column: 2;
    grid-row: 1;
  }

  .ap-amount {
    grid-column: 2;
    grid-row: 2;
    justify-self: stretch;
    min-width: 0;
    padding-right: 0;
    text-align: left;
    font-size: var(--dt-fs-xs);
  }

  .status-chip {
    grid-column: 3;
    grid-row: 1;
  }

  .ap-actions {
    grid-column: 3;
    grid-row: 2;
    flex-direction: column;
    align-items: stretch;
    gap: var(--dt-space-1);
  }

  .ap-actions .ap-view {
    display: none;
  }

  .ap-actions .d-button {
    width: 100%;
  }
}
</style>
