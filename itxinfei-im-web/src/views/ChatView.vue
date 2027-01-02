<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUiStore } from '@/store'
import DAvatar from '@/components/base/DAvatar.vue'
import DButton from '@/components/base/DButton.vue'
import DModal from '@/components/base/DModal.vue'
import SessionItem from '@/components/chat/SessionItem.vue'
import MessageBubble from '@/components/chat/MessageBubble.vue'
import Composer from '@/components/chat/Composer.vue'
import SearchPanel from '@/components/chat/SearchPanel.vue'
import { messagesOf, sessions as seedSessions, TODAY, type ChatMessage, type Session } from '@/mock'
import { USE_MOCK, authApi, chatApi, contactApi, dingApi, fileApi, fileKindOfName, mapMessage, mentionApi, realtime, type CreateConversationInput, type MentionItem, type MentionableUser, type RealtimeStatus } from '@/api'
import { getToken, UploadCanceledError } from '@/api/http'
import type { DingItem, ConversationMember } from '@/api/types'
import { pendingSessionId, rememberSessionMeta, setCurrentUserId } from '@/realtime/desktopNotification'
import { setUnreadTotal } from '@/realtime/unread'

const uiStore = useUiStore()
const route = useRoute()
const router = useRouter()

const activeId = computed(() => uiStore.activeSessionId)
/** 稍后处理只在本机持久化：清缓存/换设备会丢，但不影响后端会话本身 */
const SNOOZE_KEY = 'itxinfei-im.snooze'
const SNOOZE_MS = 60 * 60 * 1000
function readSnooze(): Record<string, number> {
  try {
    const raw = localStorage.getItem(SNOOZE_KEY)
    const map = raw ? JSON.parse(raw) : {}
    return map && typeof map === 'object' ? (map as Record<string, number>) : {}
  } catch {
    return {}
  }
}
function applySnooze(list: Session[]): void {
  const map = readSnooze()
  const now = Date.now()
  for (const s of list) {
    const until = map[s.id]
    if (until && until > now) {
      s.snoozeUntil = until
      // 刷新后接口可能把补出来的未读冲掉；收起的会话至少保留 1 条
      if (!s.unread) s.unread = 1
    }
  }
}
/**
 * 会话列表：真实模式初值为空，由 /api/im/conversation/list 填充；
 * 只有演示模式才用本地种子，绝不拿种子冒充真实会话。
 */
const sessionList = ref<Session[]>(USE_MOCK ? seedSessions.map((s) => ({ ...s })) : [])
const sessionsLoading = ref(false)
const sessionsError = ref('')
applySnooze(sessionList.value)
/* 30 秒刷一次本地时间，稍后处理到点自动回列表；不轮询接口 */
const nowTick = ref(Date.now())
let snoozeTimer: number | undefined
const isSnoozed = (s: Session): boolean => Boolean(s.snoozeUntil && s.snoozeUntil > nowTick.value)
/** 主列表：稍后处理中的会话先收起，到点/手动恢复后再回来 */
const activeSessions = computed(() => sessionList.value.filter((s) => !isSnoozed(s)))
const snoozedSessions = computed(() =>
  sessionList.value
    .filter((s) => isSnoozed(s))
    .sort((a, b) => (a.snoozeUntil ?? 0) - (b.snoozeUntil ?? 0)),
)

/** 会话未读总和同步给左栏角标：标记已读、收新消息都靠它即时更新 */
const unreadSum = computed(() => activeSessions.value.reduce((n, s) => n + (s.unread ?? 0), 0))
watch(unreadSum, setUnreadTotal, { immediate: true })
/** 列表为空时（真实模式接口返回空）的兜底，避免模板取属性报错 */
const EMPTY_SESSION: Session = { id: '', name: '暂无会话', group: false, subtitle: '', preview: '', time: '' }
const activeSession = computed(
  () => sessionList.value.find((s) => s.id === activeId.value) ?? sessionList.value[0] ?? EMPTY_SESSION,
)

/** 本地消息副本，发送时追加；真实模式下从 /api/im/message/list/{id} 拉取 */
const feed = ref<ChatMessage[]>(USE_MOCK ? messagesOf(activeId.value) : [])

/**
 * mock 模式下本地发出的消息。
 * messagesOf() 每次都重放种子常量，会话切走再切回会把刚发的消息弄丢，
 * 这里按会话缓存一份，拉取时补到种子消息后面。
 */
const localSent = new Map<string, ChatMessage[]>()

/* ---------- 实时通道 ---------- */
/** 连接状态；mock 模式不建连，恒为 open */
const connState = ref<RealtimeStatus>(USE_MOCK ? 'open' : 'connecting')
/** 当前登录用户 id，用来判断推送消息是不是自己发的 */
const meId = ref('')
/** 实时事件订阅的退订函数，卸载时统一释放 */
const unsubscribers: Array<() => void> = []

function clockOf(ts?: number): string {
  if (!ts) return '刚刚'
  const d = new Date(ts)
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

/** 推送报文 → 页面消息结构，字段口径与 api 层的 mapMessage 保持一致 */
function toMessage(raw: Record<string, unknown>): ChatMessage {
  const senderId = String(raw.senderId ?? '')
  const self = Boolean(meId.value) && senderId === meId.value
  const type = String(raw.type ?? 'TEXT').toLowerCase()
  const kind: ChatMessage['kind'] = type.includes('image')
    ? 'image'
    : type.includes('file')
      ? 'file'
      : type.includes('system')
        ? 'system'
        : 'text'
  return {
    id: String(raw.id ?? ''),
    sessionId: String(raw.conversationId ?? ''),
    author: (raw.senderName as string | undefined) ?? (self ? '我' : ''),
    self,
    kind,
    text: kind === 'text' ? String(raw.content ?? '') : undefined,
    time: clockOf(raw.timestamp as number | undefined),
    read: '送达',
  }
}

function previewOfMessage(msg: ChatMessage): string {
  if (msg.kind === 'image') return '[图片]'
  if (msg.kind === 'file') return msg.fileName ? `[文件] ${msg.fileName}` : '[文件]'
  if (msg.kind === 'system') return msg.text ?? '[系统消息]'
  return msg.text ?? ''
}

/** 本地新消息入缓存（仅 mock）：保证切换会话后能重新拼回来 */
function rememberLocalMessage(msg: ChatMessage): void {
  if (!USE_MOCK) return
  const list = localSent.get(msg.sessionId) ?? []
  list.push(msg)
  localSent.set(msg.sessionId, list)
}

/** 上传取消/气泡撤掉后，本地 mock 副本也要摘掉，否则切回会话又冒出来 */
function forgetLocalMessage(msg: ChatMessage): void {
  if (!USE_MOCK) return
  const list = localSent.get(msg.sessionId)
  if (!list) return
  const idx = list.findIndex((m) => m.id === msg.id)
  if (idx >= 0) list.splice(idx, 1)
}

/** 发送后同步会话列表：预览、时间、草稿、未读都要跟着变，否则左栏一直显示旧消息 */
function touchSessionAfterSend(msg: ChatMessage): void {
  const session = sessionList.value.find((s) => s.id === msg.sessionId)
  if (!session) return
  session.preview = previewOfMessage(msg)
  session.subtitle = session.preview
  session.time = msg.time || '刚刚'
  session.draft = false
  session.draftText = ''
  session.unread = undefined
}

/** 重拉会话列表：首次进入和断线重连后都要跑一遍，补齐推送期间漏掉的未读 */
async function refreshSessions(): Promise<void> {
  // 只在还没有会话时显示加载态，避免重连刷新时列表闪一下
  if (!sessionList.value.length) sessionsLoading.value = true
  try {
    const list = await chatApi.conversations()
    if (!list.length) return
    applySnooze(list)
    sessionList.value = list
    rememberSessionMeta(list)
    if (!list.some((s) => s.id === activeId.value)) {
      uiStore.setActiveSession(list[0].id)
    }
  } catch (e) {
    console.warn('[chat] 刷新会话列表失败', e)
    sessionsError.value = '会话列表加载失败'
  } finally {
    sessionsLoading.value = false
  }
}

/** 点系统通知进来时 App 会先写入目标会话 id：列表里没有就先拉一次，再切过去 */
async function openPendingSession(): Promise<boolean> {
  const id = pendingSessionId.value
  if (!id) return false
  if (!sessionList.value.some((s) => s.id === id)) await refreshSessions()
  const found = sessionList.value.some((s) => s.id === id)
  if (found) select(id)
  // 只消费一次，切页/刷新不会又跳回旧会话
  if (pendingSessionId.value === id) pendingSessionId.value = ''
  return found
}

/** 收到新消息：当前会话直接追加，其它会话只更新列表预览与未读 */
function onRemoteMessage(raw: Record<string, unknown>): void {
  const msg = toMessage(raw)
  if (!msg.id || !msg.sessionId) return

  if (msg.sessionId === activeId.value) {
    if (feed.value.some((m) => m.id === msg.id)) return
    feed.value.push(msg)
    if (stickToBottom.value) {
      nextTick(scrollToBottom)
    } else {
      // 用户正在往上翻历史：不要强行拽到底部，先累计条数等他自己点
      unseenBelow.value += 1
      if (!msg.self) {
        const session = sessionList.value.find((s) => s.id === msg.sessionId)
        if (session) session.unread = (session.unread ?? 0) + 1
      }
    }
    if (!msg.self && stickToBottom.value) {
      markConversationRead(msg.sessionId)
    }
    return
  }

  const session = sessionList.value.find((s) => s.id === msg.sessionId)
  if (!session) {
    // 新会话（别人新拉我进群/新加好友），直接重拉列表，避免手工拼一条不完整的数据
    void refreshSessions()
    return
  }
  session.preview = previewOfMessage(msg)
  session.subtitle = session.preview
  session.time = msg.time
  if (!msg.self) {
    session.unread = (session.unread ?? 0) + 1
  }
}

/** 对方撤回：当前会话里把那条消息降级成系统提示，原文不再保留在页面上 */
function onRemoteRecall(raw: Record<string, unknown>): void {
  const sid = String(raw.conversationId ?? '')
  const mid = String(raw.messageId ?? '')
  if (sid !== activeId.value || !mid) return
  const msg = feed.value.find((m) => m.id === mid)
  if (!msg) return
  msg.kind = 'system'
  msg.text = '[消息已撤回]'
  msg.fileName = undefined
  msg.fileSize = undefined
}

/** 对方编辑：覆盖气泡文本并打上"已编辑"标记 */
function onRemoteUpdate(raw: Record<string, unknown>): void {
  const sid = String(raw.conversationId ?? '')
  const mid = String(raw.messageId ?? '')
  if (sid !== activeId.value || !mid) return
  const msg = feed.value.find((m) => m.id === mid)
  if (!msg || msg.kind !== 'text') return
  msg.text = String(raw.content ?? '')
  msg.edited = true
}

/** 打开会话即视为已读：本地清零红点，同时通知后端与同会话的其他端 */
function markConversationRead(conversationId: string): void {
  const session = sessionList.value.find((s) => s.id === conversationId)
  if (session) {
    session.unread = undefined
    // 已打开并读过，预览里的「有人@你」也一起收掉，避免当前会话还挂红色提醒
    session.at = false
  }
  if (USE_MOCK) return
  chatApi.markRead(conversationId).catch(() => undefined)
  const numeric = Number(conversationId)
  if (Number.isFinite(numeric)) realtime.send('read', { conversationId: numeric })
}


async function fetchMessages(id: string): Promise<ChatMessage[]> {
  if (USE_MOCK) return [...messagesOf(id), ...(localSent.get(id) ?? [])]
  try {
    const list = await chatApi.messages(id)
    // 首屏都没占满一页，说明这个会话根本没有更早的消息，不必等用户滚到顶部再白跑一次
    hasMoreHistory.value = list.length >= 20
    return list
  } catch (e) {
    console.warn('[chat] 拉取消息失败', e)
    return []
  }
}

watch(activeId, async (id) => {
  // 换会话要重置翻页状态，否则上一个会话"到头了"会挡住新会话的历史加载
  hasMoreHistory.value = !USE_MOCK
  loadingHistory.value = false
  // 未读数必须在 fetch 之后、markRead 之前算锚点；fetch 期间会话不会清红点
  const unreadCount = unreadCountOf(id)
  feed.value = await fetchMessages(id)
  setupUnreadAnchor(unreadCount)
  // 切会话即视为已读：首屏进来也算，红点不用等用户再点一次
  markConversationRead(id)
  // 草稿跟着会话走，切回来能接着写
  draftText.value = sessionList.value.find((s) => s.id === id)?.draftText ?? ''
  void loadMentionables(id)
  if (pendingJumpId.value) {
    const target = pendingJumpId.value
    pendingJumpId.value = ''
    await jumpToMessage(target)
    return
  }
  if (unreadAnchorId.value) void jumpToUnread()
  else nextTick(scrollToBottom)
})

// 已在聊天页时点系统通知：App 写入 pendingSessionId，直接切到目标会话
watch(pendingSessionId, (id) => {
  if (id) void openPendingSession()
})

/**
 * 断线补齐：以本地最大 seq 为游标，把断线期间漏的消息拉回来
 * 按 id 去重 —— 恢复瞬间 WS 推送和 sync 可能撞同一条
 */
async function fillGap(conversationId: string): Promise<void> {
  if (USE_MOCK || !conversationId) return
  const known = feed.value.reduce((max, m) => (m.seq && m.seq > max ? m.seq : max), 0)
  // 一条 seq 都没有说明还没整拉过，交给 fetchMessages 处理
  if (!known) return
  let cursor = known
  for (let page = 0; page < 5; page++) {
    // 补齐是异步的，期间用户可能已经切走，别把别的会话消息塞进当前 feed
    if (conversationId !== activeId.value) return
    try {
      const res = await chatApi.sync(conversationId, cursor)
      if (!res.messages.length) break
      const ids = new Set(feed.value.map((m) => m.id))
      const fresh = res.messages.filter((m) => !ids.has(m.id))
      if (fresh.length) feed.value.push(...fresh)
      cursor = res.nextSeq
      if (!res.hasMore) break
    } catch (e) {
      console.warn('[chat] 断线补齐失败', e)
      return
    }
  }
  nextTick(scrollToBottom)
}

const scroller = ref<HTMLElement | null>(null)
/** 用户是否停在底部：只有停在底部时才让图片解码后的高度变化继续钉住最新消息 */
const stickToBottom = ref(true)
/** 用户上翻时新到的消息条数；点浮标或回到底部时清零 */
const unseenBelow = ref(0)
/** 打开会话时按未读数算出的第一条未读消息 id；空串表示本次没有未读 */
const unreadAnchorId = ref('')
/** 顶部「回到未读」按钮：打开未读会话时出现，点击或回到底部后收起 */
const unreadJumpVisible = ref(false)
/** 全局搜索命中别的会话：先切会话，等消息列表加载完再定位，避免拿旧 feed 找 id */
const pendingJumpId = ref('')

function scrollToBottom() {
  const el = scroller.value
  if (el) {
    el.scrollTop = el.scrollHeight
    stickToBottom.value = true
  }
  unseenBelow.value = 0
  unreadJumpVisible.value = false
}

/** 会话未读数必须在 markRead 之前取，清完红点就再也算不出第一条未读 */
function unreadCountOf(id: string): number {
  const n = Number(sessionList.value.find((s) => s.id === id)?.unread ?? 0)
  return Number.isFinite(n) && n > 0 ? n : 0
}

/** 以未读条数反推锚点：通常刚好落在当前页；99+ 超过一页时兜底到已加载的最早一条 */
function setupUnreadAnchor(count: number): void {
  unreadAnchorId.value = ''
  unreadJumpVisible.value = false
  if (!count || !feed.value.length) return
  const index = Math.max(0, feed.value.length - count)
  unreadAnchorId.value = feed.value[index]?.id ?? ''
  unreadJumpVisible.value = Boolean(unreadAnchorId.value)
}

async function jumpToUnread(): Promise<void> {
  if (!unreadAnchorId.value) return
  await nextTick()
  const el = scroller.value
  const node = el?.querySelector<HTMLElement>(`[data-mid="${CSS.escape(unreadAnchorId.value)}"]`)
  // 定位未读不是"回到底部"：先解除吸底，图片解码后不会把刚定位的位置又拽到最下面
  stickToBottom.value = false
  node?.scrollIntoView({ block: 'center', behavior: 'auto' })
  if (el) {
    unreadJumpVisible.value = el.scrollHeight - el.scrollTop - el.clientHeight >= 80
  }
  highlightId.value = unreadAnchorId.value
  if (flashTimer) clearTimeout(flashTimer)
  flashTimer = setTimeout(() => {
    highlightId.value = ''
  }, 1600)
}

/** 图片加载后内容变高：仍停在底部才补滚，用户已经上翻读旧消息就不打扰 */
function keepFeedAtBottom(): void {
  if (!stickToBottom.value) return
  const el = scroller.value
  if (el) el.scrollTop = el.scrollHeight
}

/* ---------- 上滑加载更早消息 ---------- */
/** 每页条数，和后端默认页大小保持同一量级 */
const HISTORY_PAGE = 30
const loadingHistory = ref(false)
/** 是否还有更早的消息；mock 模式数据是定长的，直接置 false */
const hasMoreHistory = ref(!USE_MOCK)

/** 滚到顶部附近就补一页更早的消息，合并时保持视觉位置不跳 */
async function loadOlder(): Promise<void> {
  if (USE_MOCK) {
    hasMoreHistory.value = false
    return
  }
  const el = scroller.value
  if (!el || loadingHistory.value || !hasMoreHistory.value) return
  // 本地乐观发送的气泡 id 不是数字（local-xxx），不能当游标
  const oldest = feed.value.find((m) => /^\d+$/.test(m.id))
  if (!oldest) return

  loadingHistory.value = true
  const prevHeight = el.scrollHeight
  const prevTop = el.scrollTop
  try {
    const older = await chatApi.messages(activeId.value, oldest.id, HISTORY_PAGE)
    const ids = new Set(feed.value.map((m) => m.id))
    const fresh = older.filter((m) => !ids.has(m.id))
    // 不足一页说明到头了（后端按 id 倒序取后翻正序，返回里已排除 lastId 本身）
    if (older.length < HISTORY_PAGE) hasMoreHistory.value = false
    if (fresh.length) {
      feed.value.unshift(...fresh)
      await nextTick()
      el.scrollTop = el.scrollHeight - prevHeight + prevTop
    }
  } catch (e) {
    console.warn('[chat] 加载更早消息失败', e)
  } finally {
    loadingHistory.value = false
  }
}

function onFeedScroll(): void {
  const el = scroller.value
  if (!el) return
  const wasAtBottom = stickToBottom.value
  // 距底超过 80px 视为用户主动上翻，后续图片加载不再强制拉回底部
  stickToBottom.value = el.scrollHeight - el.scrollTop - el.clientHeight < 80
  if (stickToBottom.value) {
    unseenBelow.value = 0
    unreadJumpVisible.value = false
    // 自己滑回底部也算看过新消息，和点浮标同一套已读口径
    if (!wasAtBottom) markConversationRead(activeId.value)
  } else if (unreadAnchorId.value) {
    // 只要这个会话还有未读锚点，离开底部就重新给出「回到未读」，不是只给一次
    unreadJumpVisible.value = true
  }
  if (el.scrollTop <= 48) void loadOlder()
}

/* ---------- 未接入操作的统一提示 ---------- */
const notice = ref('')
let noticeTimer: ReturnType<typeof setTimeout> | undefined

function tip(text: string): void {
  notice.value = text
  if (noticeTimer) clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => (notice.value = ''), 2400)
}

/* ---------- 会话内消息搜索 ---------- */
const searchOpen = ref(false)
/** 全局搜索结果里显示"在哪个会话"，直接复用左栏会话名 */
const searchTitles = computed<Record<string, string>>(() =>
  Object.fromEntries(sessionList.value.map((s) => [s.id, s.name])),
)
/** 跳转后短暂高亮的消息 id，用来给用户一个「就是这条」的视觉锚点 */
const highlightId = ref('')
let flashTimer: ReturnType<typeof setTimeout> | undefined

/**
 * 跳到搜索结果里的某条消息。
 * 已加载的直接滚过去；没加载的以目标 id 为游标补一页（后端取 id < lastId 的若干条），
 * 再按「比当前最早一条更早则插前面，否则接在后面」保持全局升序。
 */
async function jumpToMessage(id: string): Promise<void> {
  searchOpen.value = false

  let idx = feed.value.findIndex((m) => m.id === id)
  if (idx < 0 && !USE_MOCK) {
    const numeric = Number(id)
    // 真实消息 id 是数字；mock 用 m-8 这类字符串，命中当前页就无需再按 id 补页
    if (!Number.isFinite(numeric)) return
    try {
      const page = await chatApi.messages(activeId.value, String(numeric + 1), HISTORY_PAGE)
      const known = new Set(feed.value.map((m) => m.id))
      const fresh = page.filter((m) => !known.has(m.id))
      if (fresh.length) {
        const earliest = feed.value.find((m) => /^\d+$/.test(m.id))
        if (!earliest || numeric < Number(earliest.id)) feed.value.unshift(...fresh)
        else feed.value.push(...fresh)
      }
      idx = feed.value.findIndex((m) => m.id === id)
    } catch (e) {
      console.warn('[chat] 定位消息失败', e)
      return
    }
  }
  if (idx < 0) return

  await nextTick()
  const node = scroller.value?.querySelector<HTMLElement>(`[data-mid="${id}"]`)
  // 手动算 scrollTop 在补页后不可靠（offsetTop 依赖 offsetParent 链），滚到视口中间交给浏览器
  node?.scrollIntoView({ block: 'center', behavior: 'auto' })
  highlightId.value = id
  if (flashTimer) clearTimeout(flashTimer)
  flashTimer = setTimeout(() => {
    highlightId.value = ''
  }, 1600)
}

/** 搜索结果跳转：同会话直接定位；跨会话交给 activeId watch，等列表加载完再定位 */
function onSearchJump(id: string, conversationId: string): void {
  if (conversationId && conversationId !== activeId.value) {
    pendingJumpId.value = id
    select(conversationId)
    return
  }
  void jumpToMessage(id)
}

/* ---------- 引用回复 / 右键菜单 ---------- */
/** 正在引用的原消息摘要，非空时输入区顶部显示引用条 */
const quoteTarget = ref<{ id: string; author: string; summary: string } | null>(null)
/** 右键菜单：坐标是客户端坐标，菜单本体 fixed 定位 */
const msgMenu = ref<{ x: number; y: number; msg: ChatMessage } | null>(null)
/** 轻量操作提示（撤回超时、删除被拒这类后端文案），3s 自动收起 */
const actionTip = ref('')
let tipTimer: ReturnType<typeof setTimeout> | undefined

/** 转发：一次可勾多个会话；文本直接转，图片/文件必须带 fileId 重发 */
const forwardOpen = ref(false)
const forwardSource = ref<ChatMessage | null>(null)
const forwardSelected = ref<string[]>([])
const forwardKeyword = ref('')
const forwardSaving = ref(false)
const forwardError = ref('')
const forwardText = computed(() => {
  const m = forwardSource.value
  if (!m) return ''
  if (m.kind === 'text') return (m.text ?? '').trim()
  if (m.kind === 'image') return '[图片]'
  if (m.kind === 'file') return m.fileName ?? '[文件]'
  return ''
})
/** 文本按原文转发；图片/文件必须带 fileId 重发，没落库的本地占位消息不允许假装转发成功 */
const forwardPayload = computed<{
  content: string
  type: 'TEXT' | 'IMAGE' | 'FILE'
  fileId?: string
  fileName?: string
} | null>(() => {
  const m = forwardSource.value
  if (!m || !forwardText.value) return null
  if (m.kind === 'text') return { content: forwardText.value, type: 'TEXT' }
  if (!m.fileId) return null
  if (m.kind === 'file') {
    return { content: m.fileName ?? '[文件]', type: 'FILE', fileId: m.fileId, fileName: m.fileName }
  }
  return { content: '[图片]', type: 'IMAGE', fileId: m.fileId }
})
function canForward(m: ChatMessage): boolean {
  return m.kind === 'text' || Boolean(m.fileId)
}
const forwardCandidates = computed(() => {
  const kw = forwardKeyword.value.trim().toLowerCase()
  return visibleSessions.value
    .filter((s) => !s.icon)
    .filter((s) => (kw ? `${s.name} ${s.preview}`.toLowerCase().includes(kw) : true))
})

function showTip(text: string): void {
  actionTip.value = text
  if (tipTimer) clearTimeout(tipTimer)
  tipTimer = setTimeout(() => {
    actionTip.value = ''
  }, 3000)
}

/** 撤回时限：后端默认 2 分钟（systemConfigService 可配），前端只用来决定菜单项是否出现 */
const RECALL_WINDOW_MS = 2 * 60 * 1000

function canRecall(m: ChatMessage): boolean {
  if (!m.self || m.kind === 'system') return false
  if (!/^\d+$/.test(m.id)) return false
  return Boolean(m.sentAt) && Date.now() - (m.sentAt as number) <= RECALL_WINDOW_MS
}

function canRemove(m: ChatMessage): boolean {
  return Boolean(m.self) && m.kind !== 'system' && /^\d+$/.test(m.id)
}

function openMenu(m: ChatMessage, e: MouseEvent): void {
  // 贴到视口右/下边缘时把菜单往里收，避免被裁掉
  const w = 148
  const h = 196
  msgMenu.value = {
    x: Math.max(8, Math.min(e.clientX, window.innerWidth - w - 8)),
    y: Math.max(8, Math.min(e.clientY, window.innerHeight - h - 8)),
    msg: m,
  }
}

function closeMenu(): void {
  msgMenu.value = null
}

/** feed 里的历史消息是 mapMessage 产出的普通对象，改字段不会重渲染，必须整条替换 */
function patchMessage(id: string, patch: Partial<ChatMessage>): void {
  const idx = feed.value.findIndex((m) => m.id === id)
  if (idx < 0) return
  feed.value[idx] = reactive({ ...feed.value[idx], ...patch })
}

function copyMessage(m: ChatMessage): void {
  const text = m.kind === 'text' ? m.text ?? '' : m.fileName ?? ''
  if (text) void navigator.clipboard?.writeText(text).catch(() => undefined)
  closeMenu()
}

function startReply(m: ChatMessage): void {
  const raw = m.kind === 'text' ? m.text ?? '' : m.kind === 'image' ? '[图片]' : m.fileName ?? '[文件]'
  quoteTarget.value = {
    id: m.id,
    author: m.self ? '我' : m.author || '',
    summary: raw.length > 60 ? `${raw.slice(0, 60)}…` : raw,
  }
  closeMenu()
}

function openForward(m: ChatMessage): void {
  closeMenu()
  if (!canForward(m)) {
    tip('这条消息没有可转发的文件，等对方重发后再试')
    return
  }
  forwardSource.value = m
  forwardSelected.value = []
  forwardKeyword.value = ''
  forwardError.value = ''
  forwardOpen.value = true
}

function toggleForwardTarget(id: string): void {
  const idx = forwardSelected.value.indexOf(id)
  if (idx >= 0) forwardSelected.value.splice(idx, 1)
  else forwardSelected.value.push(id)
}

async function confirmForward(): Promise<void> {
  const payload = forwardPayload.value
  if (!payload || !forwardSelected.value.length || forwardSaving.value) return
  forwardSaving.value = true
  forwardError.value = ''
  const targetIds = [...forwardSelected.value]
  try {
    const results = await Promise.allSettled(
      targetIds.map(async (target) => ({
        target,
        vo: await chatApi.send(target, payload.content, undefined, {
          type: payload.type,
          fileId: payload.fileId,
          fileName: payload.fileName,
        }),
      })),
    )
    const forwardedList: ChatMessage[] = []
    const failedIds: string[] = []
    results.forEach((r, i) => {
      if (r.status === 'rejected') {
        failedIds.push(targetIds[i])
        return
      }
      if (r.value.target === activeId.value) {
        forwardedList.push(reactive(mapMessage({ ...r.value.vo, conversationId: r.value.target })))
      }
    })
    if (forwardedList.length) {
      feed.value.push(...forwardedList)
      await nextTick(scrollToBottom)
    }
    await refreshSessions()
    if (failedIds.length) {
      // 只保留失败的会话供重试，成功的不能二次转发
      forwardSelected.value = failedIds
      forwardError.value = `${failedIds.length} 个会话转发失败，其余已送达；可直接重试失败的会话`
      return
    }
    forwardOpen.value = false
    tip(`已转发到 ${targetIds.length} 个会话`)
  } catch {
    forwardError.value = '转发送失败，原消息还在，可以重试'
  } finally {
    forwardSaving.value = false
  }
}

async function doRecall(m: ChatMessage): Promise<void> {
  closeMenu()
  try {
    await chatApi.recall(m.id)
    patchMessage(m.id, {
      kind: 'system',
      text: '[消息已撤回]',
      fileName: undefined,
      fileSize: undefined,
      fileId: undefined,
      fileUrl: undefined,
      thumbUrl: undefined,
    })
    if (quoteTarget.value?.id === m.id) quoteTarget.value = null
  } catch (e) {
    console.warn('[chat] 撤回失败', e)
    showTip('撤回失败：可能已超过可撤回时间')
  }
}

async function doRemove(m: ChatMessage): Promise<void> {
  closeMenu()
  try {
    await chatApi.removeMessage(m.id)
    patchMessage(m.id, {
      kind: 'system',
      text: '[消息已删除]',
      fileName: undefined,
      fileSize: undefined,
      fileId: undefined,
      fileUrl: undefined,
      thumbUrl: undefined,
    })
    if (quoteTarget.value?.id === m.id) quoteTarget.value = null
  } catch (e) {
    console.warn('[chat] 删除失败', e)
    showTip('删除失败：服务端拒绝了这次操作')
  }
}

// 左栏「搜索」入口带 query 进来；从聊天页内点击时组件不会重新挂载，所以用 watch 而不是 onMounted
watch(
  () => route.query.focus,
  (focus) => {
    if (focus !== 'search') return
    searchOpen.value = true
    void router.replace({ path: '/chat' })
  },
  { immediate: true },
)

// 首次进入直接定位到最新一条，避免露出被输入区裁掉的半条消息
onMounted(async () => {
  rememberSessionMeta(sessionList.value)
  document.addEventListener('click', onDocClick)
  snoozeTimer = window.setInterval(() => {
    nowTick.value = Date.now()
  }, 30_000)
  // 首屏就把 DING 收件箱拉回来，页签角标不用等用户点开
  void loadDings()
  if (USE_MOCK) {
    // mock 也记下当前用户，桌面通知不能把自己发的消息弹出来
    const profile = await authApi.profile().catch(() => null)
    meId.value = profile?.userId ?? ''
    setCurrentUserId(meId.value)
  }
  if (!USE_MOCK) {
    await refreshSessions()
    // 从系统通知点进来时先切到目标会话，消息由 activeId 的 watch 拉取
    const fromPending = await openPendingSession()
    if (!fromPending) feed.value = await fetchMessages(activeId.value)
    // 首屏就把未读@数量拉回来，左侧 tab 角标不必等用户点开
    loadMentions()

    // 当前用户 id 用来判断推送消息归属（WS 报文只带 senderId，没有 isSelf）
    const profile = await authApi.profile().catch(() => null)
    meId.value = profile?.userId ?? ''
    setCurrentUserId(meId.value)
    connState.value = realtime.currentStatus

    let hasConnected = false
    unsubscribers.push(
      realtime.on('status', (payload) => {
        const next = String(payload.status ?? 'closed') as RealtimeStatus
        connState.value = next
        if (next === 'open') {
          // 断线期间的消息只落在库里，本地列表已过期，重连成功后补一次
          if (hasConnected) {
            void refreshSessions()
            // 会话列表只能补预览和红点，当前会话的消息正文要按 seq 补齐
            void fillGap(activeId.value)
          }
          hasConnected = true
        }
      }),
      realtime.on('message', onRemoteMessage),
      realtime.on('ding', onRemoteDing),
      realtime.on('recall', onRemoteRecall),
      realtime.on('update', onRemoteUpdate),
      // 对方已读回执：把自己发的已送达气泡刷成「已读」
      realtime.on('read', onRemoteRead),
      // 大写 MESSAGE 是旧帧格式，只关心 SEND_ACK（发送回执兜底）
      realtime.on('MESSAGE', (frame) => {
        if (String(frame.action ?? '') === 'SEND_ACK') {
          onSendAck((frame.data ?? {}) as Record<string, unknown>)
        }
      }),
    )

    // 连接由 App 全局持有；这里只保证首次进入时有连接，不会重复建连
    const token = getToken()
    if (token) realtime.ensure(token)
    else connState.value = 'closed'
  }

  // 首屏会话列表可能晚于 activeId 的 watch 回来，补一次已读，避免当前会话还挂着未读红点
  const initialUnread = unreadCountOf(activeId.value)
  setupUnreadAnchor(initialUnread)
  markConversationRead(activeId.value)
  void loadMentionables(activeId.value)
  if (unreadAnchorId.value) void jumpToUnread()
  else scrollToBottom()
})

onUnmounted(() => {
  document.removeEventListener('click', onDocClick)
  for (const off of unsubscribers.splice(0)) off()
  if (snoozeTimer) clearInterval(snoozeTimer)
  if (flashTimer) clearTimeout(flashTimer)
  if (noticeTimer) clearTimeout(noticeTimer)
  failedFiles.clear()
  uploadTasks.forEach((c) => c.abort())
  uploadTasks.clear()
  // 不关实时连接：连接由 App 持有，离开聊天页仍要收新消息通知
})

const tab = ref<'all' | 'unread' | 'at'>('all')
const tabs = computed(() => [
  { key: 'all' as const, label: '全部', count: activeSessions.value.length },
  { key: 'unread' as const, label: '未读', count: activeSessions.value.filter((s) => s.unread).length },
  { key: 'at' as const, label: '@我', count: USE_MOCK ? activeSessions.value.filter((s) => s.at).length : mentionItems.value.length },
])

/* ---------- DING 中心 ---------- */
/** 顶栏铃铛是 DING 唯一入口：打开中心，发起 DING 收进中心页头，不再占一个会话筛选 */
const dingCenterOpen = ref(false)
const dingScope = ref<'received' | 'sent'>('received')
const dingItems = ref<DingItem[]>([])
const dingLoading = ref(false)
const dingUnread = ref(0)
const dingCenterError = ref('')

async function loadDings(): Promise<void> {
  dingLoading.value = true
  dingCenterError.value = ''
  try {
    dingItems.value = dingScope.value === 'received' ? await dingApi.received() : await dingApi.sent()
    if (dingScope.value === 'received') dingUnread.value = dingItems.value.filter((d) => !d.isRead).length
  } catch (e) {
    dingCenterError.value = e instanceof Error ? e.message : 'DING 列表加载失败'
  } finally {
    dingLoading.value = false
  }
}

function switchDingScope(scope: 'received' | 'sent'): void {
  if (dingScope.value === scope) return
  dingScope.value = scope
  void loadDings()
}

/** 收到 DING：立刻在收件箱里冒出来，DING 页签角标同步加一 */
function onRemoteDing(frame: Record<string, unknown>): void {
  const payload = (frame.payload ?? frame) as Record<string, unknown>
  const id = String(payload.dingId ?? '')
  if (!id) return
  const item: DingItem = {
    id,
    conversationId: String(payload.conversationId ?? ''),
    content: String(payload.content ?? ''),
    senderName: String(payload.senderName ?? '同事'),
    dingType: String(payload.dingType ?? 'APP'),
    priority: String(payload.priority ?? 'NORMAL'),
    status: 'SENT',
    isRead: false,
    createTime: String(payload.createTime ?? new Date().toISOString()),
    mine: false,
  }
  if (dingItems.value.some((d) => d.id === id)) return
  dingUnread.value += 1
  if (dingScope.value === 'received' && dingCenterOpen.value) dingItems.value.unshift(item)
  tip(`收到 ${item.senderName} 的 DING`)
}

function dingTime(value: string): string {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return `${d.getMonth() + 1}/${d.getDate()} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function dingSessionName(id: string): string {
  return sessionList.value.find((s) => s.id === id)?.name || '相关会话'
}

function dingStatusText(item: DingItem): string {
  if (item.mine) return item.status === 'CONFIRMED' ? '已确认' : '已发出'
  if (item.status === 'CONFIRMED') return '已确认'
  return item.isRead ? '已读' : '待处理'
}

async function openDingConversation(item: DingItem): Promise<void> {
  if (!item.conversationId) {
    tip('这条 DING 没有关联会话')
    return
  }
  if (!item.mine && !item.isRead) {
    item.isRead = true
    dingUnread.value = dingItems.value.filter((d) => !d.mine && !d.isRead).length
    void dingApi.markRead(item.id).catch((e) => console.warn('[ding] 标记已读失败', e))
  }
  pendingSessionId.value = item.conversationId
  await openPendingSession()
}

async function confirmDingItem(item: DingItem): Promise<void> {
  if (item.mine || item.status === 'CONFIRMED') return
  try {
    await dingApi.confirm(item.id)
    item.status = 'CONFIRMED'
    item.isRead = true
    dingUnread.value = dingItems.value.filter((d) => !d.mine && !d.isRead).length
    tip('已确认 DING')
  } catch (e) {
    dingCenterError.value = e instanceof Error ? e.message : '确认失败，请稍后重试'
  }
}

/* ---------- @我 聚合 ---------- */
/** 未读@我的明细列表，后端已带会话名/发送人/解密摘要 */
const mentionItems = ref<MentionItem[]>([])
const mentionLoading = ref(false)

/** 拉未读@我 列表；mock 模式没有后端提及表，直接空列表 */
async function loadMentions(): Promise<void> {
  if (USE_MOCK) {
    mentionItems.value = []
    return
  }
  mentionLoading.value = true
  try {
    mentionItems.value = await mentionApi.unreadItems(100)
  } catch (e) {
    console.warn('[mention] 加载失败', e)
  } finally {
    mentionLoading.value = false
  }
}

function switchTab(key: typeof tab.value): void {
  // 点会话筛选就回消息流，DING 中心不能挂在后台还占着状态
  dingCenterOpen.value = false
  tab.value = key
  if (key === 'at') loadMentions()
}

/** 顶栏铃铛开/关 DING 中心；打开时先回全部会话，避免 @ 面板和中心抢同一块内容区 */
function toggleDingCenter(): void {
  dingCenterOpen.value = !dingCenterOpen.value
  if (!dingCenterOpen.value) return
  tab.value = 'all'
  void loadDings()
}

/** 点某条@我：跳到对应会话，并把这条提及标成已读、从列表里摘掉 */
async function openMention(item: MentionItem): Promise<void> {
  const convId = String(item.conversationId)
  // 会话可能不在当前列表（新建或很久未打开），先补一次列表再跳，避免落到兜底会话
  if (!USE_MOCK && !sessionList.value.some((s) => s.id === convId)) await refreshSessions()
  tab.value = 'all'
  select(convId)
  mentionItems.value = mentionItems.value.filter((m) => m.mentionId !== item.mentionId)
  // 该会话没有其它未读提及了，左侧会话的@角标一起清掉
  if (!mentionItems.value.some((m) => m.conversationId === item.conversationId)) {
    const session = sessionList.value.find((s) => s.id === String(item.conversationId))
    if (session) session.at = false
  }
  try {
    await mentionApi.markMessageRead(item.messageId)
  } catch (e) {
    console.warn('[mention] 标记已读失败', e)
  }
}

/** 聚合列表时间：今天只显示时刻，跨天显示月日 */
function mentionTime(iso?: string | null): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  if (d.toDateString() === now.toDateString()) {
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  }
  return `${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const visibleSessions = computed(() => {
  const all = activeSessions.value
  if (tab.value === 'unread') return all.filter((s) => s.unread)
  if (tab.value === 'at') return all.filter((s) => s.at)
  return all
})

const pinned = computed(() => visibleSessions.value.filter((s) => s.pinned))
const normal = computed(() => visibleSessions.value.filter((s) => !s.pinned))

/** 左栏日期桶：有 lastAt 用真实时间；老数据只有展示文案时按「HH:mm=今天 / 昨天=昨天」兜底 */
function sessionDayBucket(session: Session): 'today' | 'yesterday' | 'earlier' {
  if (session.lastAt) {
    const now = new Date()
    const dayStart = (d: Date): number => new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()
    const diff = Math.round((dayStart(now) - dayStart(new Date(session.lastAt))) / 86_400_000)
    if (diff <= 0) return 'today'
    if (diff === 1) return 'yesterday'
    return 'earlier'
  }
  if (session.time === '昨天') return 'yesterday'
  if (/^\d{1,2}:\d{2}$/.test(session.time)) return 'today'
  return 'earlier'
}

const normalGroups = computed(() => {
  const buckets: Record<'today' | 'yesterday' | 'earlier', { label: string; items: Session[] }> = {
    today: { label: '今天', items: [] },
    yesterday: { label: '昨天', items: [] },
    earlier: { label: '更早', items: [] },
  }
  for (const s of normal.value) buckets[sessionDayBucket(s)].items.push(s)
  return (['today', 'yesterday', 'earlier'] as const)
    .map((key) => ({ key, ...buckets[key] }))
    .filter((g) => g.items.length > 0)
})

function select(id: string) {
  // 从 @/DING 面板点回某个会话，必须回到消息流，不能停在面板
  tab.value = 'all'
  dingCenterOpen.value = false
  // 点进来就等于开始处理，稍后处理状态自动解除，避免会话从列表消失但聊天还开着
  const s = sessionList.value.find((x) => x.id === id)
  if (s?.snoozeUntil) {
    delete s.snoozeUntil
    persistSnooze()
  }
  uiStore.setActiveSession(id)
}

/** 置顶：本地先切，接口失败回滚（pinned 分组由 computed 自动重排） */
async function togglePin(session: Session): Promise<void> {
  const next = !session.pinned
  session.pinned = next
  try {
    await chatApi.pin(session.id, next)
  } catch (e) {
    session.pinned = !next
    console.warn('[chat] 置顶失败', e)
  }
}

/** 免打扰：只影响提醒样式，不改变未读数 */
async function toggleMute(session: Session): Promise<void> {
  const next = !session.muted
  session.muted = next
  try {
    await chatApi.mute(session.id, next)
  } catch (e) {
    session.muted = !next
    console.warn('[chat] 免打扰切换失败', e)
  }
}

/** 标为未读：把处理完的会话重新挂回待办，至少 1 条；打开后会正常清掉 */
async function markUnread(session: Session): Promise<void> {
  if (session.unread) return
  session.unread = 1
  try {
    await chatApi.markUnread(session.id)
    tip(`「${session.name}」已标为未读`)
  } catch (e) {
    session.unread = 0
    console.warn('[chat] 标未读失败', e)
    tip('标未读失败，请稍后重试')
  }
}

function persistSnooze(): void {
  const now = Date.now()
  const map: Record<string, number> = {}
  for (const s of sessionList.value) {
    if (s.snoozeUntil && s.snoozeUntil > now) map[s.id] = s.snoozeUntil
  }
  try {
    localStorage.setItem(SNOOZE_KEY, JSON.stringify(map))
  } catch {
    /* 隐私模式禁写时只保留当前内存状态 */
  }
}

/** 稍后处理：会话先收起来，1 小时后带着未读回来；本地持久化，刷新不丢 */
function snooze(session: Session): void {
  nowTick.value = Date.now()
  session.snoozeUntil = nowTick.value + SNOOZE_MS
  if (!session.unread) session.unread = 1
  persistSnooze()
  if (tab.value !== 'all') {
    tab.value = 'all'
    dingCenterOpen.value = false
  }
  tip(`「${session.name}」1 小时后提醒`)
}

function wakeSnoozed(session: Session): void {
  delete session.snoozeUntil
  persistSnooze()
  tip(`「${session.name}」已恢复`)
}

function snoozeLeft(session: Session): string {
  const mins = Math.max(1, Math.ceil(((session.snoozeUntil ?? 0) - nowTick.value) / 60_000))
  return `${mins} 分钟后`
}

/* ---------- 会话「更多」菜单：全部走真实接口 ---------- */
const moreOpen = ref(false)

async function pinActive(): Promise<void> {
  moreOpen.value = false
  await togglePin(activeSession.value)
  tip(activeSession.value.pinned ? '已置顶会话' : '已取消置顶')
}

async function muteActive(): Promise<void> {
  moreOpen.value = false
  await toggleMute(activeSession.value)
  tip(activeSession.value.muted ? '已开启消息免打扰' : '已关闭消息免打扰')
}

/** 清掉当前会话未读：本地先归零，接口失败再刷会话列表兜底 */
async function markActiveRead(): Promise<void> {
  moreOpen.value = false
  const s = activeSession.value
  const prev = s.unread
  s.unread = 0
  try {
    await chatApi.markRead(s.id)
    tip('已标记本会话全部已读')
  } catch (e) {
    s.unread = prev
    console.warn('[chat] 标记已读失败', e)
    tip('标记已读失败，请稍后重试')
  }
}

async function copyActiveId(): Promise<void> {
  moreOpen.value = false
  try {
    await navigator.clipboard.writeText(String(activeSession.value.id))
    tip('会话编号已复制')
  } catch {
    tip(`会话编号：${activeSession.value.id}`)
  }
}

function onDocClick(e: MouseEvent): void {
  if (!moreOpen.value) return
  if (!(e.target as HTMLElement | null)?.closest('.more-wrap')) moreOpen.value = false
}

/** 同一个人连续发的消息折叠展示：不重复头像与昵称，只保留气泡 */
function condense(index: number): boolean {
  const cur = feed.value[index]
  const prev = feed.value[index - 1]
  if (!cur || !prev) return false
  if (cur.kind === 'system' || prev.kind === 'system') return false
  // 跨天后的第一条要重新露头像和昵称，不能接着上一天折叠
  if (showDateDivider(index)) return false
  return Boolean(cur.author) && cur.author === prev.author && Boolean(cur.self) === Boolean(prev.self)
}

/** 消息所属自然日；没有时间戳的 mock 数据统一按今天算 */
function messageDayOf(message: ChatMessage): string {
  const ts = Number(message.sentAt)
  const d = new Date(Number.isFinite(ts) && ts > 0 ? ts : Date.now())
  return `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`
}

/** 跨天时插一条日期分隔，翻历史不会把上周的消息误读成今天 */
function showDateDivider(index: number): boolean {
  if (index <= 0) return true
  const cur = feed.value[index]
  const prev = feed.value[index - 1]
  if (!cur || !prev) return false
  return messageDayOf(cur) !== messageDayOf(prev)
}

function dateLabelOf(message: ChatMessage): string {
  const ts = Number(message.sentAt)
  if (!Number.isFinite(ts) || ts <= 0) return `今天 ${TODAY.weekday}`
  const d = new Date(ts)
  const now = new Date()
  const dayStart = (x: Date): number => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime()
  const diff = Math.round((dayStart(now) - dayStart(d)) / 86_400_000)
  if (diff === 0) return '今天'
  if (diff === 1) return '昨天'
  if (d.getFullYear() === now.getFullYear()) return `${d.getMonth() + 1}月${d.getDate()}日`
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
}

let seq = 100
/** 当前会话可 @ 的成员：切会话时异步换池，输入区不阻塞；单聊不显示 @ 选择 */
const mentionableUsers = ref<MentionableUser[]>([])
let mentionableSeq = 0

async function loadMentionables(id: string): Promise<void> {
  const seq = ++mentionableSeq
  const group = Boolean(sessionList.value.find((s) => s.id === id)?.group)
  if (!group) {
    mentionableUsers.value = []
    return
  }
  try {
    const list = await mentionApi.users(id)
    if (seq !== mentionableSeq || activeId.value !== id) return
    mentionableUsers.value = list
  } catch (e) {
    if (seq !== mentionableSeq) return
    mentionableUsers.value = []
    console.warn('[chat] 加载可提及成员失败', e)
  }
}

/** 当前会话的草稿正文，与 Composer 双向绑定，延迟 600ms 落库 */
const draftText = ref('')
let draftTimer: number | undefined

function onDraftInput(text: string): void {
  // 记下输入时的会话：防抖回调触发时用户可能已经切走，草稿必须存回原会话
  const conversationId = activeId.value
  draftText.value = text
  const session = sessionList.value.find((s) => s.id === conversationId)
  if (session) {
    session.draftText = text
    session.draft = text.trim().length > 0
  }

  window.clearTimeout(draftTimer)
  draftTimer = window.setTimeout(() => {
    if (USE_MOCK) return
    chatApi.saveDraft(conversationId, text).catch(() => undefined)
  }, 600)
}


/** clientMsgId → 乐观气泡，服务端 SEND_ACK 到达时可纠正弱网下的"发送失败" */
const pendingSends = new Map<string, ChatMessage>()

/** 上传/发送失败的文件消息：保留原始 File 供「重试」直接重发，不用用户再选一遍 */
interface FailedFilePayload {
  file: File
  mode: 'image' | 'file'
  replyTo?: ChatMessage['replyTo']
}
const failedFiles = new Map<string, FailedFilePayload>()
/** 上传中的 AbortController：按本地气泡 id 存，点取消能真断 XHR，不只是改 UI */
const uploadTasks = new Map<string, AbortController>()

async function send(text: string, mentions: MentionableUser[] = []) {
  const clientMsgId = `c-${Date.now()}-${seq++}`
  // 发送期间用户可能切会话：会话 id 必须在这里锁定，await 之后再读 activeId 会发错人
  const conversationId = activeId.value
  if (!conversationId) return
  // 引用只认服务端已落库的消息 id：本地未回填的 tmp-id 发给后端会找不到原消息；mock 下放开以便验收
  const replyTo =
    quoteTarget.value && (USE_MOCK || /^\d+$/.test(quoteTarget.value.id)) ? quoteTarget.value : null
  // 必须先 reactive 再入列：直接改普通对象字段不会触发重渲染（气泡会永远停在"发送中"）
  const optimistic = reactive<ChatMessage>({
    id: `tmp-${clientMsgId}`,
    sessionId: conversationId,
    author: '我',
    self: true,
    kind: 'text',
    text,
    time: '刚刚',
    sentAt: Date.now(),
    replyTo: replyTo ? { ...replyTo } : undefined,
    read: '发送中',
  })
  feed.value.push(optimistic)
  rememberLocalMessage(optimistic)
  touchSessionAfterSend(optimistic)
  nextTick(scrollToBottom)
  if (USE_MOCK) {
    optimistic.read = '送达'
    quoteTarget.value = null
    return
  }

  pendingSends.set(clientMsgId, optimistic)
  const mentionUserIds = mentions
    .map((m) => Number(m.userId))
    .filter((id) => Number.isFinite(id) && id > 0)
  try {
    // 用服务端返回的 VO 校正本地气泡：临时 id → 真实 id，时间以服务端为准
    const vo = await chatApi.send(conversationId, text, clientMsgId, {
      replyToMessageId: replyTo?.id,
      ...(mentionUserIds.length ? { mentionInfo: { userIds: mentionUserIds } } : {}),
    })
    const real = mapMessage({ ...vo, conversationId })
    if (real.id) optimistic.id = real.id
    if (real.time) optimistic.time = real.time
    if (real.sentAt) optimistic.sentAt = real.sentAt
    if (real.replyTo) optimistic.replyTo = real.replyTo
    optimistic.read = '送达'
    touchSessionAfterSend(optimistic)
    quoteTarget.value = null
  } catch (e) {
    console.warn('[chat] 发送失败', e)
    optimistic.read = '发送失败'
  } finally {
    // ACK 兜底窗口留 30s，防止 Map 无限增长
    window.setTimeout(() => pendingSends.delete(clientMsgId), 30000)
  }
}

/** 失败的文本消息原地重试：先摘掉失败气泡，再按原内容重走一次发送 */
function retryMessage(message: ChatMessage): void {
  if (!message.self || message.read !== '发送失败') return
  const failed = failedFiles.get(message.id)
  if (failed) {
    const index = feed.value.findIndex((m) => m.id === message.id)
    if (index >= 0) feed.value.splice(index, 1)
    failedFiles.delete(message.id)
    quoteTarget.value = failed.replyTo ? { id: failed.replyTo.id, author: failed.replyTo.author, summary: failed.replyTo.summary } : null
    void onPickFile(failed.file, failed.mode)
    return
  }
  const text = message.text?.trim() ?? ''
  if (message.kind !== 'text' || !text) {
    showTip('文件消息请重新选择文件发送')
    return
  }
  const index = feed.value.findIndex((m) => m.id === message.id)
  if (index >= 0) feed.value.splice(index, 1)
  quoteTarget.value = message.replyTo ? { ...message.replyTo } : null
  void send(text)
}

/* ---------- 图片 / 文件消息 ---------- */

/** 图片查看器地址，空串表示关闭 */
const viewerSrc = ref('')

/**
 * 选文件后先落一个本地气泡（图片用 objectURL 立刻可见），再上传 → 发消息 → 用服务端 VO 校正。
 * 上传失败的气泡留在列表里标「发送失败」，用户能看到自己刚才选了哪个文件。
 */
async function onPickFile(file: File, mode: 'image' | 'file'): Promise<void> {
  const convId = activeId.value
  if (!convId) return
  // 后端 multipart 单文件上限 10MB，超了先提示，别把大文件传上去等 500
  if (file.size > 10 * 1024 * 1024) {
    tip(`${mode === 'image' ? '图片' : '文件'}不能超过 10 MB`)
    return
  }
  const isImage = mode === 'image' && file.type.startsWith('image/')
  const localUrl = isImage ? URL.createObjectURL(file) : undefined
  const clientMsgId = `c-${Date.now()}-${seq++}`
  // 取消上传要把左栏预览恢复成上一条，不能留下一个不存在的文件摘要
  const sessionBefore = sessionList.value.find((s) => s.id === convId)
  const prevSummary = sessionBefore
    ? { preview: sessionBefore.preview, subtitle: sessionBefore.subtitle, time: sessionBefore.time }
    : null
  // 引用只认服务端已落库的消息 id：本地未回填的 tmp-id 发给后端会找不到原消息
  // 引用只认服务端已落库消息 id；mock 下保留 m-* id，方便验收整条引用链路
  const replyTo =
    quoteTarget.value && (USE_MOCK || /^\d+$/.test(quoteTarget.value.id)) ? quoteTarget.value : null
  const optimistic = reactive<ChatMessage>({
    id: `tmp-${clientMsgId}`,
    sessionId: convId,
    author: '我',
    self: true,
    kind: isImage ? 'image' : 'file',
    fileName: file.name,
    fileSize: file.size < 1024 ? `${file.size} B` : `${Math.round(file.size / 1024)} KB`,
    fileType: isImage ? undefined : fileKindOfName(file.name),
    fileUrl: localUrl,
    thumbUrl: localUrl,
    uploading: true,
    uploadProgress: 0,
    time: '刚刚',
    sentAt: Date.now(),
    replyTo: replyTo ? { ...replyTo } : undefined,
    read: '',
  })
  feed.value.push(optimistic)
  rememberLocalMessage(optimistic)
  touchSessionAfterSend(optimistic)
  nextTick(scrollToBottom)
  const localId = optimistic.id
  const controller = new AbortController()
  uploadTasks.set(localId, controller)

  try {
    const up = await fileApi.upload(file, {
      signal: controller.signal,
      onProgress: (p) => {
        optimistic.uploadProgress = p
      },
    })
    uploadTasks.delete(localId)
    optimistic.uploading = false
    optimistic.uploadProgress = 100
    optimistic.read = '发送中'
    // 文件消息的 content 传文件名：后端 ImMessageSendRequest.content 是 @NotBlank
    const vo = await chatApi.send(convId, up.fileName, clientMsgId, {
      type: isImage ? 'IMAGE' : 'FILE',
      fileId: up.fileId,
      fileName: up.fileName,
      fileSize: up.fileSize,
      replyToMessageId: replyTo?.id,
    })
    const real = mapMessage({ ...vo, conversationId: convId })
    if (real.id) optimistic.id = real.id
    if (real.time) optimistic.time = real.time
    if (real.fileId) optimistic.fileId = real.fileId
    if (real.fileSize) optimistic.fileSize = real.fileSize
    if (real.fileUrl) {
      optimistic.fileUrl = real.fileUrl
      // 服务端没生成缩略图时，thumbnail 字段要跟着指向现签地址，
      // 否则气泡会一直停留在本地 blob:（本地预览被回收后就成了裂图）
      optimistic.thumbUrl = real.thumbUrl ?? real.fileUrl
    }
    optimistic.uploading = false
    optimistic.read = '送达'
    if (real.sentAt) optimistic.sentAt = real.sentAt
    if (real.replyTo) optimistic.replyTo = real.replyTo
    touchSessionAfterSend(optimistic)
    failedFiles.delete(localId)
    quoteTarget.value = null
  } catch (e) {
    uploadTasks.delete(localId)
    if (e instanceof UploadCanceledError) {
      const idx = feed.value.findIndex((m) => m.id === localId)
      if (idx >= 0) feed.value.splice(idx, 1)
      forgetLocalMessage(optimistic)
      failedFiles.delete(localId)
      // 左栏摘要只回滚到取消前那一条，期间又发了别的消息就不动，避免把新消息摘要冲掉
      if (sessionBefore && prevSummary && sessionBefore.preview === previewOfMessage(optimistic)) {
        sessionBefore.preview = prevSummary.preview
        sessionBefore.subtitle = prevSummary.subtitle
        sessionBefore.time = prevSummary.time
      }
      if (localUrl) URL.revokeObjectURL(localUrl)
      return
    }
    console.warn('[chat] 文件发送失败', e)
    optimistic.uploading = false
    optimistic.read = '发送失败'
    failedFiles.set(localId, { file, mode, replyTo: replyTo ?? undefined })
  } finally {
    // 只有当气泡已经换用服务端地址后才回收本地 objectURL；
    // 否则气泡仍在引用 blob，回收会让图片立刻裂成 ERR_FILE_NOT_FOUND
    if (localUrl && optimistic.fileUrl && optimistic.fileUrl !== localUrl) {
      const stale = localUrl
      window.setTimeout(() => URL.revokeObjectURL(stale), 5000)
    }
  }
}

function cancelUpload(m: ChatMessage): void {
  if (!m.uploading) return
  const controller = uploadTasks.get(m.id)
  if (controller) controller.abort()
}

function openImage(m: ChatMessage): void {
  const src = m.fileUrl ?? m.thumbUrl
  if (src) viewerSrc.value = src
}

function closeViewer(): void {
  viewerSrc.value = ''
}

/** 预签名地址过期会 403/404，图片 onerror 时重签一次；再失败就清掉地址退回占位图 */
async function refreshImage(m: ChatMessage): Promise<void> {
  if (!m.fileId) {
    m.fileUrl = undefined
    m.thumbUrl = undefined
    return
  }
  try {
    const fresh = await fileApi.previewUrl(m.fileId)
    if (!fresh) throw new Error('重签为空')
    m.fileUrl = fresh
    m.thumbUrl = fresh
  } catch (e) {
    console.warn('[chat] 图片地址刷新失败', e)
    m.fileUrl = undefined
    m.thumbUrl = undefined
  }
}

/**
 * 下载：用带 Authorization 头的 fetch 取二进制再触发本地下载。
 * 原因：/api/im/file/download/{id} 被 Spring Security 拦在 controller 前，
 * URL 上挂 ?token= 拿不到登录态（返回 401）；预签名直链又是跨域的，
 * a[download] 会被浏览器忽略变成新开标签。fetch + Blob 是唯一既能带鉴权又能落到本地文件的路径。
 */
async function downloadFile(m: ChatMessage): Promise<void> {
  if (USE_MOCK) return
  if (!m.fileId) {
    if (m.fileUrl) window.open(m.fileUrl, '_blank', 'noopener')
    return
  }
  try {
    const token = getToken()
    const resp = await fetch(`/api/im/file/download/${m.fileId}`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    })
    if (!resp.ok) throw new Error(`下载失败（HTTP ${resp.status}）`)
    const blob = await resp.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = m.fileName || 'file'
    a.click()
    window.setTimeout(() => URL.revokeObjectURL(url), 10000)
  } catch (e) {
    console.warn('[chat] 下载失败，回退直链', e)
    if (m.fileUrl) window.open(m.fileUrl, '_blank', 'noopener')
  }
}

/**
 * 服务端 SEND_ACK：{type:"MESSAGE", action:"SEND_ACK", data:{msgId, seq, timestamp, clientMsgId}}
 * HTTP 超时但消息已落库时，把气泡的"发送失败"纠正回"送达"
 */
function onSendAck(data: Record<string, unknown>): void {
  const clientMsgId = String(data.clientMsgId ?? '')
  if (!clientMsgId) return
  const optimistic = pendingSends.get(clientMsgId)
  if (!optimistic) return
  const msgId = String(data.msgId ?? '')
  if (msgId) optimistic.id = msgId
  optimistic.read = '送达'
  pendingSends.delete(clientMsgId)
}

/* ---------- 已读回执 ---------- */
/**
 * 对方读了我的消息：read 帧是平铺结构 {type:'read', conversationId, lastReadMessageId, userId}
 * 只处理当前会话、且不是自己触发的（自己进会话也会广播一条 userId=自己 的 read）
 * 群聊按「有人读到这条」近似显示「已读」，不细分到人头
 */
function onRemoteRead(frame: Record<string, unknown>): void {
  const convId = String(frame.conversationId ?? '')
  if (!convId || convId !== activeId.value) return
  const readerId = String(frame.userId ?? '')
  if (readerId && readerId === meId.value) return

  const lastReadId = Number(frame.lastReadMessageId ?? 0)
  const lastSelf = [...feed.value].reverse().find((m) => m.self)
  let changed = false
  for (const m of feed.value) {
    if (!m.self || m.read === '已读' || m.read === '发送失败') continue
    // 没有 lastReadMessageId 时只兜底标最新一条自己的消息，避免把全历史都刷成已读
    const hit = lastReadId > 0 ? Number.isFinite(Number(m.id)) && Number(m.id) <= lastReadId : m === lastSelf
    if (hit) {
      m.read = '已读'
      changed = true
    }
  }
  if (changed && !USE_MOCK) {
    // 本地已读状态不落库，切走再回来会退回「送达」，属已知限制
    console.debug('[chat] 收到已读回执', convId, lastReadId)
  }
}

/* ---------- DING ---------- */
const dingOpen = ref(false)
const dingText = ref('')
const dingSending = ref(false)
const dingError = ref('')

function openDing(): void {
  dingText.value = ''
  dingError.value = ''
  dingOpen.value = true
}

async function sendDing(): Promise<void> {
  if (dingSending.value) return
  dingError.value = ''
  if (!dingText.value.trim()) {
    dingError.value = '请填写 DING 内容'
    return
  }
  dingSending.value = true
  try {
    await dingApi.send({ conversationId: activeSession.value.id, content: dingText.value, dingType: 'APP' })
    dingOpen.value = false
    tip('DING 已发送给本会话全部成员')
    void loadDings()
  } catch (e) {
    dingError.value = e instanceof Error ? e.message : 'DING 发送失败，请稍后重试'
  } finally {
    dingSending.value = false
  }
}

/* 新建会话 */
interface CreateUser {
  id: string
  name: string
  dept: string
}

const createOpen = ref(false)
const createType = ref<'PRIVATE' | 'GROUP'>('PRIVATE')
const createUsers = ref<CreateUser[]>([])
const createSelected = ref<string[]>([])
const createKeyword = ref('')
const createGroupName = ref('')
const createLoading = ref(false)
const createSaving = ref(false)
const createError = ref('')

const filteredCreateUsers = computed(() => {
  const keyword = createKeyword.value.trim().toLowerCase()
  if (!keyword) return createUsers.value
  return createUsers.value.filter(
    (u) => u.name.toLowerCase().includes(keyword) || u.dept.toLowerCase().includes(keyword),
  )
})

const canCreate = computed(() => {
  if (createSaving.value) return false
  if (createType.value === 'PRIVATE') return createSelected.value.length === 1
  return Boolean(createGroupName.value.trim()) && createSelected.value.length > 0
})

function setCreateType(type: 'PRIVATE' | 'GROUP') {
  if (createType.value === type) return
  createType.value = type
  createSelected.value = []
  createError.value = ''
}

async function openCreate() {
  createOpen.value = true
  createError.value = ''
  createType.value = 'PRIVATE'
  createKeyword.value = ''
  createGroupName.value = ''
  createSelected.value = []
  if (createUsers.value.length) return
  createLoading.value = true
  try {
    const raw = await contactApi.users()
    const seen = new Set<string>()
    const people: CreateUser[] = []
    for (const u of raw) {
      const id = String(u.userId ?? u.id ?? '')
      if (!id || seen.has(id)) continue
      seen.add(id)
      people.push({
        id,
        name: u.nickName ?? u.nickname ?? u.userName ?? '未命名成员',
        dept: u.deptName ?? u.departmentName ?? '',
      })
    }
    createUsers.value = people
    if (!people.length) createError.value = '通讯录暂无成员，无法发起会话'
  } catch (e) {
    console.warn('[chat] 加载通讯录失败', e)
    createError.value = '成员加载失败，请检查服务端后重试'
  } finally {
    createLoading.value = false
  }
}

function toggleCreateUser(id: string) {
  if (createType.value === 'PRIVATE') {
    createSelected.value = [id]
    return
  }
  createSelected.value = createSelected.value.includes(id)
    ? createSelected.value.filter((x) => x !== id)
    : [...createSelected.value, id]
}

async function submitCreate() {
  if (!canCreate.value) return
  createError.value = ''
  createSaving.value = true
  try {
    const input: CreateConversationInput =
      createType.value === 'PRIVATE'
        ? { type: 'PRIVATE', targetId: createSelected.value[0] }
        : { type: 'GROUP', groupName: createGroupName.value.trim(), memberIds: createSelected.value }
    const created = await chatApi.create(input)
    if (!sessionList.value.some((s) => s.id === created.id)) sessionList.value.unshift(created)
    tab.value = 'all'
    select(created.id)
    createOpen.value = false
    tip(createType.value === 'PRIVATE' ? `已打开与「${created.name}」的会话` : `已创建群聊「${created.name}」`)
  } catch (e) {
    createError.value = e instanceof Error ? e.message : '创建会话失败，请稍后重试'
  } finally {
    createSaving.value = false
  }
}

/* 右侧信息面板 */
const infoOpen = ref(false)
const infoMembers = ref<ConversationMember[]>([])
const infoLoading = ref(false)
const infoError = ref('')

/** 群成员数优先用刚拉到的成员列表，其次用会话接口自带计数；都拿不到就写「群聊」，不显示 undefined 或假人数 */
const activeMemberLabel = computed(() => {
  if (!activeSession.value.group) return '单聊'
  const count = infoMembers.value.length || activeSession.value.members
  return count ? `${count} 人` : '群聊'
})

async function loadInfoMembers(): Promise<void> {
  infoError.value = ''
  if (!activeSession.value.group) {
    infoMembers.value = []
    return
  }
  infoLoading.value = true
  try {
    infoMembers.value = await chatApi.members(activeId.value)
  } catch (e) {
    infoError.value = e instanceof Error ? e.message : '成员加载失败'
  } finally {
    infoLoading.value = false
  }
}

watch(infoOpen, (open) => {
  if (open && !infoMembers.value.length) void loadInfoMembers()
})
watch(activeId, () => {
  infoMembers.value = []
  void loadInfoMembers()
})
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
          <input type="text" placeholder="搜索会话、消息…" aria-label="搜索会话" @focus="searchOpen = true" />
        </div>
        <button class="add" type="button" aria-label="新建会话" @click="openCreate">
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
          :aria-pressed="tab === t.key"
          @click="switchTab(t.key)"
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
            @open="select(s.id)"
            @toggle-pin="togglePin"
            @toggle-mute="toggleMute"
            @mark-unread="markUnread"
            @snooze="snooze"
          />
        </div>
        <div v-for="g in normalGroups" :key="g.key" class="group">
          <div class="group-title">{{ g.label }} ({{ g.items.length }})</div>
          <SessionItem
            v-for="s in g.items"
            :key="s.id"
            :session="s"
            :active="s.id === activeId"
            @open="select(s.id)"
            @toggle-pin="togglePin"
            @toggle-mute="toggleMute"
            @mark-unread="markUnread"
            @snooze="snooze"
          />
        </div>
        <div v-if="tab === 'all' && snoozedSessions.length" class="group snooze-group">
          <div class="group-title">稍后处理 ({{ snoozedSessions.length }})</div>
          <div v-for="s in snoozedSessions" :key="s.id" class="snooze-row">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M12 7v5l3.5 2" />
            </svg>
            <span class="snooze-name ellipsis">{{ s.name }}</span>
            <span class="snooze-left">{{ snoozeLeft(s) }}</span>
            <button class="snooze-wake" type="button" @click="wakeSnoozed(s)">恢复</button>
          </div>
        </div>

        <!-- 会话列表状态：加载 / 失败 / 真空，都不拿演示种子充数 -->
        <p v-if="sessionsLoading && !activeSessions.length" class="list-empty">正在加载会话…</p>
        <p v-else-if="sessionsError && !activeSessions.length" class="list-empty">{{ sessionsError }}</p>
        <p v-else-if="!activeSessions.length && !snoozedSessions.length && !sessionsLoading" class="list-empty">
          暂无会话
        </p>
      </div>
    </aside>

    <!-- L3 聊天主区 -->
    <section class="l3-main">
      <div v-if="connState !== 'open'" class="conn-banner">
        <span class="conn-dot" />
        {{ connState === 'connecting' ? '正在连接实时通道…' : '实时连接已断开，正在自动重连…' }}
      </div>
      <header class="chat-header">
        <div class="head-inner">
          <div class="head-left">
            <DAvatar
              :name="activeSession.name"
              :src="activeSession.avatar"
              :square="activeSession.group"
              :size="40"
              class="head-avatar"
              ring
            />
            <div class="head-main">
              <h1>{{ activeSession.name }}</h1>
              <span class="head-sub">
                {{ activeSession.group ? activeMemberLabel : '单聊' }}
                <template v-if="!activeSession.group">
                  <span class="dot" :class="{ off: !activeSession.online }" />
                  {{ activeSession.online ? '在线' : '离线' }}
                </template>
              </span>
            </div>
          </div>
          <div class="head-actions">
            <button
              v-if="unreadJumpVisible"
              class="unread-jump"
              type="button"
              aria-label="回到第一条未读"
              @click="jumpToUnread"
            >
              <span class="unread-jump__dot" aria-hidden="true" />
              回到未读
            </button>
            <button
            class="icon-btn"
            :class="{ active: searchOpen }"
            type="button"
            aria-label="搜索聊天记录"
            @click="searchOpen = !searchOpen"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="11" cy="11" r="8" /><path d="M21 21l-4.35-4.35" />
            </svg>
          </button>
          <button
            class="icon-btn ding"
            :class="{ active: dingCenterOpen }"
            type="button"
            aria-label="DING 中心"
            @click="toggleDingCenter"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0" />
            </svg>
            <span v-if="dingUnread" class="ding-badge">{{ dingUnread > 99 ? '99+' : dingUnread }}</span>
          </button>
          <button class="icon-btn" type="button" :aria-label="activeSession.group ? '群信息' : '联系人信息'" @click="infoOpen = !infoOpen">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="9" cy="7" r="4" /><path d="M23 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8M3 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2" />
            </svg>
          </button>
          <span class="more-wrap">
            <button
              class="icon-btn"
              :class="{ active: moreOpen }"
              type="button"
              aria-label="更多"
              :aria-expanded="moreOpen"
              @click.stop="moreOpen = !moreOpen"
            >
              <svg viewBox="0 0 24 24" fill="currentColor">
                <circle cx="5" cy="12" r="1.6" /><circle cx="12" cy="12" r="1.6" /><circle cx="19" cy="12" r="1.6" />
              </svg>
            </button>
            <div v-if="moreOpen" class="more-menu" role="menu" aria-label="会话操作">
              <button type="button" role="menuitem" @click="pinActive">
                {{ activeSession.pinned ? '取消置顶' : '置顶会话' }}
              </button>
              <button type="button" role="menuitem" @click="muteActive">
                {{ activeSession.muted ? '关闭免打扰' : '消息免打扰' }}
              </button>
              <button type="button" role="menuitem" @click="markActiveRead">标记全部已读</button>
              <button type="button" role="menuitem" @click="copyActiveId">复制会话编号</button>
            </div>
          </span>
          </div>
        </div>
      </header>

      <!-- @我：所有会话的未读提及聚合成一条时间线，不必逐个会话翻 -->
      <div v-if="tab === 'at'" class="mention-panel">
        <header class="mention-head">
          <h2>@我的消息</h2>
          <span class="mention-sub">
            {{ mentionItems.length ? `${mentionItems.length} 条未读，点开即标已读` : '全部已处理' }}
          </span>
        </header>
        <div v-if="mentionLoading" class="mention-empty">加载中…</div>
        <div v-else-if="!mentionItems.length" class="mention-empty">暂无未读的 @ 你的消息</div>
        <div v-else class="mention-list">
          <button
            v-for="mi in mentionItems"
            :key="mi.mentionId"
            class="mention-row"
            type="button"
            @click="openMention(mi)"
          >
            <DAvatar :name="mi.senderName || '?'" size="md" />
            <div class="mention-body">
              <div class="mention-top">
                <span class="mention-session">{{ mi.conversationName || '会话' }}</span>
                <span class="mention-time">{{ mentionTime(mi.createTime) }}</span>
              </div>
              <div class="mention-text">
                <span class="mention-user">{{ mi.senderName || '有人' }}</span>：{{ mi.content }}
              </div>
            </div>
          </button>
        </div>
      </div>

      <div v-else-if="dingCenterOpen" class="ding-panel">
        <header class="ding-head">
          <h2>DING 中心</h2>
          <span class="ding-sub">
            {{ dingScope === 'received' ? (dingUnread ? `${dingUnread} 条待处理` : '全部已处理') : '我发出的 DING' }}
          </span>
          <div class="ding-actions">
            <button class="ding-new" type="button" @click="openDing">发起 DING</button>
            <button class="ding-back" type="button" @click="dingCenterOpen = false">关闭</button>
          </div>
        </header>
        <div class="ding-scope" role="tablist" aria-label="DING 收发范围">
          <button
            type="button"
            role="tab"
            :aria-selected="dingScope === 'received'"
            :class="{ on: dingScope === 'received' }"
            @click="switchDingScope('received')"
          >
            我收到
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="dingScope === 'sent'"
            :class="{ on: dingScope === 'sent' }"
            @click="switchDingScope('sent')"
          >
            我发出
          </button>
        </div>
        <div v-if="dingCenterError" class="ding-empty" role="alert">{{ dingCenterError }}</div>
        <div v-else-if="dingLoading" class="ding-empty">加载中…</div>
        <div v-else-if="!dingItems.length" class="ding-empty">
          {{ dingScope === 'received' ? '暂时没有需要处理的 DING' : '还没有发出过 DING' }}
        </div>
        <div v-else class="ding-list">
          <article v-for="item in dingItems" :key="item.id" class="ding-row" :class="{ unread: !item.isRead && !item.mine }">
            <span v-if="!item.isRead && !item.mine" class="ding-dot" aria-label="未读" />
            <DAvatar :name="item.mine ? '我' : item.senderName" size="md" />
            <div class="ding-body">
              <div class="ding-top">
                <span class="ding-sender">{{ item.mine ? '我' : item.senderName }}</span>
                <span class="ding-time">{{ dingTime(item.createTime) }}</span>
              </div>
              <p class="ding-text">{{ item.content }}</p>
              <div class="ding-foot">
                <span class="ding-meta">{{ dingSessionName(item.conversationId) }} · {{ dingStatusText(item) }}</span>
                <span v-if="item.priority === 'URGENT'" class="ding-tag">紧急</span>
                <button
                  v-if="!item.mine && item.status !== 'CONFIRMED'"
                  class="ding-confirm"
                  type="button"
                  @click="confirmDingItem(item)"
                >
                  确认
                </button>
                <button class="ding-open" type="button" @click="openDingConversation(item)">打开会话</button>
              </div>
            </div>
          </article>
        </div>
      </div>

      <div v-else class="feed-area">
        <div ref="scroller" class="feed" role="log" aria-live="polite" @scroll.passive="onFeedScroll">
          <div class="feed-inner">
            <div v-if="feed.length" class="spacer" />
            <div v-if="loadingHistory" class="history-tip">正在加载更早的消息…</div>
            <div v-else-if="!feed.length" class="feed-empty">
              <span class="feed-empty__icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M21 11.5a8.4 8.4 0 0 1-9 8.4 8.9 8.9 0 0 1-3.9-.9L3 20.5l1.5-4.2A8.4 8.4 0 0 1 12 3.5a8.4 8.4 0 0 1 9 8z" />
                </svg>
              </span>
              <p>还没有消息</p>
              <span>发条消息，开始和 {{ activeSession.name }} 对话</span>
            </div>
            <template v-else>
              <template v-for="(m, i) in feed" :key="m.id">
                <div v-if="showDateDivider(i)" class="date-divider">{{ dateLabelOf(m) }}</div>
                <div v-if="unreadAnchorId && m.id === unreadAnchorId" class="unread-divider">
                  <span>以下为新消息</span>
                </div>
                <MessageBubble
                  :class="{ 'jump-flash': highlightId === m.id }"
                  :data-mid="m.id"
                  :message="m"
                  :compact="condense(i)"
                  @open-image="openImage"
                  @download="downloadFile"
                  @refresh-image="refreshImage"
                  @image-loaded="keepFeedAtBottom"
                  @menu="openMenu"
                  @reply="startReply"
                  @forward="openForward"
                  @jump-quote="jumpToMessage"
                  @retry="retryMessage"
                  @cancel-upload="cancelUpload"
                />
              </template>
            </template>
          </div>
        </div>
        <button
          v-if="unseenBelow"
          class="new-msg-pill"
          type="button"
          aria-label="跳到最新消息"
          @click="scrollToBottom"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true">
            <path d="M12 5v14M6 11l6 6 6-6" />
          </svg>
          {{ unseenBelow > 99 ? '99+' : unseenBelow }} 条新消息
        </button>
      </div>

      <div v-if="actionTip" class="action-tip">{{ actionTip }}</div>

      <Composer
        v-if="tab !== 'at' && !dingCenterOpen"
        :draft="draftText"
        :reply-to="quoteTarget"
        :mentionables="mentionableUsers"
        @update:draft="onDraftInput"
        @clear-reply="quoteTarget = null"
        @send="send"
        @pick-file="onPickFile"
      />
    </section>

    <!-- 消息右键菜单：全屏遮罩负责点空白关闭，菜单本体 fixed 在鼠标位置 -->
    <div v-if="msgMenu" class="menu-mask" @click="closeMenu" @contextmenu.prevent="closeMenu">
      <div
        class="msg-menu"
        :style="{ '--menu-x': `${msgMenu.x}px`, '--menu-y': `${msgMenu.y}px` }"
        role="menu"
        @click.stop
      >
        <button class="menu-item" type="button" role="menuitem" @click="copyMessage(msgMenu.msg)">
          复制
        </button>
        <button class="menu-item" type="button" role="menuitem" @click="startReply(msgMenu.msg)">
          引用回复
        </button>
        <button
          v-if="canForward(msgMenu.msg)"
          class="menu-item"
          type="button"
          role="menuitem"
          @click="openForward(msgMenu.msg)"
        >
          转发
        </button>
        <button
          v-if="canRecall(msgMenu.msg)"
          class="menu-item"
          type="button"
          role="menuitem"
          @click="doRecall(msgMenu.msg)"
        >
          撤回
        </button>
        <button
          v-if="canRemove(msgMenu.msg)"
          class="menu-item danger"
          type="button"
          role="menuitem"
          @click="doRemove(msgMenu.msg)"
        >
          删除
        </button>
      </div>
    </div>

    <!-- 会话内消息搜索：打开时收起群信息面板，避免右侧挤三栏 -->
    <SearchPanel
      v-if="searchOpen"
      :conversation-id="activeId"
      :titles="searchTitles"
      @close="searchOpen = false"
      @jump="onSearchJump"
    />

    <!-- 右侧信息面板 -->
    <aside v-if="infoOpen && !searchOpen" class="info-panel">
      <header class="info-head">
        <h2>{{ activeSession.group ? '群信息' : '联系人' }}</h2>
        <button class="icon-btn" type="button" aria-label="关闭" @click="infoOpen = false">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </header>

      <div v-if="!activeSession.group" class="info-section">
        <div class="peer-card">
          <DAvatar :name="activeSession.name" :src="activeSession.avatar" :square="activeSession.group" size="xl" :online="activeSession.online" />
          <h3>{{ activeSession.name }}</h3>
          <p>单聊 · {{ activeSession.online ? '在线' : '离线' }}</p>
        </div>
      </div>

      <div v-else class="info-section">
        <div class="peer-card">
          <DAvatar :name="activeSession.name" :src="activeSession.avatar" square size="xl" />
          <h3>{{ activeSession.name }}</h3>
          <p>{{ activeMemberLabel }}</p>
        </div>
        <div class="info-label">群成员（{{ infoLoading ? '…' : infoMembers.length }}）</div>
        <div v-if="infoLoading" class="info-empty">成员加载中…</div>
        <div v-else-if="infoError" class="info-empty danger">{{ infoError }}</div>
        <div v-else-if="!infoMembers.length" class="info-empty">暂无成员信息</div>
        <div v-else class="member-grid">
          <div v-for="m in infoMembers" :key="m.userId" class="member">
            <DAvatar :name="m.name" :src="m.avatar" size="lg" />
            <span>{{ m.name }}</span>
          </div>
        </div>
      </div>
    </aside>

    <!-- 新建会话 -->
    <DModal v-model="createOpen" title="新建会话" :width="520">
      <div class="create-tabs" role="tablist" aria-label="会话类型">
        <button
          type="button"
          role="tab"
          :aria-selected="createType === 'PRIVATE'"
          :class="{ active: createType === 'PRIVATE' }"
          @click="setCreateType('PRIVATE')"
        >
          单聊
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="createType === 'GROUP'"
          :class="{ active: createType === 'GROUP' }"
          @click="setCreateType('GROUP')"
        >
          群聊
        </button>
      </div>

      <div v-if="createLoading" class="create-empty">正在加载通讯录…</div>
      <template v-else>
        <div class="create-toolbar">
          <input
            v-model="createKeyword"
            type="search"
            class="create-search"
            placeholder="搜索姓名或部门"
            aria-label="搜索成员"
          />
          <span v-if="createType === 'GROUP'" class="create-count">已选 {{ createSelected.length }} 人</span>
        </div>

        <div v-if="filteredCreateUsers.length" class="create-members" role="listbox">
          <button
            v-for="person in filteredCreateUsers"
            :key="person.id"
            type="button"
            class="create-person"
            :class="{ selected: createSelected.includes(person.id) }"
            :aria-selected="createSelected.includes(person.id)"
            role="option"
            @click="toggleCreateUser(person.id)"
          >
            <DAvatar :name="person.name" :size="32" />
            <span class="create-person-text">
              <strong>{{ person.name }}</strong>
              <span>{{ person.dept || '未分配部门' }}</span>
            </span>
            <span v-if="createSelected.includes(person.id)" class="create-check" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M20 6L9 17l-5-5" />
              </svg>
            </span>
          </button>
        </div>
        <div v-else class="create-empty">
          {{ createUsers.length ? '没有匹配的成员' : '通讯录暂无可选成员' }}
        </div>

        <div v-if="createType === 'GROUP'" class="create-group-name">
          <label class="label" for="create-group-name">群名称</label>
          <input
            id="create-group-name"
            v-model="createGroupName"
            type="text"
            maxlength="30"
            placeholder="最多 30 个字"
          />
        </div>

        <p v-if="createError" class="create-error" role="alert">{{ createError }}</p>
      </template>

      <template #footer>
        <DButton @click="createOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!canCreate" :loading="createSaving" @click="submitCreate">
          创建
        </DButton>
      </template>
    </DModal>

    <!-- DING 弹窗 -->
    <DModal v-model="dingOpen" title="发起 DING" :width="480">
      <div class="field">
        <label class="label">发送范围</label>
        <div class="ding-scope">
          <DAvatar :name="activeSession.name" size="md" :square="activeSession.group" />
          <span class="ding-scope-text">
            <strong>{{ activeSession.name }}</strong>
            <small>{{ activeSession.group ? '全部成员接收' : '当前单聊会话' }}</small>
          </span>
        </div>
      </div>
      <div class="field">
        <label class="label">提醒方式</label>
        <div class="ding-types" aria-label="DING 提醒方式">
          <span class="on">应用内通知</span>
          <span class="off" title="电话提醒需第三方服务，暂未开通">电话通知</span>
          <span class="off" title="短信提醒需第三方服务，暂未开通">短信通知</span>
        </div>
        <p class="ding-hint">电话、短信提醒需第三方服务，当前仅发送应用内 DING。</p>
      </div>
      <div class="field">
        <label class="label" for="ding-content">DING 内容</label>
        <textarea
          id="ding-content"
          v-model="dingText"
          class="textarea"
          rows="3"
          maxlength="500"
          placeholder="写清楚要对方处理的事项和截止时间"
        />
        <span class="ding-count">{{ dingText.length }} / 500</span>
      </div>
      <p v-if="dingError" class="create-error" role="alert">{{ dingError }}</p>
      <template #footer>
        <DButton @click="dingOpen = false">取消</DButton>
        <DButton
          variant="warning"
          :disabled="!dingText.trim()"
          :loading="dingSending"
          @click="sendDing"
        >
          发送 DING
        </DButton>
      </template>
    </DModal>

    <!-- 转发：选会话、可多选，一次发到多个会话 -->
    <DModal v-model="forwardOpen" title="转发消息" :width="520">
      <div class="forward-source">
        <span class="forward-source__label">
          {{ forwardSource?.self ? '我' : forwardSource?.author || '对方' }}
        </span>
        <span class="forward-source__text">{{ forwardText }}</span>
      </div>
      <input
        v-model="forwardKeyword"
        type="search"
        class="forward-search"
        placeholder="搜索会话"
        aria-label="搜索要转发的会话"
      />
      <div v-if="!forwardCandidates.length" class="forward-empty">没有匹配的会话</div>
      <div v-else class="forward-list">
        <label
          v-for="s in forwardCandidates"
          :key="s.id"
          class="forward-item"
          :class="{ checked: forwardSelected.includes(s.id) }"
        >
          <input
            type="checkbox"
            :checked="forwardSelected.includes(s.id)"
            @change="toggleForwardTarget(s.id)"
          />
          <DAvatar :name="s.name" :src="s.avatar" :square="s.group" size="md" />
          <span class="forward-item__name">{{ s.name }}</span>
          <span class="forward-item__meta">{{ s.group ? (s.members ? `${s.members} 人` : '群聊') : s.subtitle }}</span>
        </label>
      </div>
      <p v-if="forwardError" class="forward-error" role="alert">{{ forwardError }}</p>

      <template #footer>
        <DButton @click="forwardOpen = false">取消</DButton>
        <DButton
          variant="primary"
          :disabled="!forwardSelected.length || !forwardPayload"
          :loading="forwardSaving"
          @click="confirmForward"
        >
          转发{{ forwardSelected.length ? `（${forwardSelected.length}）` : '' }}
        </DButton>
      </template>
    </DModal>

    <!-- 图片查看器：点遮罩关闭，图片本身不关闭 -->
    <div v-if="viewerSrc" class="viewer" role="dialog" aria-label="查看图片" @click.self="closeViewer">
      <button class="viewer-close" type="button" aria-label="关闭" @click="closeViewer">×</button>
      <img :src="viewerSrc" alt="图片预览" />
    </div>
    <div v-if="notice" class="chat-notice" role="status">{{ notice }}</div>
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

.chat-notice {
  position: fixed;
  left: 50%;
  bottom: var(--dt-space-5);
  z-index: 30;
  transform: translateX(-50%);
  max-width: 420px;
  padding: var(--dt-space-2) var(--dt-space-4);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-2);
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-sm);
}

/* ---------- L2 ---------- */
.l2-panel {
  width: var(--dt-panel-w);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-right: 1px solid var(--dt-border);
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
  background: var(--dt-bg-hover);
  border: 1px solid transparent;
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

.search:focus-within {
  border-color: var(--dt-brand);
  background: var(--dt-bg-card);
}

.add {
  width: var(--dt-control-h-sm);
  height: var(--dt-control-h-sm);
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  background: var(--dt-bg-hover);
  border: 1px solid transparent;
}

.add:hover {
  color: var(--dt-brand);
  border-color: var(--dt-brand);
}

.add svg {
  width: 16px;
  height: 16px;
}

/* 会话筛选与 H5 同一套灰轨分段控件：轨道负责分组，白色滑块只表示当前项，
   不再用蓝色文字和蓝色下划线，让左栏只保留“选中会话”一处重点 */
.tabs {
  display: flex;
  gap: 2px;
  margin: 0 var(--dt-space-3) var(--dt-space-2);
  padding: 2px;
  border-bottom: none;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-hover);
}

.tab {
  position: relative;
  display: inline-flex;
  flex: 1;
  min-width: 0;
  align-items: center;
  justify-content: center;
  gap: 2px;
  height: 28px;
  padding: 0 var(--dt-space-1);
  border-radius: var(--dt-radius-sm);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  white-space: nowrap;
}

.tab:hover {
  color: var(--dt-text-primary);
}

.cnt {
  font-size: 11px;
  font-weight: var(--dt-fw-regular);
  color: var(--dt-text-tertiary);
}

.tab.active {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-medium);
  box-shadow: var(--dt-shadow-1);
}

.tab.active .cnt {
  color: var(--dt-text-secondary);
}

.tab.active::after {
  display: none;
}

.session-scroll {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-1) var(--dt-space-2) var(--dt-space-4);
}

/* 加载 / 错误 / 空态提示：真实模式拉会话期间占位，不显示演示种子 */
.list-empty {
  margin: 0;
  padding: var(--dt-space-5) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
  text-align: center;
}

.group + .group {
  margin-top: var(--dt-space-2);
}

.group-title {
  padding: var(--dt-space-2) var(--dt-space-2) var(--dt-space-1);
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

/* 稍后处理：灰底小行，只给倒计时和恢复，不抢主列表的注意力 */
.snooze-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin: 0 var(--dt-space-1) var(--dt-space-1);
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-panel);
  color: var(--dt-text-tertiary);
}

.snooze-row svg {
  flex: none;
  width: var(--dt-space-4);
  height: var(--dt-space-4);
}

.snooze-name {
  flex: 1;
  min-width: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.snooze-left {
  flex: none;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.snooze-wake {
  flex: none;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  cursor: pointer;
}

.snooze-wake:hover {
  text-decoration: underline;
}

/* ---------- L3 ---------- */
.l3-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-body);
}

.conn-banner {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: 6px var(--dt-space-5);
  font-size: var(--dt-fs-sm);
  color: var(--xf-warning);
  background: color-mix(in srgb, var(--xf-warning) 8%, var(--dt-text-inverse));
  border-bottom: 1px solid var(--dt-border-light);
}

.conn-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  animation: conn-pulse 1.4s ease-in-out infinite;
}

@keyframes conn-pulse {
  0%, 100% { opacity: 0.35; }
  50% { opacity: 1; }
}

.chat-header {
  height: var(--dt-header-h);
  flex-shrink: 0;
  background: var(--dt-bg-card);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-inner {
  width: 100%;
  max-width: var(--dt-chat-w);
  height: 100%;
  margin: 0 auto;
  padding: 0 var(--dt-space-5);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
}

.head-left {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  min-width: 0;
}

.head-avatar {
  flex-shrink: 0;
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

.dot.off {
  background: var(--dt-text-tertiary);
}

.head-actions {
  display: flex;
  gap: var(--dt-space-1);
}

/* 会话「更多」：相对按钮定位，点空白处由 document 监听收起 */
.more-wrap {
  position: relative;
  display: flex;
}

.more-menu {
  position: absolute;
  top: calc(100% + var(--dt-space-2));
  right: 0;
  z-index: 20;
  min-width: 132px;
  padding: var(--dt-space-1);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-2);
}

.more-menu button {
  display: block;
  width: 100%;
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-sm);
  text-align: left;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  white-space: nowrap;
}

.more-menu button:hover {
  background: var(--dt-bg-hover);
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

/* DING 只是普通会话动作，不再单独用橙色抢占顶栏视觉焦点 */
.icon-btn.ding {
  position: relative;
  color: var(--dt-text-secondary);
}

/* 未处理数挂在铃铛右上角，和左栏未读角标同一语义，不再靠一个独立页签提醒 */
.ding-badge {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 14px;
  height: 14px;
  padding: 0 3px;
  border-radius: var(--xf-radius-full);
  background: var(--dt-danger);
  color: var(--dt-text-inverse);
  font-size: 10px;
  line-height: 14px;
  text-align: center;
}

/* 搜索面板开着时按钮保持高亮，告诉用户面板从哪儿开的 */
.icon-btn.active {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

/* 搜索结果跳转后的定位提示：整行淡入淡出一次，不做持续性强调 */
.jump-flash {
  border-radius: var(--dt-radius-md);
  animation: jump-flash 1.6s var(--dt-ease);
}

@keyframes jump-flash {
  0%,
  40% {
    background: var(--dt-brand-light);
  }

  100% {
    background: transparent;
  }
}

/* 右键菜单遮罩：全屏透明，只负责捕获"点空白关闭" */
.menu-mask {
  position: fixed;
  inset: 0;
  z-index: var(--dt-z-modal);
}

.msg-menu {
  position: fixed;
  left: var(--menu-x);
  top: var(--menu-y);
  display: flex;
  flex-direction: column;
  min-width: 148px;
  padding: var(--dt-space-1);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-3);
}

.menu-item {
  padding: var(--dt-space-2) var(--dt-space-3);
  border: none;
  border-radius: var(--dt-radius-sm);
  background: transparent;
  text-align: left;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  cursor: pointer;
}

.menu-item:hover {
  background: var(--dt-bg-hover);
}

.menu-item.danger {
  color: var(--dt-danger);
}

.menu-item.danger:hover {
  background: var(--dt-danger-light);
}

/* 操作失败提示：贴着输入区上方，短暂出现后自动消失 */
.action-tip {
  margin: 0 var(--dt-space-5) var(--dt-space-2);
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-danger-light);
  color: var(--dt-danger);
  font-size: var(--dt-fs-sm);
}

.feed-area {
  flex: 1;
  min-height: 0;
  position: relative;
  display: flex;
}

.feed {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: var(--dt-space-5) 0;
}

.feed-inner {
  width: 100%;
  max-width: var(--dt-chat-w);
  min-height: 100%;
  margin: 0 auto;
  padding: 0 var(--dt-space-6);
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-3);
}

/* 上翻历史时新消息不抢滚动位置，用一个贴着输入区的浮标提示 */
.new-msg-pill {
  position: absolute;
  left: 50%;
  bottom: var(--dt-space-4);
  transform: translateX(-50%);
  z-index: 3;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  font-size: var(--dt-fs-xs);
  box-shadow: var(--dt-shadow-2);
}

.new-msg-pill svg {
  width: 14px;
  height: 14px;
}

.new-msg-pill:hover {
  background: var(--dt-brand-hover);
}

.date-divider {
  align-self: center;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-medium);
}

/* 未读分割：一条细线 + 品牌色文字，既标位置又不抢消息内容 */
.unread-divider {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  align-self: stretch;
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-medium);
}

.unread-divider::before,
.unread-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--dt-border-light);
}

.unread-jump {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-medium);
  white-space: nowrap;
}

.unread-jump:hover {
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
}

.unread-jump__dot {
  width: 5px;
  height: 5px;
  border-radius: var(--dt-radius-full);
  background: currentColor;
}

.history-tip {
  align-self: center;
  padding: var(--dt-space-1) 0;
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
}

/* 空会话不再只剩一条日期：给一句下一步动作，避免整块空白 */
.feed-empty {
  margin: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--dt-space-2);
  text-align: center;
  color: var(--dt-text-tertiary);
}

.feed-empty__icon {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-full);
  background: var(--dt-bg-panel);
  color: var(--dt-text-tertiary);
}

.feed-empty__icon svg {
  width: 22px;
  height: 22px;
}

.feed-empty p {
  margin: 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
}

.feed-empty span:last-child {
  font-size: var(--dt-fs-xs);
}

/* ---------- 转发 ---------- */
.forward-source {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  margin-bottom: var(--dt-space-3);
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.forward-source__label {
  flex-shrink: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.forward-source__text {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
}

.forward-search {
  width: 100%;
  height: 34px;
  margin-bottom: var(--dt-space-2);
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.forward-search:focus {
  border-color: var(--dt-brand);
  outline: none;
}

.forward-list {
  max-height: 320px;
  overflow-y: auto;
  padding: 2px;
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
}

.forward-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-sm);
  cursor: pointer;
}

.forward-item:hover {
  background: var(--dt-bg-hover);
}

.forward-item.checked {
  background: var(--dt-brand-light);
}

.forward-item input {
  flex-shrink: 0;
  accent-color: var(--dt-brand);
}

.forward-item__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.forward-item__meta {
  flex-shrink: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.forward-empty {
  padding: var(--dt-space-6);
  text-align: center;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

.forward-error {
  margin: var(--dt-space-2) 0 0;
  color: var(--dt-danger);
  font-size: var(--dt-fs-sm);
}

/* 图片查看器：全屏遮罩 + contain，大图不溢出也不裁切 */
.viewer {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: grid;
  place-items: center;
  padding: var(--dt-space-8);
  background: var(--dt-bg-viewer);
}

.viewer img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  border-radius: var(--dt-radius-md);
}

.viewer-close {
  position: absolute;
  top: var(--dt-space-5);
  right: var(--dt-space-5);
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-full);
  color: var(--dt-text-inverse);
  font-size: var(--dt-fs-xl);
  line-height: 1;
  opacity: 0.8;
}

.viewer-close:hover {
  opacity: 1;
}

/* 内容不足一屏时把消息压到底部，和桌面 IM 行为一致 */
.spacer {
  flex: 1 0 0;
  min-height: 0;
}

/* ---------- @我 聚合面板 ---------- */
.mention-panel {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-5) var(--dt-space-6);
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-3);
}

.mention-head {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-3);
  padding-bottom: var(--dt-space-3);
  border-bottom: 1px solid var(--dt-border);
}

.mention-head h2 {
  margin: 0;
  font-size: var(--dt-fs-base);
  font-weight: 600;
  color: var(--dt-text-primary);
}

.mention-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.mention-empty {
  margin-top: var(--dt-space-8);
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-tertiary);
}

.mention-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.mention-row {
  display: flex;
  align-items: flex-start;
  gap: var(--dt-space-3);
  width: 100%;
  padding: var(--dt-space-3);
  border: 0;
  border-radius: var(--dt-radius-lg);
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.mention-row:hover {
  background: var(--dt-bg-hover);
}

.mention-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.mention-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-3);
}

.mention-session {
  font-size: var(--dt-fs-sm);
  font-weight: 500;
  color: var(--dt-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mention-time {
  flex: none;
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

.mention-text {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mention-user {
  color: var(--dt-text-primary);
}

/* ---------- DING 中心 ---------- */
.ding-panel {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-5) var(--dt-space-6);
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-3);
}

.ding-head {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  padding-bottom: var(--dt-space-3);
  border-bottom: 1px solid var(--dt-border);
}

.ding-head h2 {
  margin: 0;
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
}

.ding-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

/* 发起和关闭都放在中心页头：铃铛只负责进中心，不再出现第二个发起入口 */
.ding-actions {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin-left: auto;
}

.ding-new,
.ding-back {
  height: 28px;
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  cursor: pointer;
}

.ding-new {
  border-color: var(--dt-brand-light);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.ding-new:hover {
  border-color: var(--dt-brand);
}

.ding-back:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.ding-scope {
  display: inline-flex;
  align-self: flex-start;
  gap: 2px;
  padding: 2px;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
}

.ding-scope button {
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border: 0;
  border-radius: var(--dt-radius-sm);
  background: transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
}

.ding-scope button.on {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.ding-empty {
  margin-top: var(--dt-space-7);
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-tertiary);
}

.ding-list {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}

.ding-row {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-md);
}

.ding-row:hover {
  background: var(--dt-bg-hover);
}

.ding-row.unread {
  background: var(--dt-brand-light);
}

.ding-dot {
  position: absolute;
  top: 16px;
  left: 6px;
  width: 6px;
  height: 6px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
}

.ding-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
}

.ding-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-3);
}

.ding-sender {
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ding-time {
  flex: none;
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

.ding-text {
  margin: 0;
  font-size: var(--dt-fs-xs);
  line-height: var(--dt-lh-normal);
  color: var(--dt-text-secondary);
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.ding-foot {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  flex-wrap: wrap;
}

.ding-meta {
  font-size: 11px;
  color: var(--dt-text-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ding-tag {
  flex: none;
  padding: 1px var(--dt-space-1);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-warning-light);
  color: var(--dt-warning);
  font-size: 10px;
}

.ding-confirm,
.ding-open {
  flex: none;
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-2);
  border-radius: var(--dt-radius-sm);
  font-size: 11px;
}

.ding-confirm {
  border: 1px solid var(--dt-brand);
  background: transparent;
  color: var(--dt-brand);
}

.ding-open {
  margin-left: auto;
  border: 0;
  background: var(--dt-brand-light);
  color: var(--dt-brand);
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
  gap: var(--dt-space-1);
  font-size: 11px;
  color: var(--dt-text-regular);
}

/* 单聊联系人卡片 */
.peer-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--dt-space-2);
  padding: var(--dt-space-4) 0;
  text-align: center;
}

.peer-card h3 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
}

.peer-card p {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.info-empty {
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-panel);
  text-align: center;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.info-empty.danger {
  color: var(--dt-danger);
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

.textarea {
  width: 100%;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  padding: var(--dt-space-2) var(--dt-space-3);
  font-size: var(--dt-fs-sm);
  outline: none;
  resize: vertical;
}

.textarea:focus {
  border-color: var(--dt-brand);
}

/* 新建会话弹窗 */
.create-tabs {
  display: flex;
  gap: var(--dt-space-5);
  margin-bottom: var(--dt-space-4);
  border-bottom: 1px solid var(--dt-border-light);
}

.create-tabs button {
  padding: 0 0 var(--dt-space-2);
  border-bottom: 2px solid transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

.create-tabs button.active {
  border-bottom-color: var(--dt-brand);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-semibold);
}

.create-toolbar {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  margin-bottom: var(--dt-space-2);
}

.create-search {
  flex: 1;
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-sm);
  outline: none;
}

.create-search:focus {
  border-color: var(--dt-brand);
}

.create-count {
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  white-space: nowrap;
}

.create-members {
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-height: 264px;
  overflow-y: auto;
}

.create-person {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  width: 100%;
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.create-person:hover {
  background: var(--dt-bg-hover);
}

.create-person.selected {
  background: var(--dt-brand-light);
}

.create-person-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.create-person-text strong {
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
}

.create-person.selected .create-person-text strong {
  color: var(--dt-brand);
}

.create-person-text span {
  overflow: hidden;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.create-check {
  width: 18px;
  height: 18px;
  display: grid;
  flex: none;
  place-items: center;
  margin-left: auto;
  border-radius: 50%;
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
}

.create-check svg {
  width: 12px;
  height: 12px;
}

.create-empty {
  padding: var(--dt-space-6) 0;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
  text-align: center;
}

.create-group-name {
  margin-top: var(--dt-space-4);
}

.create-group-name input {
  width: 100%;
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-sm);
  outline: none;
}

.create-group-name input:focus {
  border-color: var(--dt-brand);
}

.create-error {
  margin-top: var(--dt-space-3);
  color: var(--dt-danger);
  font-size: var(--dt-fs-xs);
}

.ding-scope {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2) var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
}

.ding-scope-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.ding-scope-text strong {
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-sm);
  font-weight: var(--dt-fw-medium);
}

.ding-scope-text small {
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
}

.ding-types {
  display: flex;
  gap: var(--dt-space-2);
}

.ding-types span {
  height: var(--dt-control-h-sm);
  display: inline-flex;
  align-items: center;
  padding: 0 var(--dt-space-3);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-sm);
}

.ding-types span.on {
  border-color: var(--dt-brand);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.ding-types span.off {
  background: var(--dt-bg-hover);
  color: var(--dt-text-tertiary);
  cursor: not-allowed;
}

.ding-hint {
  margin-top: var(--dt-space-2);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
}

.ding-count {
  display: block;
  margin-top: var(--dt-space-1);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  text-align: right;
}
</style>
