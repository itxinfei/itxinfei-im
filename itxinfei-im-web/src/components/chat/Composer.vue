<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import DButton from '@/components/base/DButton.vue'
import DAvatar from '@/components/base/DAvatar.vue'
import type { MentionableUser } from '@/api'

/** draft：父组件传入的草稿正文，用于切会话回填；update:draft 每次输入变化都抛出，供父组件落库 */
/** replyTo：正在引用的原消息摘要，非空时在输入区顶部显示引用条 */
const props = defineProps<{
  draft?: string
  replyTo?: { id: string; author: string; summary: string } | null
  /** 当前会话可 @ 的成员：群聊才有，单聊传空 */
  mentionables?: MentionableUser[]
}>()
const emit = defineEmits<{
  send: [text: string, mentions: MentionableUser[]]
  'update:draft': [text: string]
  /** 选了文件：mode 决定发图片消息还是普通文件消息 */
  'pick-file': [file: File, mode: 'image' | 'file']
  /** 用户点掉引用条 */
  'clear-reply': []
}>()

const draft = ref(props.draft ?? '')
const focused = ref(false)
/** 扩展工具默认收起，输入区只留 H5 同款的「+ / 输入框 / 表情 / 发送」 */
const trayOpen = ref(false)
const area = ref<HTMLTextAreaElement | null>(null)
/** 隐藏的文件选择器：图片入口限 image/*，附件入口不限；消息类型最终按文件 MIME 判定 */
const fileInput = ref<HTMLInputElement | null>(null)

// 选完立刻清空 value，否则同一文件连选两次不会再触发 change
function onPick(mode: 'image' | 'file') {
  const el = fileInput.value
  if (!el) return
  el.accept = mode === 'image' ? 'image/*' : ''
  el.value = ''
  el.click()
}

function onFileChange(e: Event) {
  const el = e.target as HTMLInputElement
  const file = el.files?.[0]
  if (file) {
    // 以文件真实 MIME 为准：从"附件"入口选到图片也按图片消息发，避免 PNG 被当成普通文件发出去
    const mode = file.type.startsWith('image/') ? 'image' : 'file'
    emit('pick-file', file, mode)
  }
  el.value = ''
}

// 切会话时父组件换草稿：同步进输入框并重算高度
watch(
  () => props.draft,
  (v) => {
    if (v === undefined || v === draft.value) return
    draft.value = v
    selectedMentions.value = []
    closeMention()
    nextTick(autoGrow)
  },
)

/** 切换会话换成员池时，上一组的 @ 选择面板必须关掉 */
watch(
  () => props.mentionables,
  () => closeMention(),
  { deep: false },
)

function syncDraft() {
  emit('update:draft', draft.value)
}

const canSend = computed(() => draft.value.trim().length > 0)
const count = computed(() => draft.value.length)

/* ---------- @ 成员选择 ---------- */
const mentionOpen = ref(false)
const mentionKeyword = ref('')
const mentionIndex = ref(0)
/** 触发 @ 的字符位置与当前光标：选中成员时只替换这段，不吞后面的字 */
const mentionAt = ref(-1)
const mentionCaret = ref(0)
/** 已选中成员；发送时再校验正文里是否还留着 @昵称，删掉就不再传提及元数据 */
const selectedMentions = ref<MentionableUser[]>([])

const mentionList = computed(() => {
  const kw = mentionKeyword.value.trim().toLowerCase()
  const list = props.mentionables ?? []
  return list
    .filter((u) => (kw ? u.name.toLowerCase().includes(kw) : true))
    .slice(0, 8)
})

function closeMention(): void {
  mentionOpen.value = false
  mentionKeyword.value = ''
  mentionAt.value = -1
  mentionIndex.value = 0
}

/** 光标前最后一个 @ 到光标之间没有空白才算正在选人，避免邮箱、正文里的 @ 误弹 */
function syncMentionFromCaret(): void {
  const el = area.value
  if (!el || !(props.mentionables?.length ?? 0)) {
    closeMention()
    return
  }
  const caret = el.selectionStart ?? draft.value.length
  const before = draft.value.slice(0, caret)
  const at = before.lastIndexOf('@')
  if (at < 0) {
    closeMention()
    return
  }
  const query = before.slice(at + 1)
  const prev = before[at - 1]
  if (query.includes('\n') || query.includes(' ') || query.length > 20 || (prev && !/\s/.test(prev))) {
    closeMention()
    return
  }
  mentionAt.value = at
  mentionCaret.value = caret
  mentionKeyword.value = query
  mentionIndex.value = 0
  mentionOpen.value = true
}

/** 工具条点「提及」：在光标处补一个 @，已经有 @ 就直接展开 */
function startMention(): void {
  trayOpen.value = false
  if (!(props.mentionables?.length ?? 0)) {
    insert('@')
    return
  }
  const el = area.value
  const pos = el?.selectionStart ?? draft.value.length
  const prev = draft.value[pos - 1]
  const needSpace = Boolean(pos && prev && !/\s/.test(prev))
  const insertText = `${needSpace ? ' ' : ''}@`
  if (!el || draft.value.slice(0, pos).endsWith('@')) {
    mentionAt.value = draft.value.lastIndexOf('@')
    mentionCaret.value = pos
    mentionKeyword.value = ''
    mentionIndex.value = 0
    mentionOpen.value = true
    return
  }
  draft.value = draft.value.slice(0, pos) + insertText + draft.value.slice(pos)
  syncDraft()
  mentionAt.value = pos + insertText.lastIndexOf('@')
  mentionCaret.value = pos + insertText.length
  mentionKeyword.value = ''
  mentionIndex.value = 0
  mentionOpen.value = true
  nextTick(() => {
    el.focus()
    el.setSelectionRange(mentionCaret.value, mentionCaret.value)
    autoGrow()
  })
}

function pickMention(user: MentionableUser): void {
  if (mentionAt.value < 0) return
  const token = `@${user.name} `
  const nextPos = mentionAt.value + token.length
  draft.value = draft.value.slice(0, mentionAt.value) + token + draft.value.slice(mentionCaret.value)
  if (!selectedMentions.value.some((u) => u.userId === user.userId)) {
    selectedMentions.value.push(user)
  }
  closeMention()
  syncDraft()
  nextTick(() => {
    area.value?.focus()
    area.value?.setSelectionRange(nextPos, nextPos)
    autoGrow()
  })
}

function onBlur(): void {
  focused.value = false
  // 点成员行时 mousedown 已 preventDefault，这里只兜底处理真正离开输入区
  window.setTimeout(() => closeMention(), 120)
}

const tools = [
  { key: 'bold', label: '加粗', icon: 'M6 4h8a4 4 0 0 1 0 8H6zM6 12h9a4 4 0 0 1 0 8H6z', open: false },
  { key: 'italic', label: '斜体', icon: 'M19 4h-9M14 20H5M15 4L9 20', open: false },
  { key: 'code', label: '代码块', icon: 'M16 18l6-6-6-6M8 6L2 12l6 6', open: true },
  { key: 'emoji', label: '表情', icon: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 1 0-20zM8 14s1.5 2 4 2 4-2 4-2M9 9h.01M15 9h.01', open: true },
  { key: 'mention', label: '提及', icon: 'M12 2a10 10 0 1 0 10 10M12 2a10 10 0 0 1 10 10M12 8v4M8 12h8', open: true },
  { key: 'image', label: '图片', icon: 'M3 3h18v18H3zM8.5 8.5a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3zM21 15l-5-5-9 9', open: true },
  { key: 'attach', label: '附件', icon: 'M21.4 11l-9.2 9.2a6 6 0 0 1-8.5-8.5l9.2-9.2a4 4 0 0 1 5.7 5.7l-9.2 9.2a2 2 0 0 1-2.8-2.8l8.5-8.5', open: true },
  { key: 'voice', label: '语音', icon: 'M12 2a3 3 0 0 1 3 3v6a3 3 0 1 1-6 0V5a3 3 0 0 1 3-3zM19 10v1a7 7 0 0 1-14 0v-1M12 19v3', open: false },
  { key: 'video', label: '视频', icon: 'M23 7l-7 5 7 5V7zM3 5h12a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z', open: false },
  { key: 'ai', label: 'AI 妙记', icon: 'M12 3l2.4 6.2L21 11l-6.6 1.8L12 19l-2.4-6.2L3 11l6.6-1.8z', open: false },
  { key: 'calendar', label: '日程', icon: 'M3 4h18v18H3zM16 2v4M8 2v4M3 10h18', open: false },
  { key: 'todo', label: '待办', icon: 'M9 11l3 3 8-8M4 4h16v16H4z', open: false },
]

function autoGrow() {
  const el = area.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 160)}px`
}

function onInput() {
  autoGrow()
  syncDraft()
  syncMentionFromCaret()
}

function insert(placeholder: string) {
  draft.value += placeholder
  syncDraft()
  nextTick(() => {
    area.value?.focus()
    autoGrow()
  })
}

function onTool(key: string) {
  // 未开放项置灰且禁用，点了不做任何动作（含键盘触发），避免"点下去只聚焦输入框"的假反馈
  const tool = tools.find((t) => t.key === key)
  if (tool && !tool.open) return
  trayOpen.value = false
  if (key === 'mention') startMention()
  else if (key === 'emoji') insert('🙂')
  else if (key === 'code') insert('```\n\n```')
  else if (key === 'image') onPick('image')
  else if (key === 'attach') onPick('file')
  else area.value?.focus()
}

function submit() {
  if (!canSend.value) return
  const text = draft.value.trim()
  // 正文里已经把 @昵称 删掉的成员不再传，避免“看不见的提及”继续通知别人
  const mentions = selectedMentions.value.filter((u) => text.includes(`@${u.name}`))
  emit('send', text, mentions)
  draft.value = ''
  selectedMentions.value = []
  closeMention()
  syncDraft()
  nextTick(autoGrow)
}

function onKeydown(e: KeyboardEvent) {
  if (mentionOpen.value && mentionList.value.length) {
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      mentionIndex.value = (mentionIndex.value + 1) % mentionList.value.length
      return
    }
    if (e.key === 'ArrowUp') {
      e.preventDefault()
      mentionIndex.value = (mentionIndex.value - 1 + mentionList.value.length) % mentionList.value.length
      return
    }
    if (e.key === 'Enter') {
      e.preventDefault()
      pickMention(mentionList.value[mentionIndex.value])
      return
    }
  }
  if (e.key === 'Escape' && mentionOpen.value) {
    e.preventDefault()
    closeMention()
    return
  }
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    submit()
  }
}
</script>

<template>
  <div class="composer" :class="{ focused }">
    <div v-if="replyTo" class="reply-bar">
      <span class="reply-text">
        回复 <span class="reply-name">{{ replyTo.author || '消息' }}</span>：{{ replyTo.summary }}
      </span>
      <button class="reply-close" type="button" aria-label="取消引用" @click="emit('clear-reply')">
        取消
      </button>
    </div>

    <div class="compose-row">
      <button
        class="round-tool"
        :class="{ open: trayOpen }"
        type="button"
        title="更多功能"
        aria-label="更多功能"
        :aria-expanded="trayOpen"
        @click="trayOpen = !trayOpen"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
          <path d="M12 5v14M5 12h14" />
        </svg>
      </button>

      <div class="editor-wrap">
        <div v-if="draft && !focused" class="draft-tag">草稿</div>
        <textarea
          ref="area"
          v-model="draft"
          class="editor"
          rows="1"
          placeholder="输入消息…"
          aria-label="消息输入框"
          @focus="focused = true"
          @blur="onBlur"
          @input="onInput"
          @keydown="onKeydown"
        />
        <div
          v-if="mentionOpen"
          class="mention-pop"
          role="listbox"
          aria-label="选择要提及的成员"
        >
          <div v-if="!mentionList.length" class="mention-empty">没有匹配的成员</div>
          <button
            v-for="(u, i) in mentionList"
            :key="u.userId"
            class="mention-row"
            :class="{ on: i === mentionIndex }"
            type="button"
            role="option"
            :aria-selected="i === mentionIndex"
            @mousedown.prevent
            @click="pickMention(u)"
            @mouseenter="mentionIndex = i"
          >
            <DAvatar :name="u.name" :src="u.avatar" size="sm" />
            <span class="mention-row__name">{{ u.name }}</span>
            <span v-if="i === mentionIndex" class="mention-row__hint">Enter</span>
          </button>
          <div class="mention-foot">↑↓ 选择 · Enter 确认 · Esc 关闭</div>
        </div>
        <button class="inline-tool" type="button" title="表情" aria-label="表情" @click="onTool('emoji')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <circle cx="12" cy="12" r="9" />
            <path d="M8 14s1.5 2 4 2 4-2 4-2M9 9h.01M15 9h.01" />
          </svg>
        </button>
      </div>

      <DButton variant="primary" size="md" :disabled="!canSend" @click="submit">发送</DButton>
    </div>

    <!-- 扩展工具：收起时不占首屏，点「+」才展开；每个入口都带文字，不靠猜图标 -->
    <div v-if="trayOpen" class="tool-tray">
      <button
        v-for="t in tools"
        :key="t.key"
        class="tool"
        :class="{ 'tool--soon': !t.open }"
        type="button"
        :disabled="!t.open"
        :title="t.open ? t.label : `${t.label}（即将开放）`"
        :aria-label="t.open ? t.label : `${t.label}（即将开放）`"
        @click="onTool(t.key)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
          <path :d="t.icon" />
        </svg>
        <span>{{ t.label }}</span>
      </button>
    </div>

    <div v-if="count > 4500" class="compose-limit">{{ count }} / 5000</div>
    <input ref="fileInput" class="file-input" type="file" aria-hidden="true" tabindex="-1" @change="onFileChange" />
  </div>
</template>

<style scoped>
.composer {
  border-top: 1px solid var(--dt-border-light);
  background: var(--dt-bg-card);
  padding: var(--dt-space-3) max(var(--dt-space-5), calc((100% - var(--dt-chat-w)) / 2));
}

/* 单行输入：+ / 输入框 / 表情 / 发送，和 H5 聊天页同一套动作 */
.compose-row {
  display: flex;
  align-items: flex-end;
  gap: var(--dt-space-2);
}

.round-tool {
  width: var(--dt-control-h);
  height: var(--dt-control-h);
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  transition: background var(--dt-duration-fast) var(--dt-ease),
    color var(--dt-duration-fast) var(--dt-ease);
}

.round-tool:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.round-tool.open {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}

.round-tool svg {
  width: 18px;
  height: 18px;
  transition: transform var(--dt-duration-fast) var(--dt-ease);
}

.round-tool.open svg {
  transform: rotate(45deg);
}

.editor-wrap {
  flex: 1;
  min-width: 0;
  position: relative;
  display: flex;
  align-items: flex-end;
  gap: var(--dt-space-1);
  padding: var(--dt-space-2) var(--dt-space-2) var(--dt-space-2) var(--dt-space-3);
  border: 1px solid transparent;
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
  transition: border-color var(--dt-duration-fast) var(--dt-ease),
    background var(--dt-duration-fast) var(--dt-ease);
}

/* @ 选择面板：贴着输入框上沿展开，不改变输入区高度；和会话列表同一套行高与分隔 */
.mention-pop {
  position: absolute;
  left: 0;
  bottom: calc(100% + 8px);
  z-index: 12;
  width: min(320px, 100%);
  padding: 4px;
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-2);
}

.mention-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border: none;
  border-radius: var(--dt-radius-md);
  background: transparent;
  color: var(--dt-text-primary);
  text-align: left;
  cursor: pointer;
}

.mention-row.on,
.mention-row:hover {
  background: var(--dt-bg-hover);
}

.mention-row__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
}

.mention-row__hint {
  flex-shrink: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.mention-empty {
  padding: 18px 12px;
  text-align: center;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.mention-foot {
  padding: 6px 8px 2px;
  border-top: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.inline-tool {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
}

.inline-tool:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.inline-tool svg {
  width: 18px;
  height: 18px;
}

.tool-tray {
  display: flex;
  flex-wrap: wrap;
  gap: var(--dt-space-1);
  margin-top: var(--dt-space-2);
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
}

.tool {
  width: 64px;
  height: 56px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--dt-space-1);
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  transition: background var(--dt-duration-fast) var(--dt-ease),
    color var(--dt-duration-fast) var(--dt-ease);
}

.tool:hover {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
}

/* 未开放工具：置灰禁用，与通讯录语音/视频同一处理（DESIGN §11.2 P2） */
.tool--soon,
.tool--soon:hover {
  opacity: 0.45;
  cursor: not-allowed;
  background: transparent;
  color: var(--dt-text-tertiary);
}

.tool svg {
  width: 18px;
  height: 18px;
}

.tool span {
  font-size: 11px;
  line-height: 1.2;
  white-space: nowrap;
}

.compose-limit {
  margin-top: var(--dt-space-1);
  text-align: right;
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

/* 引用条：和 H5 端同色同圆角，进出输入框都读得懂是"在回哪条" */
.reply-bar {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin: 0 0 var(--dt-space-2);
  padding: 8px 10px;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-soft);
}

.reply-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.reply-name {
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-medium);
}

.reply-close {
  flex-shrink: 0;
  border: none;
  background: transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  cursor: pointer;
}

.reply-close:hover {
  color: var(--dt-brand);
}

.focused .editor-wrap {
  border-color: var(--dt-brand);
  background: var(--dt-bg-card);
}

.draft-tag {
  position: absolute;
  top: -10px;
  left: var(--dt-space-3);
  padding: 1px 6px;
  border-radius: var(--dt-radius-sm);
  background: var(--dt-warning-light);
  color: var(--dt-warning);
  font-size: 11px;
}

.editor {
  flex: 1;
  min-width: 0;
  width: auto;
  min-height: 22px;
  max-height: 160px;
  padding: 0;
  margin: 0;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  font-size: var(--dt-fs-base);
  line-height: 1.5;
  color: var(--dt-text-primary);
}

.editor::placeholder {
  color: var(--dt-text-tertiary);
}

/* 文件选择器不走布局，只由工具菜单唤起 */
.file-input {
  display: none;
}
</style>
