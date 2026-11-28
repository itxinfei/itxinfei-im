<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import DAvatar from '../base/DAvatar.vue'
import { chatApi } from '../../api'
import type { SearchHit } from '../../api'

const props = defineProps<{ conversationId: string; titles?: Record<string, string> }>()
const emit = defineEmits<{ close: []; jump: [id: string, conversationId: string] }>()

const PAGE_SIZE = 20
const keyword = ref('')
/** 本会话 / 全部会话：默认当前会话，找旧消息时才扩大到全部 */
const scope = ref<'current' | 'all'>('current')
/** 真正发起本次搜索的词：输入框可能已经改了，高亮必须跟着结果走 */
const activeKeyword = ref('')
const items = ref<SearchHit[]>([])
const loading = ref(false)
const error = ref('')
const searched = ref(false)
const page = ref(1)
const total = ref(0)
const totalPages = ref(1)
const inputRef = ref<HTMLInputElement | null>(null)

/** 请求序号：连续输入时只认最后一次，防止慢请求把新结果盖回去 */
let seq = 0
let timer: ReturnType<typeof setTimeout> | undefined

async function run(reset: boolean): Promise<void> {
  const kw = keyword.value.trim()
  if (!kw) {
    items.value = []
    total.value = 0
    totalPages.value = 1
    searched.value = false
    error.value = ''
    return
  }
  const target = reset ? 1 : page.value + 1
  const mine = ++seq
  loading.value = true
  error.value = ''
  activeKeyword.value = kw
  try {
    const res =
      scope.value === 'all'
        ? await chatApi.searchGlobal(kw, target, PAGE_SIZE)
        : await chatApi.searchMessages(props.conversationId, kw, target, PAGE_SIZE)
    if (mine !== seq) return
    page.value = target
    total.value = res.total
    totalPages.value = Math.max(1, res.totalPages)
    items.value = reset ? res.items : items.value.concat(res.items)
    searched.value = true
  } catch (e) {
    if (mine !== seq) return
    error.value = '搜索失败，请稍后重试'
    console.warn('[search]', e)
  } finally {
    if (mine === seq) loading.value = false
  }
}

watch(keyword, (value) => {
  if (timer) clearTimeout(timer)
  if (!value.trim()) {
    void run(true)
    return
  }
  timer = setTimeout(() => void run(true), 300)
})

function setScope(next: 'current' | 'all'): void {
  if (scope.value === next) return
  scope.value = next
  if (keyword.value.trim()) void run(true)
}

/** 跨会话结果需要告诉用户"这条在哪个会话"，跳转也要带上会话 id */
function conversationName(hit: SearchHit): string {
  return hit.conversationName || props.titles?.[hit.conversationId] || '其他会话'
}

onMounted(() => {
  void nextTick(() => inputRef.value?.focus())
})

onBeforeUnmount(() => {
  if (timer) clearTimeout(timer)
  seq++
})

/** 按关键词把片段切成普通段/命中段，模板 v-for 渲染，不用 v-html */
const HIGHLIGHT_LIMIT = computed(() => activeKeyword.value)

function segments(text: string): Array<{ text: string; hit: boolean }> {
  const kw = HIGHLIGHT_LIMIT.value
  if (!kw) return [{ text, hit: false }]
  const lowerText = text.toLowerCase()
  const lowerKw = kw.toLowerCase()
  const out: Array<{ text: string; hit: boolean }> = []
  let cursor = 0
  while (cursor < text.length) {
    const at = lowerText.indexOf(lowerKw, cursor)
    if (at < 0) {
      out.push({ text: text.slice(cursor), hit: false })
      break
    }
    if (at > cursor) out.push({ text: text.slice(cursor, at), hit: false })
    out.push({ text: text.slice(at, at + lowerKw.length), hit: true })
    cursor = at + lowerKw.length
  }
  return out.filter((s) => s.text.length > 0)
}

/** 后端给的是 yyyy-MM-dd HH:mm:ss，列表里只留 月-日 时:分 */
function shortTime(raw: string): string {
  const m = /(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})/.exec(raw ?? '')
  if (!m) return raw ?? ''
  return `${m[2]}-${m[3]} ${m[4]}:${m[5]}`
}

function typeLabel(hit: SearchHit): string {
  if (hit.type === 'IMAGE') return '图片'
  if (hit.type === 'FILE') return '文件'
  return ''
}
</script>

<template>
  <aside class="panel" aria-label="搜索聊天记录">
    <header class="head">
      <span class="title">搜索聊天记录</span>
      <button class="icon-btn" type="button" aria-label="关闭搜索" @click="emit('close')">
        <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
          <path
            d="M6 6l12 12M18 6L6 18"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linecap="round"
            fill="none"
          />
        </svg>
      </button>
    </header>

    <div class="search-row">
      <svg class="search-icon" viewBox="0 0 24 24" width="14" height="14" aria-hidden="true">
        <circle cx="11" cy="11" r="6.4" stroke="currentColor" stroke-width="1.6" fill="none" />
        <path d="M16 16l4 4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" fill="none" />
      </svg>
      <input
        ref="inputRef"
        v-model="keyword"
        class="input"
        type="text"
        :placeholder="scope === 'all' ? '在所有会话中搜索' : '输入关键词，回车搜索'"
        @keyup.enter="run(true)"
      />
      <button v-if="keyword" class="clear" type="button" aria-label="清空" @click="keyword = ''">
        清空
      </button>
    </div>

    <div class="scope" role="tablist" aria-label="搜索范围">
      <button
        type="button"
        role="tab"
        :aria-selected="scope === 'current'"
        :class="{ active: scope === 'current' }"
        @click="setScope('current')"
      >
        本会话
      </button>
      <button
        type="button"
        role="tab"
        :aria-selected="scope === 'all'"
        :class="{ active: scope === 'all' }"
        @click="setScope('all')"
      >
        全部会话
      </button>
    </div>

    <div class="body">
      <p v-if="!keyword.trim()" class="hint">
        {{ scope === 'all' ? '输入关键词，在所有会话里找消息和文件，点结果直接跳过去。' : '输入关键词搜索本会话消息，点结果可跳转到原消息。' }}
      </p>
      <p v-else-if="error" class="hint error">{{ error }}</p>
      <p v-else-if="loading && !items.length" class="hint">搜索中…</p>
      <p v-else-if="searched && !items.length" class="hint">没有找到「{{ activeKeyword }}」相关消息。</p>

      <ul v-else class="list">
        <li v-for="hit in items" :key="hit.id">
          <button class="hit" type="button" @click="emit('jump', hit.id, hit.conversationId)">
            <DAvatar :name="hit.senderName || '?'" size="md" />
            <div class="hit-main">
              <div class="hit-top">
                <span class="name">{{ hit.isSelf ? '我' : hit.senderName }}</span>
                <span v-if="typeLabel(hit)" class="tag">{{ typeLabel(hit) }}</span>
                <span class="time">{{ shortTime(hit.sendTime) }}</span>
              </div>
              <div v-if="scope === 'all'" class="where">{{ conversationName(hit) }}</div>
              <div class="snippet">
                <template v-for="(seg, i) in segments(hit.snippet)" :key="i">
                  <span v-if="seg.hit" class="hl">{{ seg.text }}</span>
                  <template v-else>{{ seg.text }}</template>
                </template>
              </div>
            </div>
          </button>
        </li>
      </ul>
    </div>

    <footer v-if="items.length" class="foot">
      <span class="count">共 {{ total }} 条</span>
      <button
        v-if="page < totalPages"
        class="more"
        type="button"
        :disabled="loading"
        @click="run(false)"
      >
        {{ loading ? '加载中…' : '加载更多' }}
      </button>
    </footer>
  </aside>
</template>

<style scoped>
.panel {
  display: flex;
  flex-direction: column;
  width: 320px;
  flex-shrink: 0;
  height: 100%;
  border-left: 1px solid var(--dt-border);
  background: var(--dt-bg-card);
}

.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: var(--dt-header-h);
  padding: 0 var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.title {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

.icon-btn {
  display: inline-grid;
  place-items: center;
  width: var(--dt-control-h-sm);
  height: var(--dt-control-h-sm);
  border: none;
  border-radius: var(--dt-radius-md);
  background: transparent;
  color: var(--dt-text-secondary);
  cursor: pointer;
}

.icon-btn:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.search-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h);
  margin: var(--dt-space-3) var(--dt-space-4);
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.search-row:focus-within {
  border-color: var(--dt-brand);
  background: var(--dt-bg-card);
}

.search-icon {
  color: var(--dt-text-tertiary);
  flex-shrink: 0;
}

.input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-base);
  color: var(--dt-text-primary);
}

.clear {
  border: none;
  background: transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  cursor: pointer;
  padding: 0;
}

/* 搜索范围分段：本会话是默认，全部会话用来找"记得内容但忘了在哪"的消息 */
.scope {
  display: flex;
  gap: 2px;
  margin: 0 var(--dt-space-4) var(--dt-space-2);
  padding: 2px;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.scope button {
  flex: 1;
  height: 26px;
  border: none;
  border-radius: var(--dt-radius-sm);
  background: transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
  cursor: pointer;
}

.scope button.active {
  background: var(--dt-bg-card);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
  box-shadow: var(--dt-shadow-1);
}

.body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 var(--dt-space-2);
}

.hint {
  margin: 0;
  padding: var(--dt-space-4) var(--dt-space-2);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
  line-height: var(--dt-lh-normal);
}

.hint.error {
  color: var(--dt-danger);
}

.list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.hit {
  display: flex;
  gap: var(--dt-space-3);
  width: 100%;
  padding: var(--dt-space-3) var(--dt-space-2);
  border: none;
  border-radius: var(--dt-radius-md);
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.hit:hover {
  background: var(--dt-bg-hover);
}

.hit-main {
  min-width: 0;
  flex: 1;
}

.hit-top {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  margin-bottom: var(--dt-space-1);
}

.name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
}

.tag {
  padding: 0 var(--dt-space-1);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  line-height: var(--dt-lh-loose);
}

.time {
  margin-left: auto;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
  white-space: nowrap;
}

.where {
  margin-bottom: var(--dt-space-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.snippet {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: var(--dt-fs-sm);
  line-height: var(--dt-lh-normal);
  color: var(--dt-text-regular);
  word-break: break-all;
}

.hl {
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--dt-space-2) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.count {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.more {
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  color: var(--dt-text-regular);
  font-size: var(--dt-fs-sm);
  cursor: pointer;
}

.more:disabled {
  color: var(--dt-text-tertiary);
  cursor: default;
}

.more:not(:disabled):hover {
  border-color: var(--dt-brand);
  color: var(--dt-brand);
}
</style>
