<script setup lang="ts">
import { computed } from 'vue'
import DAvatar from '@/components/base/DAvatar.vue'
import type { ChatMessage } from '@/mock'

const props = defineProps<{ message: ChatMessage; compact?: boolean }>()

/** 图片/文件的真实访问地址：优先缩略图，其次原图（都是服务端现签的临时地址） */
const emit = defineEmits<{
  'open-image': [ChatMessage]
  download: [ChatMessage]
  'refresh-image': [ChatMessage]
  /** 右键菜单：坐标由父级用 clientX/clientY 定位浮层 */
  menu: [ChatMessage, MouseEvent]
  /** 点引用块跳回被引用的那条原消息 */
  'jump-quote': [string]
}>()

const imageSrc = computed(() => props.message.thumbUrl ?? props.message.fileUrl)
/** 图标上显示真实扩展名（PDF/TXT/DOCX…），比统一写 FILE 更容易一眼分辨 */
const iconLabel = computed(() => {
  const ext = (props.message.fileName ?? '').split('.').pop() ?? ''
  return ext && ext.length <= 4 ? ext.toUpperCase() : 'FILE'
})
const hue = props.message.imageHue ?? 210

/** 预签名地址过期会 403/404，让父组件重签一次；重签失败就把占位图顶上 */
function onImgError(): void {
  if (props.message.fileId) emit('refresh-image', props.message)
}

function onOpenImage(): void {
  if (props.message.uploading) return
  if (imageSrc.value) emit('open-image', props.message)
}
</script>

<template>
  <!-- 系统提示 -->
  <div v-if="message.kind === 'system'" class="system-line">
    <span>{{ message.text }}</span>
  </div>

  <!-- 普通消息 -->
  <div
    v-else
    class="msg"
    :class="{ self: message.self, compact }"
    @contextmenu.prevent="emit('menu', message, $event)"
  >
    <DAvatar v-if="!compact" :name="message.author" size="md" class="msg-avatar" />
    <!-- 同一人连续发言时只占位不重复头像，保证气泡左缘对齐 -->
    <span v-else class="msg-avatar ghost" aria-hidden="true" />

    <div class="msg-body">
      <div v-if="!message.self && !compact" class="sender">
        {{ message.author }}
        <span v-if="message.role" class="role">{{ message.role }}</span>
      </div>

      <!-- 引用回复：只展示被引用消息的摘要，点击跳回原消息；原消息撤回时后端已替换为占位文案 -->
      <button
        v-if="message.replyTo"
        class="quote"
        type="button"
        :disabled="!message.replyTo.id"
        @click="message.replyTo.id && emit('jump-quote', message.replyTo.id)"
      >
        <span class="quote-author">{{ message.replyTo.author || '消息' }}</span>
        <span class="quote-text">{{ message.replyTo.summary }}</span>
      </button>

      <!-- 文本 -->
      <div v-if="message.kind === 'text'" class="bubble">{{ message.text }}</div>

      <!-- 图片：有真实地址就渲染原图，没有则退回本地 SVG 占位 -->
      <div
        v-else-if="message.kind === 'image'"
        class="bubble image"
        :class="{ clickable: Boolean(imageSrc) && !message.uploading }"
        @click="onOpenImage"
      >
        <img v-if="imageSrc" :src="imageSrc" class="thumb-img" alt="图片消息" loading="lazy" @error="onImgError" />
        <svg v-else viewBox="0 0 160 100" class="thumb" aria-label="图片消息">
          <defs>
            <linearGradient :id="`sky-${message.id}`" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" :stop-color="`hsl(${hue} 70% 62%)`" />
              <stop offset="100%" :stop-color="`hsl(${hue} 60% 42%)`" />
            </linearGradient>
          </defs>
          <rect width="160" height="100" :fill="`url(#sky-${message.id})`" />
          <circle cx="122" cy="26" r="12" fill="#fff" opacity="0.85" />
          <path d="M0 100 L44 54 L74 82 L104 58 L160 100 Z" fill="rgba(12,32,64,.42)" />
          <path d="M0 100 L30 72 L58 92 L92 70 L160 100 Z" fill="rgba(12,32,64,.62)" />
        </svg>
        <div v-if="message.uploading" class="upload-mask">上传中…</div>
      </div>

      <!-- 文件 -->
      <div
        v-else-if="message.kind === 'file'"
        class="file-card"
        :class="{ clickable: !message.uploading }"
        :title="message.uploading ? '上传中' : '点击下载'"
        @click="!message.uploading && emit('download', message)"
      >
        <div class="file-icon" :class="message.fileType ?? 'other'">
          {{ iconLabel }}
        </div>
        <div class="file-meta">
          <div class="file-name">{{ message.fileName ?? '未命名文件' }}</div>
          <div class="file-size">{{ message.uploading ? '上传中…' : message.fileSize ?? '' }}</div>
        </div>
        <span class="file-dl" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3" />
          </svg>
        </span>
      </div>

      <div class="meta">
        <span>{{ message.time }}</span>
        <span v-if="message.edited" class="edited">已编辑</span>
        <span v-if="message.read" class="read">✓ {{ message.read }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.msg {
  display: flex;
  gap: var(--dt-space-3);
  max-width: 860px;
}

.msg.self {
  margin-left: auto;
  flex-direction: row-reverse;
}

.msg-avatar {
  margin-top: 2px;
}

/* 连续消息的头像占位，宽度与 md 头像一致（32px） */
.msg-avatar.ghost {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
}

/* 同一发送者的连续消息收紧间距，避免每条都像独立话题 */
.msg.compact {
  margin-top: -8px;
}

.msg-body {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.msg.self .msg-body {
  align-items: flex-end;
}

.sender {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  margin-bottom: var(--xf-space-1);
}

.role {
  margin-left: var(--dt-space-1);
}

/* 引用回复摘要：浅底卡片，不用左侧竖条做强调（项目风格禁止） */
.quote {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-1);
  max-width: 300px;
  margin-bottom: var(--dt-space-1);
  padding: var(--dt-space-2) var(--dt-space-3);
  border: none;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
  text-align: left;
  cursor: pointer;
}

.quote:disabled {
  cursor: default;
}

.quote:not(:disabled):hover {
  background: var(--dt-bg-hover);
}

.quote-author {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.quote-text {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
}

.bubble {
  max-width: 620px;
  padding: 10px 14px;
  /* 统一气泡形状（与 H5 端、原型一致）：12px 圆角，靠头像那一角切到 4px */
  border-radius: var(--xf-radius-bubble-notch) var(--xf-radius-bubble) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-base);
  line-height: var(--dt-lh-loose);
  color: var(--dt-text-primary);
  word-break: break-word;
  box-shadow: var(--dt-shadow-1);
}

.msg.self .bubble {
  background: var(--dt-brand);
  color: #fff;
  /* 己方：头像在右侧，切角换到右上 */
  border-radius: var(--xf-radius-bubble) var(--xf-radius-bubble-notch) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
}

.bubble.image {
  padding: 0;
  overflow: hidden;
  max-width: 260px;
  position: relative;
}

.bubble.image.clickable {
  cursor: zoom-in;
}

/* 真实图片：限宽限高 + 居中裁切，横竖图都不会把气泡撑变形 */
.thumb-img {
  display: block;
  max-width: 240px;
  max-height: 180px;
  width: auto;
  height: auto;
  object-fit: cover;
  background: var(--dt-bg-panel);
}

/* 上传中的遮罩：半透明盖住占位图，避免用户误以为已经发出去 */
.upload-mask {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  background: rgba(0, 0, 0, 0.36);
  color: #fff;
  font-size: var(--dt-fs-xs);
}

.thumb {
  width: 240px;
  height: 150px;
  display: block;
  cursor: zoom-in;
}

.file-card {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  width: 300px;
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-1);
}

.file-card.clickable {
  cursor: pointer;
}

.file-card.clickable:hover {
  background: var(--dt-bg-hover);
}

.file-icon {
  width: 32px;
  height: 32px;
  border-radius: var(--dt-radius-sm);
  display: grid;
  place-items: center;
  font-size: 10px;
  font-weight: var(--dt-fw-semibold);
  color: #fff;
  background: var(--dt-brand);
  flex-shrink: 0;
}

.file-icon.pdf {
  background: var(--xf-danger);
}
.file-icon.doc {
  background: var(--xf-av-1);
}
.file-icon.xls {
  background: var(--xf-av-3);
}
.file-icon.zip {
  background: var(--xf-purple);
}
.file-icon.other {
  background: var(--dt-text-tertiary);
}

.file-meta {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-size {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.file-dl {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
}

.file-dl:hover {
  background: var(--dt-bg-hover);
}

.file-dl svg {
  width: 16px;
  height: 16px;
}

.meta {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  margin-top: var(--xf-space-1);
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

.msg.self .meta {
  justify-content: flex-end;
}

.read {
  color: var(--dt-text-secondary);
}

.system-line {
  display: flex;
  justify-content: center;
}

.system-line span {
  padding: 2px 10px;
  border-radius: var(--dt-radius-full);
  background: rgba(31, 35, 41, 0.04);
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
}
</style>
