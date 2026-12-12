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
  /** 图片真正解码完成：高度变化后再把消息流钉到底部，避免首屏停在半截 */
  'image-loaded': []
  /** 右键菜单：坐标由父级用 clientX/clientY 定位浮层 */
  menu: [ChatMessage, MouseEvent]
  /** 悬浮快捷栏：回复只填入引用，不直接发送；更多仍走原右键菜单 */
  reply: [ChatMessage]
  forward: [ChatMessage]
  /** 点引用块跳回被引用的那条原消息 */
  'jump-quote': [string]
  /** 发送失败后点「重试」：父组件按原内容重发 */
  retry: [ChatMessage]
  /** 上传中点「取消」：父组件中断 XHR 并撤掉本地气泡 */
  'cancel-upload': [ChatMessage]
}>()

const imageSrc = computed(() => props.message.thumbUrl ?? props.message.fileUrl)
const progressText = computed(() =>
  typeof props.message.uploadProgress === 'number' ? `上传中 ${props.message.uploadProgress}%` : '上传中…',
)
/** 图标上显示真实扩展名（PDF/TXT/DOCX…），比统一写 FILE 更容易一眼分辨 */
const iconLabel = computed(() => {
  const ext = (props.message.fileName ?? '').split('.').pop() ?? ''
  return ext && ext.length <= 4 ? ext.toUpperCase() : 'FILE'
})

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
    <!-- 名字单独占一行，头像和气泡从下一行同一条基线开始：这是钉钉/微信群聊的做法，
         头像不再对着名字，避免别人的气泡比头像矮半截 -->
    <div v-if="!message.self && !compact" class="sender">
      <span class="sender-name">{{ message.author }}</span>
      <span class="sender-meta">
        <span class="sender-time">{{ message.time }}</span>
        <span v-if="message.edited" class="edited">已编辑</span>
      </span>
    </div>

    <DAvatar :name="message.author" :src="message.avatar" size="chat" class="msg-avatar" ring />

    <div class="msg-body">
      <!-- 引用回复：白卡贴在气泡上方，与 H5 同层级；原消息撤回时后端已替换为占位文案 -->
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
        <img
          v-if="imageSrc"
          :src="imageSrc"
          class="thumb-img"
          alt="图片消息"
          loading="lazy"
          @load="emit('image-loaded')"
          @error="onImgError"
        />
        <svg v-else viewBox="0 0 160 100" class="thumb" aria-label="图片消息">
          <rect width="160" height="100" class="ph-bg" />
          <rect x="48" y="34" width="64" height="38" rx="3" class="ph-frame" />
          <circle cx="60" cy="45" r="4" class="ph-fill" />
          <path d="M50 68l16-14 12 10 9-7 23 22" class="ph-frame" />
        </svg>
        <div v-if="message.uploading" class="upload-mask">
          <span>{{ progressText }}</span>
          <button class="upload-cancel" type="button" @click.stop="emit('cancel-upload', message)">取消</button>
        </div>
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
          <div class="file-size">{{ message.uploading ? progressText : message.fileSize ?? '' }}</div>
        </div>
        <button
          v-if="message.uploading"
          class="file-cancel"
          type="button"
          @click.stop="emit('cancel-upload', message)"
        >
          取消
        </button>
        <span v-else class="file-dl" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3" />
          </svg>
        </span>
      </div>

      <div v-if="message.self" class="meta">
        <span>{{ message.time }}</span>
        <span v-if="message.edited" class="edited">已编辑</span>
        <span v-if="message.read" class="read" :class="{ fail: message.read === '发送失败' }">
          {{ message.read }}
        </span>
        <button
          v-if="message.read === '发送失败'"
          class="retry"
          type="button"
          @click="emit('retry', message)"
        >
          重试
        </button>
      </div>
    </div>

    <!-- 悬浮快捷栏：把最高频的「回复 / 转发 / 更多」从右键里拎出来；不改变消息本身宽度 -->
    <div class="msg-actions" role="toolbar" aria-label="消息操作">
      <button type="button" @click="emit('reply', message)">回复</button>
      <button
        v-if="message.kind === 'text' || Boolean(message.fileId)"
        type="button"
        @click="emit('forward', message)"
      >
        转发
      </button>
      <button type="button" @click="emit('menu', message, $event)">更多</button>
    </div>
  </div>
</template>

<style scoped>
.msg {
  position: relative;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: start;
  column-gap: var(--dt-space-2);
  width: fit-content;
  max-width: 860px;
}

/* 悬浮操作条：默认藏起来，鼠标停在消息上才出现，不占消息流高度 */
.msg-actions {
  position: absolute;
  right: 0;
  bottom: calc(-1 * var(--dt-space-6));
  z-index: 3;
  display: flex;
  gap: 2px;
  padding: 2px;
  border: 1px solid var(--dt-border-light);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  box-shadow: var(--dt-shadow-1);
  opacity: 0;
  pointer-events: none;
  transform: translateY(2px);
  transition:
    opacity 0.12s ease,
    transform 0.12s ease;
}

.msg-actions button {
  padding: 3px 7px;
  border: none;
  border-radius: var(--dt-radius-sm);
  background: transparent;
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  line-height: 1.3;
  cursor: pointer;
  white-space: nowrap;
}

.msg-actions button:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.msg:hover .msg-actions,
.msg:focus-within .msg-actions {
  opacity: 1;
  pointer-events: auto;
  transform: translateY(0);
}

.msg.self {
  grid-template-columns: minmax(0, 1fr) auto;
  margin-left: auto;
}

/* 头像固定在气泡那一行的顶端：和气泡同一条线，不跟上面的昵称对齐 */
.msg-avatar {
  grid-column: 1;
  grid-row: 2;
}

/* 同一发送者的连续消息收紧间距；头像仍各自独立，只压行距不压头像 */
.msg.compact {
  margin-top: -4px;
}

.msg.compact .msg-avatar,
.msg.compact .msg-body {
  grid-row: 1;
}

.msg-body {
  display: flex;
  flex-direction: column;
  grid-column: 2;
  grid-row: 2;
  align-items: flex-start;
  min-width: 0;
}

.msg.self .msg-avatar {
  grid-column: 2;
  grid-row: 1;
}

.msg.self .msg-body {
  grid-column: 1;
  grid-row: 1;
  align-items: flex-end;
}

.sender {
  grid-column: 2;
  grid-row: 1;
  display: flex;
  width: 100%;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--xf-space-2);
  margin-bottom: var(--xf-space-1);
  font-size: var(--dt-fs-xs);
  line-height: 1.2;
}

.sender-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-regular);
}

.sender-meta {
  display: inline-flex;
  align-items: baseline;
  gap: var(--xf-space-2);
  flex-shrink: 0;
}

.sender-time,
.edited {
  color: var(--dt-text-tertiary);
}

/* 引用回复摘要：白卡 + 细边，贴在气泡上方；和 H5 同一套层级，不用左侧竖条做强调 */
.quote {
  display: flex;
  flex-direction: column;
  gap: 4px;
  /* 引用摘要跟随可用宽度，窄会话面板里不被裁切 */
  max-width: min(560px, 100%);
  margin-bottom: 4px;
  padding: 8px 10px;
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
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
  color: var(--dt-text-tertiary);
}

.quote-text {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-secondary);
}

.bubble {
  max-width: 560px;
  padding: 10px 14px;
  /* 统一气泡形状（与 H5 端、原型一致）：12px 圆角，靠头像那一角切到 4px */
  border-radius: var(--xf-radius-bubble-notch) var(--xf-radius-bubble) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-base);
  line-height: 1.5;
  color: var(--dt-text-primary);
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
  box-shadow: var(--dt-shadow-1);
}

.msg.self .bubble {
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  /* 己方：头像在右侧，切角换到右上 */
  border-radius: var(--xf-radius-bubble) var(--xf-radius-bubble-notch) var(--xf-radius-bubble)
    var(--xf-radius-bubble);
}

/* 图片消息和 H5 一样收进白色相框：外层 12px，内图 8px，己方也不用整块品牌蓝 */
.bubble.image,
.msg.self .bubble.image {
  padding: 3px;
  overflow: hidden;
  max-width: 340px;
  position: relative;
  border-radius: var(--xf-radius-bubble);
  background: var(--dt-bg-card);
}

.bubble.image.clickable {
  cursor: zoom-in;
}

/* 真实图片：限宽限高 + 居中裁切，横竖图都不会把气泡撑变形 */
.thumb-img {
  display: block;
  /* 桌面宽屏给到 320×240，窄会话栏里再由外层相框限住，点图看大图不变 */
  max-width: min(320px, 100%);
  max-height: 240px;
  width: auto;
  height: auto;
  object-fit: cover;
  border-radius: var(--dt-radius-lg);
  background: var(--dt-bg-panel);
}

/* 上传中的遮罩：半透明盖住占位图，避免用户误以为已经发出去 */
.upload-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  background: rgba(0, 0, 0, 0.36);
  color: var(--dt-text-inverse);
  font-size: var(--dt-fs-xs);
}

/* 上传遮罩里的取消是唯一出口：按钮本身要够看清，不做成半透明小字 */
.upload-cancel {
  padding: 2px 10px;
  border: 1px solid var(--dt-bg-card);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
  font-size: var(--dt-fs-xs);
  line-height: 1.4;
  cursor: pointer;
}

.upload-cancel:hover {
  color: var(--dt-brand);
}

.thumb {
  width: 240px;
  height: 150px;
  display: block;
  border-radius: var(--dt-radius-lg);
  cursor: zoom-in;
}

.ph-bg {
  fill: var(--dt-bg-soft);
}

.ph-frame {
  fill: none;
  stroke: var(--dt-text-tertiary);
  stroke-width: 1.5;
}

.ph-fill {
  fill: var(--dt-text-tertiary);
}

.file-card {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  /* 固定 300px 在窄会话栏会横向溢出，改为跟随容器、上限 300 */
  width: min(300px, 100%);
  padding: var(--dt-space-3);
  border-radius: var(--xf-radius-bubble);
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
  color: var(--dt-brand);
  background: var(--dt-brand-light);
  flex-shrink: 0;
}

/* 文件类型不再各用一套红绿紫：扩展名本身够区分，卡片只保留一个品牌蓝焦点 */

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

/* 上传中把下载图标换成一个明确的「取消」，避免用户点卡片没反应 */
.file-cancel {
  flex: none;
  height: 28px;
  padding: 0 var(--dt-space-2);
  border: 1px solid var(--dt-border);
  border-radius: var(--dt-radius-sm);
  background: var(--dt-bg-card);
  color: var(--dt-text-secondary);
  font-size: var(--dt-fs-xs);
  cursor: pointer;
}

.file-cancel:hover {
  border-color: var(--dt-border);
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.file-dl svg {
  width: 16px;
  height: 16px;
}

.meta {
  display: flex;
  align-items: center;
  gap: var(--xf-space-2);
  margin-top: 6px;
  padding: 0 var(--xf-space-1);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.msg.self .meta {
  justify-content: flex-end;
}

.read {
  color: var(--dt-text-secondary);
}

.read.fail {
  color: var(--dt-danger);
}

/* 失败消息必须有下一步，而不是只让用户看到一行红字 */
.retry {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--dt-brand);
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-medium);
  cursor: pointer;
}

.retry:hover {
  text-decoration: underline;
}

.system-line {
  display: flex;
  justify-content: center;
}

/* 系统提示与 H5 一致：只留一行弱化文字，不再套灰色胶囊 */
.system-line span {
  padding: 0;
  background: transparent;
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
}
</style>
