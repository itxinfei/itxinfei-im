<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import DModal from '@/components/base/DModal.vue'
import { DOCS, DOC_TYPE, PERSON_SPACES, STORAGE, TEAM_SPACES, type DocItem } from '@/mock/docs'
import { USE_MOCK, docsApi } from '@/api'
import type { RawDocument } from '@/api/types'

const kind = ref('recent')
const keyword = ref('')
const mode = ref<'grid' | 'list'>('grid')

/**
 * 文档列表：真实模式初值为空，接口回来再填充；
 * 只有演示模式才用本地常量当首屏数据。
 */
const docs = ref<DocItem[]>(USE_MOCK ? [...DOCS] : [])
const docsLoading = ref(false)
const docsError = ref('')

/** 收藏状态本地维护：星标可直接点掉。真实模式由接口结果重建 */
const starred = ref<Record<string, boolean>>(
  Object.fromEntries((USE_MOCK ? DOCS : []).filter((d) => d.starred).map((d) => [d.id, true])),
)

const PERSON_LABEL: Record<string, string> = Object.fromEntries(PERSON_SPACES.map((s) => [s.key, s.label]))
const TEAM_LABEL: Record<string, string> = Object.fromEntries(TEAM_SPACES.map((s) => [s.key, s.label]))

const activeLabel = computed(() => PERSON_LABEL[kind.value] ?? TEAM_LABEL[kind.value] ?? '云文档')

const items = computed<DocItem[]>(() => {
  let list = docs.value.slice()
  if (kind.value === 'star') list = list.filter((d) => starred.value[d.id])
  else if (kind.value === 'mine') list = list.filter((d) => (USE_MOCK ? d.owner === '张三' : d.mine))
  else if (kind.value === 'shared') list = list.filter((d) => d.shared)
  else if (kind.value === 'team-product') list = list.filter((d) => d.space === '产品设计部')
  else if (kind.value === 'team-tech') list = list.filter((d) => d.space === '技术研发部')
  else if (kind.value === 'team-all') list = list.filter((d) => d.space === '全员共享')

  const k = keyword.value.trim().toLowerCase()
  if (k) list = list.filter((d) => d.name.toLowerCase().includes(k) || d.owner.toLowerCase().includes(k))
  return list
})

function toggleStar(id: string) {
  starred.value[id] = !starred.value[id]
  if (!USE_MOCK) docsApi.star(id, starred.value[id]).catch(() => undefined)
}

/** 真实后端模式：拉文档列表，重建收藏状态。失败保持空态 + 提示，不回落演示数据 */
async function loadPage(): Promise<void> {
  if (USE_MOCK) return
  docsLoading.value = true
  docsError.value = ''
  try {
    const list = await docsApi.page()
    docs.value = list
    starred.value = Object.fromEntries(list.filter((d) => d.starred).map((d) => [d.id, true]))
  } catch {
    docs.value = []
    starred.value = {}
    docsError.value = '文档列表加载失败'
  } finally {
    docsLoading.value = false
  }
}

onMounted(loadPage)

/** 左栏计数：真实模式按实际数据统计，避免「最近/我的/共享/团队」全是同一个数 */
const spaceCounts = computed<Record<string, number>>(() => {
  if (USE_MOCK) return Object.fromEntries(PERSON_SPACES.map((s) => [s.key, s.count]))
  const all = docs.value
  return {
    recent: all.length,
    star: all.filter((d) => starred.value[d.id]).length,
    mine: all.filter((d) => d.mine).length,
    shared: all.filter((d) => d.shared).length,
  }
})
/** 团队空间计数：后端无空间字段，真实模式只留「全员共享」，避免两个恒为 0 的空节点 */
const teamSpaces = computed(() => (USE_MOCK ? TEAM_SPACES : TEAM_SPACES.filter((t) => t.key === 'team-all')))
const teamCounts = computed<Record<string, number>>(() => {
  if (USE_MOCK) return Object.fromEntries(TEAM_SPACES.map((t) => [t.key, t.count]))
  return {
    'team-product': docs.value.filter((d) => d.space === '产品设计部').length,
    'team-tech': docs.value.filter((d) => d.space === '技术研发部').length,
    'team-all': docs.value.filter((d) => d.space === '全员共享').length,
  }
})

const preview = ref<DocItem | null>(null)

/* ---------- 文档正文：打开即拉详情，doc 类型可编辑保存 ---------- */
const detail = ref<RawDocument | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const editTitle = ref('')
const editContent = ref('')
const savedTitle = ref('')
const savedContent = ref('')
const saving = ref(false)
const saveMessage = ref('')

const editable = computed(() => preview.value?.type === 'doc')
const dirty = computed(() => editTitle.value !== savedTitle.value || editContent.value !== savedContent.value)

async function openDoc(d: DocItem): Promise<void> {
  preview.value = d
  detail.value = null
  detailError.value = ''
  saveMessage.value = ''
  editTitle.value = d.name
  editContent.value = ''
  if (!editable.value) return
  detailLoading.value = true
  try {
    const raw = await docsApi.detail(d.id)
    if (!raw) throw new Error('文档不存在或已被删除')
    detail.value = raw
    editTitle.value = raw.title || d.name
    editContent.value = raw.content || ''
    savedTitle.value = editTitle.value
    savedContent.value = editContent.value
  } catch (e) {
    detailError.value = e instanceof Error ? e.message : '正文加载失败'
  } finally {
    detailLoading.value = false
  }
}

function closeDoc(): void {
  preview.value = null
  detail.value = null
  detailError.value = ''
  saveMessage.value = ''
}

async function saveDoc(): Promise<void> {
  if (!preview.value || !dirty.value || saving.value) return
  const title = editTitle.value.trim()
  if (!title) {
    detailError.value = '文档标题不能为空'
    return
  }
  saving.value = true
  detailError.value = ''
  saveMessage.value = ''
  try {
    await docsApi.save(preview.value.id, { title, content: editContent.value })
    savedTitle.value = title
    savedContent.value = editContent.value
    preview.value.name = title
    preview.value.updated = '刚刚'
    const d = docs.value.find((x) => String(x.id) === String(preview.value?.id))
    if (d) {
      d.name = title
      d.updated = '刚刚'
    }
    const nextVersion = Number(detail.value?.version ?? 1) + 1
    if (detail.value) detail.value.version = nextVersion
    if (preview.value) preview.value.size = `v${nextVersion}`
    saveMessage.value = '已保存'
  } catch (e) {
    detailError.value = e instanceof Error ? e.message : '保存失败，请稍后重试'
  } finally {
    saving.value = false
  }
}

/* ---------- 新建文档 ---------- */
const createOpen = ref(false)
const creating = ref(false)
const createError = ref('')
const createForm = ref<{ name: string; type: Extract<DocItem['type'], 'doc' | 'sheet' | 'mind'> }>({
  name: '',
  type: 'doc',
})

function openCreate(): void {
  createForm.value = { name: '', type: 'doc' }
  createError.value = ''
  createOpen.value = true
}

async function submitCreate(): Promise<void> {
  const title = createForm.value.name.trim()
  if (!title || creating.value) return
  creating.value = true
  createError.value = ''
  try {
    const id = await docsApi.create({ title, docType: createForm.value.type })
    if (USE_MOCK) {
      docs.value.unshift({
        id,
        name: title,
        type: createForm.value.type,
        space: '产品设计部',
        owner: '张三',
        updated: '刚刚',
        size: '0 页',
        starred: false,
        shared: false,
        mine: true,
      })
    } else {
      docs.value = await docsApi.page()
    }
    kind.value = 'recent'
    keyword.value = ''
    createOpen.value = false
    const created = docs.value.find((d) => String(d.id) === id)
    if (created) await openDoc(created)
  } catch (e) {
    createError.value = '创建失败，请稍后重试'
    console.warn('[docs] 创建文档失败', e)
  } finally {
    creating.value = false
  }
}

const usedPct = computed(() => Math.round((STORAGE.used / STORAGE.total) * 100))
</script>

<template>
  <div class="docs">
    <aside class="l2-panel">
      <div class="l2-head">
        <h2>云文档</h2>
        <button class="new-btn" type="button" aria-label="新建文档" @click="openCreate">
          <DIcon name="plus" :size="16" />
        </button>
      </div>

      <div class="search">
        <DIcon name="search" :size="14" />
        <input v-model="keyword" type="text" placeholder="搜索文档、表格、脑图" aria-label="搜索云文档" />
      </div>

      <div class="tree">
        <button
          v-for="s in PERSON_SPACES"
          :key="s.key"
          class="space-row"
          :class="{ active: kind === s.key }"
          type="button"
          @click="kind = s.key"
        >
          <DIcon :name="s.icon" :size="15" />
          <span class="space-label">{{ s.label }}</span>
          <span class="space-count">{{ spaceCounts[s.key] ?? s.count }}</span>
        </button>

        <div class="group-title">团队空间</div>
        <button
          v-for="t in teamSpaces"
          :key="t.key"
          class="space-row"
          :class="{ active: kind === t.key }"
          type="button"
          @click="kind = t.key"
        >
          <DIcon name="folder" :size="15" />
          <span class="space-label">{{ t.label }}</span>
          <span class="space-count">{{ teamCounts[t.key] ?? 0 }}</span>
        </button>
      </div>

      <div class="storage">
        <div class="storage-head">
          <span>{{ USE_MOCK ? '存储空间' : '文档统计' }}</span>
          <span>{{ USE_MOCK ? `${STORAGE.used} / ${STORAGE.total} GB` : `共 ${docs.length} 篇 · 收藏 ${docs.filter((d) => starred[d.id]).length} 篇` }}</span>
        </div>
        <div v-if="USE_MOCK" class="storage-bar"><span :style="{ width: usedPct + '%' }" /></div>
      </div>
    </aside>

    <main class="l3">
      <header class="view-head">
        <div class="head-main">
          <h1>{{ activeLabel }}</h1>
          <span class="head-sub">{{ items.length }} 个文档</span>
        </div>
        <div class="head-actions">
          <div class="seg" role="tablist" aria-label="展示方式">
            <button class="seg-btn" :class="{ active: mode === 'grid' }" type="button" @click="mode = 'grid'" aria-label="网格视图">
              <DIcon name="grid" :size="14" />
            </button>
            <button class="seg-btn" :class="{ active: mode === 'list' }" type="button" @click="mode = 'list'" aria-label="列表视图">
              <DIcon name="list" :size="14" />
            </button>
          </div>
          <DButton variant="primary" size="sm" @click="openCreate">
            <DIcon name="plus" :size="14" />
            新建
          </DButton>
        </div>
      </header>

      <div class="doc-scroll">
        <!-- 网格 -->
        <div v-if="mode === 'grid'" class="doc-grid">
          <article
            v-for="d in items"
            :key="d.id"
            class="doc-card"
            role="button"
            tabindex="0"
            @click="openDoc(d)"
            @keydown.enter="openDoc(d)"
          >
            <div class="card-top">
              <span class="doc-icon" :class="`tone-${DOC_TYPE[d.type].tone}`">
                <DIcon :name="d.type === 'sheet' ? 'grid' : d.type === 'mind' ? 'terminal' : 'docs'" :size="18" />
              </span>
              <span class="type-tag" :class="`tone-${DOC_TYPE[d.type].tone}`">{{ DOC_TYPE[d.type].label }}</span>
              <button
                class="star-btn"
                :class="{ on: starred[d.id] }"
                type="button"
                :aria-label="starred[d.id] ? '取消收藏' : '收藏'"
                @click.stop="toggleStar(d.id)"
              >
                <DIcon name="star" :size="14" />
              </button>
            </div>
            <h3 class="doc-name ellipsis-2">{{ d.name }}</h3>
            <div class="card-meta">
              <span class="meta-text">{{ d.owner }} · {{ d.updated }}</span>
              <DAvatar :name="d.owner" size="sm" />
            </div>
          </article>
        </div>

        <!-- 列表 -->
        <div v-else class="doc-list">
          <div class="list-head">
            <span>名称</span><span>所在空间</span><span>所有者</span><span>更新时间</span><span>大小</span>
          </div>
          <div
            v-for="d in items"
            :key="d.id"
            class="list-row"
            role="button"
            tabindex="0"
            @click="openDoc(d)"
            @keydown.enter="openDoc(d)"
          >
            <span class="cell-name">
              <span class="doc-icon sm" :class="`tone-${DOC_TYPE[d.type].tone}`">
                <DIcon :name="d.type === 'sheet' ? 'grid' : d.type === 'mind' ? 'terminal' : 'docs'" :size="14" />
              </span>
              <span class="ellipsis">{{ d.name }}</span>
            </span>
            <span class="ellipsis">{{ d.space }}</span>
            <span>{{ d.owner }}</span>
            <span>{{ d.updated }}</span>
            <span class="muted">{{ d.size }}</span>
          </div>
        </div>

        <p v-if="docsLoading" class="list-empty">正在加载文档…</p>
        <p v-else-if="docsError" class="list-empty">{{ docsError }}</p>
        <div v-else-if="!items.length" class="empty">
          <div class="empty-icon"><DIcon name="docs" :size="28" /></div>
          <p>这里还没有文档</p>
        </div>
      </div>
    </main>

    <DModal :model-value="!!preview" :title="editable ? '编辑文档' : '文档信息'" :width="760" @update:model-value="closeDoc">
      <div v-if="preview" class="preview">
        <div class="pv-head">
          <span class="doc-icon" :class="`tone-${DOC_TYPE[preview.type].tone}`">
            <DIcon :name="preview.type === 'sheet' ? 'grid' : preview.type === 'mind' ? 'terminal' : 'docs'" :size="20" />
          </span>
          <div>
            <h3>{{ preview.name }}</h3>
            <p>{{ DOC_TYPE[preview.type].label }} · {{ preview.space }} · {{ preview.owner }}</p>
          </div>
        </div>

        <template v-if="editable">
          <div v-if="detailLoading" class="pv-state">正文加载中…</div>
          <div v-else-if="detailError && !detail" class="pv-state danger">{{ detailError }}</div>
          <label v-else class="doc-field">
            <span>标题</span>
            <input v-model="editTitle" type="text" maxlength="80" placeholder="文档标题" />
          </label>
          <label v-if="!detailLoading && detail" class="doc-field">
            <span>正文</span>
            <textarea
              v-model="editContent"
              rows="14"
              placeholder="输入正文，支持换行；保存后后端生成新版本"
            />
          </label>
          <p v-if="detailError && detail" class="pv-error">{{ detailError }}</p>
        </template>
        <p v-else class="pv-state">该类型在桌面端只支持查看信息，正文编辑请使用 Web 端。</p>

        <dl class="pv-info">
          <div><dt>更新时间</dt><dd>{{ preview.updated }}</dd></div>
          <div><dt>大小</dt><dd>{{ preview.size || '—' }}</dd></div>
          <div v-if="detail?.version"><dt>版本</dt><dd>v{{ detail.version }}</dd></div>
        </dl>
      </div>
      <template #footer>
        <span v-if="saveMessage" class="save-ok" role="status">{{ saveMessage }}</span>
        <DButton variant="secondary" @click="closeDoc">关闭</DButton>
        <DButton v-if="editable && detail" variant="primary" :disabled="!dirty || saving" @click="saveDoc">
          {{ saving ? '保存中…' : '保存' }}
        </DButton>
      </template>
    </DModal>

    <!-- 新建文档：桌面端暂不做正文编辑器，先完成目录落库 -->
    <DModal v-model="createOpen" title="新建文档" :width="440">
      <div class="create-form">
        <label class="cf-row">
          <span class="cf-label">文档名称</span>
          <input
            v-model="createForm.name"
            class="cf-input"
            type="text"
            maxlength="60"
            placeholder="例如：Q4 产品规划"
            @keydown.enter="submitCreate"
          />
        </label>
        <label class="cf-row">
          <span class="cf-label">类型</span>
          <select v-model="createForm.type" class="cf-input">
            <option value="doc">文档</option>
            <option value="sheet">表格</option>
            <option value="mind">思维导图</option>
          </select>
        </label>
        <p class="cf-tip">创建后先进入文档目录；桌面端在线编辑将在后续版本接入。</p>
        <p v-if="createError" class="cf-error">{{ createError }}</p>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="createOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!createForm.name.trim() || creating" @click="submitCreate">
          {{ creating ? '创建中…' : '创建' }}
        </DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.docs {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100%;
  overflow: hidden;
  background: var(--dt-bg-body);
}

/* L2 */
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

.space-row {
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

.space-row svg {
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.space-row:hover {
  background: var(--dt-bg-hover);
}

.space-row.active {
  background: var(--dt-bg-active);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.space-row.active svg {
  color: var(--dt-brand);
}

.space-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.space-count {
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

.group-title {
  padding: var(--dt-space-3) var(--dt-space-2) var(--dt-space-1);
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.storage {
  flex-shrink: 0;
  padding: var(--dt-space-3) var(--dt-space-4) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.storage-head {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--dt-text-secondary);
  margin-bottom: 6px;
}

.storage-bar {
  height: 4px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border-light);
  overflow: hidden;
}

.storage-bar span {
  display: block;
  height: 100%;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
}

/* L3 */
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
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.head-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-actions {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
}

.seg {
  display: flex;
  padding: 2px;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.seg-btn {
  display: grid;
  place-items: center;
  width: 28px;
  height: 24px;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
}

.seg-btn.active {
  background: var(--dt-bg-card);
  color: var(--dt-brand);
  box-shadow: var(--dt-shadow-1);
}
.doc-scroll {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-4) var(--dt-space-5);
}

/* 网格：auto-fill 保证一行填满，不出现右侧空洞 */
.doc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--dt-space-3);
}

.doc-card {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-2);
  min-height: 148px;
  padding: var(--dt-space-4);
  border-radius: var(--dt-radius-lg);
  border: 1px solid var(--dt-border-light);
  background: var(--dt-bg-card);
  cursor: pointer;
  transition: border-color var(--dt-duration-fast) var(--dt-ease),
    box-shadow var(--dt-duration-fast) var(--dt-ease),
    transform var(--dt-duration-fast) var(--dt-ease);
}

.doc-card:hover {
  border-color: var(--dt-brand);
  box-shadow: var(--dt-shadow-2);
  transform: translateY(-1px);
}

.card-top {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
}

.doc-icon {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: var(--dt-radius-lg);
  flex-shrink: 0;
}

.doc-icon.sm {
  width: 26px;
  height: 26px;
  border-radius: var(--dt-radius-sm);
}

.type-tag {
  padding: 1px 6px;
  border-radius: var(--dt-radius-sm);
  font-size: 10px;
}

.star-btn {
  margin-left: auto;
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-tertiary);
  opacity: 0;
  transition: opacity var(--dt-duration-fast) var(--dt-ease);
}

.doc-card:hover .star-btn,
.star-btn.on {
  opacity: 1;
}

.star-btn.on {
  color: var(--dt-warning);
}

.star-btn:hover {
  background: var(--dt-bg-hover);
}

.doc-name {
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
  line-height: var(--dt-lh-normal);
  min-height: 40px;
}

.card-meta {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-2);
}

.meta-text {
  font-size: 11px;
  color: var(--dt-text-secondary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

/* 列表 */
.doc-list {
  display: flex;
  flex-direction: column;
}

.list-head,
.list-row {
  display: grid;
  grid-template-columns: minmax(220px, 2.2fr) 1fr 0.8fr 0.9fr 0.6fr;
  align-items: center;
  gap: var(--dt-space-3);
  padding: 0 var(--dt-space-2);
}

.list-head {
  height: 36px;
  border-bottom: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.list-row {
  height: 48px;
  border-bottom: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  cursor: pointer;
}

.list-row:hover {
  background: var(--dt-bg-hover);
}

.cell-name {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  min-width: 0;
  color: var(--dt-text-primary);
}

.muted {
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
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

/* 弹窗 */
.preview {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

/* 文档编辑：标题单行、正文多行，只用 token */
.doc-field {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.doc-field input,
.doc-field textarea {
  width: 100%;
  padding: var(--dt-space-3);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-panel);
  color: var(--dt-text-primary);
  font-family: inherit;
  font-size: var(--dt-fs-base);
  line-height: 1.7;
}

.doc-field input {
  height: 38px;
  padding: 0 var(--dt-space-3);
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-medium);
}

.doc-field textarea {
  resize: vertical;
  min-height: 240px;
}

.doc-field input:focus,
.doc-field textarea:focus {
  border-color: var(--dt-brand);
  outline: none;
}

.pv-state {
  padding: var(--dt-space-6);
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  background: var(--dt-bg-panel);
  border-radius: var(--dt-radius-md);
}

.pv-state.danger,
.pv-error {
  color: var(--dt-danger);
}

.pv-error {
  font-size: var(--dt-fs-sm);
}

.save-ok {
  margin-right: auto;
  align-self: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-success);
}

.create-form {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-3);
}

.cf-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
}

.cf-label {
  width: 64px;
  flex-shrink: 0;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

.cf-input {
  flex: 1;
  min-width: 0;
  height: 34px;
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-panel);
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-sm);
}

.cf-input:focus {
  border-color: var(--dt-brand);
  outline: none;
}

.cf-tip {
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  line-height: 1.6;
}

.cf-error {
  color: var(--dt-danger);
  font-size: var(--dt-fs-xs);
}

.pv-head {
  display: flex;
  gap: var(--dt-space-3);
  align-items: flex-start;
}

.pv-head h3 {
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
}

.pv-head p {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  margin-top: 2px;
}

.pv-info {
  display: flex;
  flex-direction: column;
}

.pv-info > div {
  display: flex;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2) 0;
  border-bottom: 1px dashed var(--dt-border-light);
  font-size: var(--dt-fs-xs);
}

.pv-info dt {
  width: 64px;
  color: var(--dt-text-secondary);
}

.pv-info dd {
  margin: 0;
  color: var(--dt-text-primary);
}

/* 色调 */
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
.tone-pink {
  background: var(--dt-pink-light);
  color: var(--dt-pink);
}
</style>
