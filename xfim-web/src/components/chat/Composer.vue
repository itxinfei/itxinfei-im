<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import DButton from '@/components/base/DButton.vue'

/** draft：父组件传入的草稿正文，用于切会话回填；update:draft 每次输入变化都抛出，供父组件落库 */
/** replyTo：正在引用的原消息摘要，非空时在输入区顶部显示引用条 */
const props = defineProps<{
  draft?: string
  replyTo?: { id: string; author: string; summary: string } | null
}>()
const emit = defineEmits<{
  send: [text: string]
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
    nextTick(autoGrow)
  },
)

function syncDraft() {
  emit('update:draft', draft.value)
}

const canSend = computed(() => draft.value.trim().length > 0)
const count = computed(() => draft.value.length)

const tools = [
  { key: 'bold', label: '加粗', icon: 'M6 4h8a4 4 0 0 1 0 8H6zM6 12h9a4 4 0 0 1 0 8H6z' },
  { key: 'italic', label: '斜体', icon: 'M19 4h-9M14 20H5M15 4L9 20' },
  { key: 'code', label: '代码块', icon: 'M16 18l6-6-6-6M8 6L2 12l6 6' },
  { key: 'emoji', label: '表情', icon: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 1 0-20zM8 14s1.5 2 4 2 4-2 4-2M9 9h.01M15 9h.01' },
  { key: 'mention', label: '提及', icon: 'M12 2a10 10 0 1 0 10 10M12 2a10 10 0 0 1 10 10M12 8v4M8 12h8' },
  { key: 'image', label: '图片', icon: 'M3 3h18v18H3zM8.5 8.5a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3zM21 15l-5-5-9 9' },
  { key: 'attach', label: '附件', icon: 'M21.4 11l-9.2 9.2a6 6 0 0 1-8.5-8.5l9.2-9.2a4 4 0 0 1 5.7 5.7l-9.2 9.2a2 2 0 0 1-2.8-2.8l8.5-8.5' },
  { key: 'voice', label: '语音', icon: 'M12 2a3 3 0 0 1 3 3v6a3 3 0 1 1-6 0V5a3 3 0 0 1 3-3zM19 10v1a7 7 0 0 1-14 0v-1M12 19v3' },
  { key: 'video', label: '视频', icon: 'M23 7l-7 5 7 5V7zM3 5h12a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z' },
  { key: 'ai', label: 'AI 妙记', icon: 'M12 3l2.4 6.2L21 11l-6.6 1.8L12 19l-2.4-6.2L3 11l6.6-1.8z' },
  { key: 'calendar', label: '日程', icon: 'M3 4h18v18H3zM16 2v4M8 2v4M3 10h18' },
  { key: 'todo', label: '待办', icon: 'M9 11l3 3 8-8M4 4h16v16H4z' },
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
  trayOpen.value = false
  if (key === 'mention') insert('@')
  else if (key === 'emoji') insert('🙂')
  else if (key === 'code') insert('```\n\n```')
  else if (key === 'image') onPick('image')
  else if (key === 'attach') onPick('file')
  else area.value?.focus()
}

function submit() {
  if (!canSend.value) return
  emit('send', draft.value.trim())
  draft.value = ''
  syncDraft()
  nextTick(autoGrow)
}

function onKeydown(e: KeyboardEvent) {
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
          @blur="focused = false"
          @input="onInput"
          @keydown="onKeydown"
        />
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
        type="button"
        :title="t.label"
        :aria-label="t.label"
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
  padding: 8px var(--dt-space-2) 8px var(--dt-space-3);
  border: 1px solid transparent;
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
  transition: border-color var(--dt-duration-fast) var(--dt-ease),
    background var(--dt-duration-fast) var(--dt-ease);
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
  gap: 4px;
  border-radius: var(--dt-radius-md);
  color: var(--dt-text-secondary);
  transition: background var(--dt-duration-fast) var(--dt-ease),
    color var(--dt-duration-fast) var(--dt-ease);
}

.tool:hover {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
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

/* 引用条：和气泡里的引用块同色系，进出输入框都读得懂是"在回哪条" */
.reply-bar {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin: 0 0 var(--dt-space-2);
  padding: var(--dt-space-2) var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.reply-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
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
