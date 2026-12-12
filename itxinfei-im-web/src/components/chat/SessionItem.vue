<script setup lang="ts">
import DAvatar from '@/components/base/DAvatar.vue'
import type { Session } from '@/mock'

defineProps<{ session: Session; active: boolean }>()

/** open 用事件而不是靠父级透传原生 click：根节点已从 button 换成 div（内部要放操作按钮） */
const emit = defineEmits<{
  (e: 'open', session: Session): void
  (e: 'toggle-pin', session: Session): void
  (e: 'toggle-mute', session: Session): void
  (e: 'mark-unread', session: Session): void
  (e: 'snooze', session: Session): void
}>()
</script>

<template>
  <div
    class="session-item"
    :class="{ active, 'has-unread': Boolean(session.unread), muted: session.muted }"
    role="button"
    tabindex="0"
    :aria-current="active ? 'true' : undefined"
    @click="emit('open', session)"
    @keydown.enter.prevent="emit('open', session)"
    @keydown.space.prevent="emit('open', session)"
  >
    <DAvatar
      :name="session.name"
      size="lg"
      :square="session.group || Boolean(session.icon)"
      :online="session.online"
      :selected="active"
      :src="session.avatar"
      :faces="session.faces"
      :icon="session.icon"
      ring
    />
    <span class="info">
      <span class="row1">
        <span class="name ellipsis">
          {{ session.name }}
          <span v-if="session.group && session.members" class="members">({{ session.members }})</span>
        </span>
        <span v-if="session.pinned" class="pinned-mark" aria-label="已置顶">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
            <path d="M9 4h6l-1 6 4 4v2H6v-2l4-4-1-6z" />
            <path d="M12 16v5" />
          </svg>
        </span>
        <span v-if="session.muted" class="mute" aria-label="免打扰">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <path d="M11 5L6 9H2v6h4l5 4V5z" />
            <path d="M22 9l-6 6M16 9l6 6" />
          </svg>
        </span>
        <span class="time">{{ session.time }}</span>
      </span>
      <span class="row2">
        <span class="preview ellipsis">
          <template v-if="session.at">
            <span class="at">[有人@你]</span>
          </template>
          <template v-if="session.draft">
            <span class="draft">[草稿]</span>
          </template>
          {{ session.preview }}
        </span>
        <span v-if="session.unread" class="unread" :class="{ muted: session.muted }">
          {{ session.unread > 99 ? '99+' : session.unread }}
        </span>
      </span>
    </span>

    <!-- 悬浮操作：置顶 / 免打扰，点一下即生效，不打断会话切换 -->
    <span class="actions">
      <button
        class="act"
        :class="{ on: session.pinned }"
        type="button"
        :aria-label="session.pinned ? '取消置顶' : '置顶会话'"
        @click.stop="emit('toggle-pin', session)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
          <path d="M9 4h6l-1 6 4 4v2H6v-2l4-4-1-6z" />
          <path d="M12 16v5" />
        </svg>
      </button>
      <button
        class="act"
        v-if="!active && !session.unread"
        type="button"
        aria-label="标为未读"
        title="标为未读"
        @click.stop="emit('mark-unread', session)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
          <rect x="3" y="5" width="18" height="14" rx="2" />
          <path d="M3.5 6.5L12 13l8.5-6.5" />
          <circle cx="18" cy="6" r="3" fill="currentColor" stroke="none" />
        </svg>
      </button>
      <button
        class="act"
        v-if="!active"
        type="button"
        aria-label="稍后处理"
        title="稍后处理"
        @click.stop="emit('snooze', session)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3.5 2" />
        </svg>
      </button>
      <button
        class="act"
        :class="{ on: session.muted }"
        type="button"
        :aria-label="session.muted ? '关闭免打扰' : '开启免打扰'"
        @click.stop="emit('toggle-mute', session)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
          <path d="M13.7 21a2 2 0 0 1-3.4 0" />
          <path d="M18.6 15H5.4a1 1 0 0 1-.7-1.7A5 5 0 0 1 6 9a5 5 0 0 1 .4-1.3" />
          <path d="M8.4 3.6A5 5 0 0 1 18 9c0 1.3.4 2.5 1 3.5" />
          <path d="M2 2l20 20" />
        </svg>
      </button>
    </span>
  </div>
</template>

<style scoped>
.session-item {
  position: relative;
  display: flex;
  width: 100%;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  text-align: left;
  cursor: pointer;
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.session-item:hover {
  background: var(--dt-bg-hover);
}

.session-item.active {
  background: var(--dt-brand-light);
}

.info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 3px;
}

.row1,
.row2 {
  display: flex;
  align-items: center;
  gap: var(--dt-space-1);
  min-width: 0;
}

.name {
  flex: 1;
  min-width: 0;
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-regular);
}

/* 当前会话和真正未读的会话才升到 primary + 600，已读会话统一退一档 */
.session-item.active .name,
.session-item.has-unread:not(.muted):not(.active) .name {
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-semibold);
}

.members {
  color: var(--dt-text-secondary);
  font-weight: var(--dt-fw-regular);
  font-size: var(--dt-fs-xs);
}

.mute,
.pinned-mark {
  display: flex;
  color: var(--dt-text-tertiary);
}

.mute svg,
.pinned-mark svg {
  width: 14px;
  height: 14px;
}

.time {
  margin-left: auto;
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
  flex-shrink: 0;
}

.session-item.has-unread:not(.muted):not(.active) .time {
  color: var(--dt-text-regular);
}

.preview {
  flex: 1;
  min-width: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.session-item.active .preview,
.session-item.has-unread:not(.muted):not(.active) .preview {
  color: var(--dt-text-regular);
}

.at {
  color: var(--dt-danger);
  margin-right: 2px;
}

.draft {
  color: var(--dt-text-tertiary);
  margin-right: 2px;
}

.unread {
  min-width: 16px;
  height: 16px;
  padding: 0 var(--dt-space-1);
  border-radius: var(--dt-radius-full);
  background: var(--dt-unread);
  color: var(--dt-text-inverse);
  font-size: 10px;
  line-height: 16px;
  text-align: center;
  flex-shrink: 0;
}

.unread.muted {
  background: var(--dt-text-tertiary);
  border-radius: var(--dt-radius-sm);
}

.actions {
  position: absolute;
  top: var(--dt-space-2);
  right: var(--dt-space-2);
  display: flex;
  gap: 1px;
  opacity: 0;
  pointer-events: none;
  transition: opacity var(--dt-duration-fast) var(--dt-ease);
}

/* 悬浮或选中时才露出操作，平时保持列表干净；同时让出时间位避免文字重叠 */
.session-item:hover .actions,
.session-item.active .actions {
  opacity: 1;
  pointer-events: auto;
}

/* 悬浮/选中时用可点的置顶、免打扰按钮替代静态图标，避免同一个状态出现两遍 */
.session-item:hover .pinned-mark,
.session-item:hover .mute,
.session-item.active .pinned-mark,
.session-item.active .mute,
.session-item:hover .time,
.session-item.active .time {
  display: none;
}

/* 给右上操作按钮留位；已读且未选中的会话 4 个按钮，当前/未读会话只露 3 个 */
.session-item:hover .row1 {
  padding-right: calc(var(--dt-space-8) + var(--dt-space-6));
}

.session-item.active .row1,
.session-item.has-unread:hover .row1 {
  padding-right: var(--dt-space-8);
}

.act {
  display: grid;
  place-items: center;
  width: 18px;
  height: 18px;
  border: 0;
  border-radius: var(--dt-radius-sm);
  background: transparent;
  color: var(--dt-text-secondary);
  cursor: pointer;
}

.act:hover {
  background: var(--dt-bg-card);
  color: var(--dt-brand);
}

.act.on {
  color: var(--dt-brand);
}

.act svg {
  width: 14px;
  height: 14px;
}
</style>
