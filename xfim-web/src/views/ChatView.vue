<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useStore } from 'vuex'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DModal from '@/components/base/DModal.vue'
import SessionItem from '@/components/chat/SessionItem.vue'
import MessageBubble from '@/components/chat/MessageBubble.vue'
import Composer from '@/components/chat/Composer.vue'
import { messagesOf, sessions as seedSessions, TODAY, type ChatMessage, type Session } from '@/mock'
import { USE_MOCK, chatApi } from '@/api'
import type { RootState } from '@/store'

const store = useStore<RootState>()
const activeId = computed(() => store.state.ui.activeSessionId)
/** 会话列表：mock 模式用 seed 常量，真实模式由 /api/im/conversation/list 覆盖 */
const sessionList = ref<Session[]>([...seedSessions])
/** 列表为空时（真实模式接口返回空）的兜底，避免模板取属性报错 */
const EMPTY_SESSION: Session = { id: '', name: '暂无会话', group: false, subtitle: '', preview: '', time: '' }
const activeSession = computed(
  () => sessionList.value.find((s) => s.id === activeId.value) ?? sessionList.value[0] ?? EMPTY_SESSION,
)

/** 本地消息副本，发送时追加；真实模式下从 /api/im/message/list/{id} 拉取 */
const feed = ref<ChatMessage[]>(USE_MOCK ? messagesOf(activeId.value) : [])

async function fetchMessages(id: string): Promise<ChatMessage[]> {
  if (USE_MOCK) return messagesOf(id)
  try {
    return await chatApi.messages(id)
  } catch (e) {
    console.warn('[chat] 拉取消息失败', e)
    return []
  }
}

watch(activeId, async (id) => {
  feed.value = await fetchMessages(id)
  nextTick(scrollToBottom)
})

const scroller = ref<HTMLElement | null>(null)

function scrollToBottom() {
  const el = scroller.value
  if (el) el.scrollTop = el.scrollHeight
}

// 首次进入直接定位到最新一条，避免露出被输入区裁掉的半条消息
onMounted(async () => {
  if (!USE_MOCK) {
    try {
      sessionList.value = await chatApi.conversations()
      // 本地 store 里的会话 id 来自 mock，真实模式下要切到列表里的第一个
      if (sessionList.value.length && !sessionList.value.some((s) => s.id === activeId.value)) {
        store.commit('ui/SET_ACTIVE_SESSION', sessionList.value[0].id)
      }
    } catch (e) {
      console.warn('[chat] 拉取会话列表失败，保持本地种子数据', e)
    }
    feed.value = await fetchMessages(activeId.value)
  }
  scrollToBottom()
})

const tab = ref<'all' | 'unread' | 'at' | 'draft'>('all')
const tabs = computed(() => [
  { key: 'all' as const, label: '全部', count: sessionList.value.length },
  { key: 'unread' as const, label: '未读', count: sessionList.value.filter((s) => s.unread).length },
  { key: 'at' as const, label: '@我', count: sessionList.value.filter((s) => s.at).length },
  { key: 'draft' as const, label: '草稿', count: sessionList.value.filter((s) => s.draft).length },
])

const visibleSessions = computed(() => {
  const all = sessionList.value
  if (tab.value === 'unread') return all.filter((s) => s.unread)
  if (tab.value === 'at') return all.filter((s) => s.at)
  if (tab.value === 'draft') return all.filter((s) => s.draft)
  return all
})

const pinned = computed(() => visibleSessions.value.filter((s) => s.pinned))
const normal = computed(() => visibleSessions.value.filter((s) => !s.pinned))

function select(id: string) {
  store.commit('ui/SET_ACTIVE_SESSION', id)
}

/** 同一个人连续发的消息折叠展示：不重复头像与昵称，只保留气泡 */
function condense(index: number): boolean {
  const cur = feed.value[index]
  const prev = feed.value[index - 1]
  if (!cur || !prev) return false
  if (cur.kind === 'system' || prev.kind === 'system') return false
  return Boolean(cur.author) && cur.author === prev.author && Boolean(cur.self) === Boolean(prev.self)
}

let seq = 100
async function send(text: string) {
  const optimistic: ChatMessage = {
    id: `m-${seq++}`,
    sessionId: activeId.value,
    author: '我',
    self: true,
    kind: 'text',
    text,
    time: '刚刚',
    read: '送达',
  }
  feed.value.push(optimistic)
  nextTick(scrollToBottom)
  if (USE_MOCK) return
  try {
    await chatApi.send(activeId.value, text)
  } catch (e) {
    console.warn('[chat] 发送失败', e)
    optimistic.read = '发送失败'
  }
}

/* ---------- DING ---------- */
const dingOpen = ref(false)
const dingTargets = ref(['张三', '李四'])
const dingType = ref<'app' | 'call' | 'sms'>('app')
const dingText = ref('今天下午 3 点需求评审，请准时参加！')
const dingDate = ref(TODAY.date)

function removeTarget(name: string) {
  dingTargets.value = dingTargets.value.filter((n) => n !== name)
}

/* 右侧信息面板 */
const infoOpen = ref(false)
</script>

<template>
  <div class="chat-view">
    <!-- L2 会话列表 -->
    <aside class="l2-panel">
      <div class="l2-top">
        <div class="search">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <circle cx="11" cy="11" r="8" /><path d="M21 21l-4.35-4.35" />
          </svg>
          <input type="text" placeholder="搜索会话、消息…" aria-label="搜索会话" />
        </div>
        <button class="add" type="button" aria-label="新建会话">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M12 5v14M5 12h14" />
          </svg>
        </button>
      </div>

      <div class="tabs">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="tab"
          :class="{ active: tab === t.key }"
          type="button"
          @click="tab = t.key"
        >
          <span>{{ t.label }}</span>
          <span class="cnt">{{ t.count }}</span>
        </button>
      </div>

      <div class="session-scroll">
        <div v-if="pinned.length" class="group">
          <div class="group-title">置顶会话 ({{ pinned.length }})</div>
          <SessionItem
            v-for="s in pinned"
            :key="s.id"
            :session="s"
            :active="s.id === activeId"
            @click="select(s.id)"
          />
        </div>
        <div class="group">
          <div class="group-title">今天</div>
          <SessionItem
            v-for="s in normal"
            :key="s.id"
            :session="s"
            :active="s.id === activeId"
            @click="select(s.id)"
          />
        </div>
      </div>
    </aside>

    <!-- L3 聊天主区 -->
    <section class="l3-main">
      <header class="chat-header">
        <div class="head-main">
          <h1>{{ activeSession.name }}</h1>
          <span class="head-sub">
            {{ activeSession.group ? `${activeSession.members} 人` : '单聊' }}
            <span class="dot" />在线
          </span>
        </div>
        <div class="head-actions">
          <button class="icon-btn" type="button" aria-label="搜索聊天记录">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="11" cy="11" r="8" /><path d="M21 21l-4.35-4.35" />
            </svg>
          </button>
          <button class="icon-btn" type="button" aria-label="发起通话">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3 19.5 19.5 0 0 1-6-6 19.8 19.8 0 0 1-3-8.7A2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1 1 .4 2 .7 2.9a2 2 0 0 1-.5 2.1L8 10a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.5c.9.3 1.9.6 2.9.7A2 2 0 0 1 22 16.9z" />
            </svg>
          </button>
          <button class="icon-btn ding" type="button" aria-label="发起 DING" @click="dingOpen = true">钉</button>
          <button class="icon-btn" type="button" aria-label="群信息" @click="infoOpen = !infoOpen">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="9" cy="7" r="4" /><path d="M23 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8M3 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2" />
            </svg>
          </button>
          <button class="icon-btn" type="button" aria-label="更多">
            <svg viewBox="0 0 24 24" fill="currentColor">
              <circle cx="5" cy="12" r="1.6" /><circle cx="12" cy="12" r="1.6" /><circle cx="19" cy="12" r="1.6" />
            </svg>
          </button>
        </div>
      </header>

      <div ref="scroller" class="feed" role="log" aria-live="polite">
        <div class="spacer" />
        <div class="date-divider">{{ TODAY.label }} {{ TODAY.weekday }}</div>
        <MessageBubble
          v-for="(m, i) in feed"
          :key="m.id"
          :message="m"
          :compact="condense(i)"
        />
      </div>

      <Composer @send="send" />
    </section>

    <!-- 右侧群信息面板 -->
    <aside v-if="infoOpen" class="info-panel">
      <header class="info-head">
        <h2>群信息</h2>
        <button class="icon-btn" type="button" aria-label="关闭" @click="infoOpen = false">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </header>
      <div class="info-section">
        <div class="info-label">群成员（8）</div>
        <div class="member-grid">
          <div v-for="n in ['张三', '李四', '王五', '赵六', '孙七', '周八', '吴九', '我']" :key="n" class="member">
            <DAvatar :name="n" size="lg" square />
            <span>{{ n }}</span>
          </div>
        </div>
      </div>
      <div class="info-section">
        <div class="info-label">群公告</div>
        <p class="notice">本周五交付 UI 稿终版，评审通过后进入联调。</p>
      </div>
    </aside>

    <!-- DING 弹窗 -->
    <DModal v-model="dingOpen" title="发起 DING" :width="480">
      <div class="field">
        <label class="label">接收人</label>
        <div class="targets">
          <span v-for="t in dingTargets" :key="t" class="target">
            {{ t }}
            <button type="button" aria-label="移除" @click="removeTarget(t)">×</button>
          </span>
          <input class="target-input" type="text" placeholder="搜索更多成员…" />
        </div>
      </div>
      <div class="field">
        <label class="label">DING 类型</label>
        <div class="seg">
          <button type="button" :class="{ on: dingType === 'app' }" @click="dingType = 'app'">应用内通知</button>
          <button type="button" :class="{ on: dingType === 'call' }" @click="dingType = 'call'">电话通知</button>
          <button type="button" :class="{ on: dingType === 'sms' }" @click="dingType = 'sms'">短信通知</button>
        </div>
      </div>
      <div class="field">
        <label class="label" for="ding-content">DING 内容</label>
        <textarea id="ding-content" v-model="dingText" class="textarea" rows="3" />
      </div>
      <div class="field">
        <label class="label" for="ding-date">提醒时间</label>
        <input id="ding-date" v-model="dingDate" class="date" type="date" />
      </div>
      <template #footer>
        <DButton @click="dingOpen = false">取消</DButton>
        <DButton variant="warning" @click="dingOpen = false">发送 DING</DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.chat-view {
  flex: 1;
  min-width: 0;
  display: flex;
  height: 100%;
  overflow: hidden;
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

.l2-top {
  display: flex;
  gap: var(--dt-space-2);
  padding: var(--dt-space-3) var(--dt-space-3) var(--dt-space-2);
}

.search {
  flex: 1;
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
}

.search svg {
  width: 14px;
  height: 14px;
  color: var(--dt-text-tertiary);
  flex-shrink: 0;
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-xs);
}

.add {
  width: var(--dt-control-h-sm);
  height: var(--dt-control-h-sm);
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
}

.add:hover {
  color: var(--dt-brand);
  border-color: var(--dt-brand);
}

.add svg {
  width: 16px;
  height: 16px;
}

.tabs {
  display: flex;
  gap: var(--dt-space-3);
  padding: 0 var(--dt-space-3) var(--dt-space-2);
  border-bottom: 1px solid var(--dt-border-light);
}

.tab {
  position: relative;
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
  padding-bottom: 6px;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  white-space: nowrap;
  flex-shrink: 0;
}

.cnt {
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

.tab.active .cnt {
  color: var(--dt-brand);
}

.tab.active {
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.tab.active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--dt-brand);
}

.session-scroll {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-1) var(--dt-space-2) var(--dt-space-4);
}

.group + .group {
  margin-top: var(--dt-space-2);
}

.group-title {
  padding: var(--dt-space-2) var(--dt-space-2) var(--dt-space-1);
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

/* ---------- L3 ---------- */
.l3-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-body);
}

.chat-header {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--dt-space-5);
  background: var(--dt-bg-card);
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
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.head-sub {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--dt-success);
}

.head-actions {
  display: flex;
  gap: var(--dt-space-1);
}

.icon-btn {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
}

.icon-btn:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.icon-btn svg {
  width: 18px;
  height: 18px;
}

.icon-btn.ding {
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-warning);
}

.feed {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
  padding: var(--dt-space-5) var(--dt-space-6);
}

.date-divider {
  align-self: center;
  color: var(--dt-text-tertiary);
  font-size: 11px;
}

/* 内容不足一屏时把消息压到底部，和桌面 IM 行为一致 */
.spacer {
  flex: 1 0 0;
  min-height: 0;
}

/* ---------- 信息面板 ---------- */
.info-panel {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-left: 1px solid var(--dt-border-light);
}

.info-head {
  height: var(--dt-header-h);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.info-head h2 {
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
}

.info-section {
  padding: var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.info-label {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  margin-bottom: var(--dt-space-3);
}

.member-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--dt-space-3);
}

.member {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--dt-text-regular);
}

.notice {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
  line-height: var(--dt-lh-loose);
}

/* ---------- DING 表单 ---------- */
.field {
  margin-bottom: var(--dt-space-4);
}

.label {
  display: block;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  margin-bottom: var(--dt-space-2);
}

.targets {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--dt-space-2);
  min-height: var(--dt-control-h);
  padding: var(--dt-space-1) var(--dt-space-2);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
}

.target {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 4px 2px 8px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
}

.target button {
  color: inherit;
  line-height: 1;
}

.target-input {
  flex: 1;
  min-width: 120px;
  border: none;
  outline: none;
  font-size: var(--dt-fs-sm);
  background: transparent;
}

.seg {
  display: flex;
  gap: var(--dt-space-2);
}

.seg button {
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-regular);
  font-size: var(--dt-fs-sm);
}

.seg button.on {
  border-color: var(--dt-brand);
  color: var(--dt-brand);
  background: var(--dt-brand-light);
}

.textarea,
.date {
  width: 100%;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  padding: var(--dt-space-2) var(--dt-space-3);
  font-size: var(--dt-fs-sm);
  outline: none;
  resize: vertical;
}

.textarea:focus,
.date:focus {
  border-color: var(--dt-brand);
}

.date {
  height: var(--dt-control-h);
}
</style>
