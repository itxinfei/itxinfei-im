<script setup lang="ts">
import { onBeforeUnmount, watch, ref } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    title?: string
    width?: number
    closeOnMask?: boolean
  }>(),
  { title: '', width: 480, closeOnMask: true },
)

const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()

const panel = ref<HTMLElement | null>(null)

function close() {
  emit('update:modelValue', false)
}

function onMask() {
  if (props.closeOnMask) close()
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') close()
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) {
      window.addEventListener('keydown', onKeydown)
      requestAnimationFrame(() => panel.value?.focus())
    } else {
      window.removeEventListener('keydown', onKeydown)
    }
  },
)

onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <Teleport to="body">
    <Transition name="d-modal">
      <div v-if="modelValue" class="d-modal-mask" @mousedown.self="onMask">
        <div
          ref="panel"
          class="d-modal"
          role="dialog"
          aria-modal="true"
          :aria-label="title"
          tabindex="-1"
          :style="{ width: `${width}px` }"
        >
          <header class="d-modal-head">
            <h2>{{ title }}</h2>
            <button class="close" type="button" aria-label="关闭" @click="close">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <path d="M18 6L6 18M6 6l12 12" />
              </svg>
            </button>
          </header>
          <div class="d-modal-body">
            <slot />
          </div>
          <footer v-if="$slots.footer" class="d-modal-foot">
            <slot name="footer" />
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.d-modal-mask {
  position: fixed;
  inset: 0;
  z-index: var(--dt-z-modal);
  display: grid;
  place-items: center;
  background: var(--dt-bg-mask);
  backdrop-filter: blur(2px);
}

.d-modal {
  max-height: 86vh;
  display: flex;
  flex-direction: column;
  background: var(--dt-bg-card);
  border-radius: var(--dt-radius-xl);
  box-shadow: var(--dt-shadow-3);
  outline: none;
  overflow: hidden;
}

.d-modal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--dt-space-4) var(--dt-space-5);
  border-bottom: 1px solid var(--dt-border-light);
}

.d-modal-head h2 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.close {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
}

.close:hover {
  background: var(--dt-bg-hover);
  color: var(--dt-text-primary);
}

.close svg {
  width: 16px;
  height: 16px;
}

.d-modal-body {
  padding: var(--dt-space-5);
  overflow-y: auto;
  font-size: var(--dt-fs-base);
  color: var(--dt-text-regular);
}

.d-modal-foot {
  display: flex;
  justify-content: flex-end;
  gap: var(--dt-space-3);
  padding: var(--dt-space-3) var(--dt-space-5) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.d-modal-enter-active,
.d-modal-leave-active {
  transition: opacity var(--dt-duration-base) var(--dt-ease);
}

.d-modal-enter-from,
.d-modal-leave-to {
  opacity: 0;
}
</style>
