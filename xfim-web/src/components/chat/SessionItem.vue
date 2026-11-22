<script setup lang="ts">
import DAvatar from '@/components/base/DAvatar.vue'
import type { Session } from '@/mock'

defineProps<{ session: Session; active: boolean }>()
</script>

<template>
  <button
    type="button"
    class="session-item"
    :class="{ active }"
    :aria-current="active ? 'true' : undefined"
  >
    <DAvatar :name="session.name" size="lg" :square="session.group" :online="session.online" />
    <span class="info">
      <span class="row1">
        <span class="name ellipsis">
          {{ session.name }}
          <span v-if="session.group && session.members" class="members">({{ session.members }})</span>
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
  </button>
</template>

<style scoped>
.session-item {
  display: flex;
  width: 100%;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  text-align: left;
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.session-item:hover {
  background: var(--dt-bg-hover);
}

.session-item.active {
  background: var(--dt-bg-active);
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
  color: var(--dt-text-primary);
}

.members {
  color: var(--dt-text-secondary);
  font-weight: var(--dt-fw-regular);
  font-size: var(--dt-fs-xs);
}

.mute {
  color: var(--dt-text-tertiary);
}

.mute svg {
  width: 14px;
  height: 14px;
}

.time {
  margin-left: auto;
  color: var(--dt-text-tertiary);
  font-size: var(--dt-fs-xs);
  flex-shrink: 0;
}

.preview {
  flex: 1;
  min-width: 0;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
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
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-unread);
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  flex-shrink: 0;
}

.unread.muted {
  background: var(--dt-text-tertiary);
  border-radius: var(--dt-radius-sm);
}
</style>
