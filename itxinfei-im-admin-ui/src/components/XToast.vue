<template>
  <Teleport to="body">
    <TransitionGroup name="ts" tag="div" class="ts">
      <div v-for="t in toastState.items" :key="t.id" class="ts__item" :class="`is-${t.tone}`">
        <span class="ts__ic">
          <XIcon :name="iconOf(t.tone)" :size="15" :color="colorOf(t.tone)" />
        </span>
        <span class="ts__text">{{ t.text }}</span>
      </div>
    </TransitionGroup>
  </Teleport>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'
import { toastState, type ToastTone } from '@/components/toast'

function iconOf(t: ToastTone) {
  return t === 'success' ? 'checkCircle' : t === 'danger' ? 'alert' : t === 'warn' ? 'alert' : 'bell'
}
function colorOf(t: ToastTone) {
  return t === 'success' ? 'var(--c-success)' : t === 'danger' ? 'var(--c-danger)' : t === 'warn' ? 'var(--c-warn)' : 'var(--c-brand)'
}
</script>

<style scoped>
.ts {
  position: fixed;
  top: 76px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 90;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  pointer-events: none;
}

.ts__item {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 420px;
  padding: 10px 16px 10px 12px;
  border-radius: var(--xf-radius-lg);
  background: color-mix(in srgb, var(--xf-bg-card) 94%, transparent);
  border: 1px solid var(--bd-1);
  box-shadow: 0 12px 28px -10px color-mix(in srgb, var(--xf-text-primary) 24%, transparent),
    inset 3px 0 0 var(--c-brand);
  overflow: hidden;
}

.ts__item.is-success {
  box-shadow: 0 12px 28px -10px color-mix(in srgb, var(--xf-text-primary) 24%, transparent),
    inset 3px 0 0 var(--c-success);
}

.ts__item.is-danger {
  box-shadow: 0 12px 28px -10px color-mix(in srgb, var(--xf-text-primary) 24%, transparent),
    inset 3px 0 0 var(--c-danger);
}

.ts__item.is-warn {
  box-shadow: 0 12px 28px -10px color-mix(in srgb, var(--xf-text-primary) 24%, transparent),
    inset 3px 0 0 var(--c-warn);
}

.ts__ic {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.ts__text {
  line-height: 1.5;
}

.ts-enter-active,
.ts-leave-active {
  transition: opacity 0.24s ease, transform 0.24s cubic-bezier(0.22, 0.82, 0.24, 1);
}

.ts-enter-from,
.ts-leave-to {
  opacity: 0;
  transform: translateY(-10px) scale(0.96);
}
</style>
