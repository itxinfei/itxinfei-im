<template>
  <Teleport to="body">
    <Transition name="dr">
      <div v-if="modelValue" class="dr" @mousedown.self="close">
        <section class="dr__panel" :style="{ width: `${width}px` }" role="dialog" aria-modal="true" :aria-label="title">
          <header class="dr__head">
            <div class="dr__hd">
              <h3>{{ title }}</h3>
              <p v-if="subtitle">{{ subtitle }}</p>
            </div>
            <button class="dr__x" aria-label="关闭" @click="close">
              <XIcon name="close" :size="16" />
            </button>
          </header>

          <div class="dr__body">
            <slot />
          </div>

          <footer v-if="$slots.footer" class="dr__foot">
            <slot name="footer" />
          </footer>
        </section>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { watch, onUnmounted } from 'vue'
import XIcon from '@/components/XIcon.vue'

const props = withDefaults(
  defineProps<{ modelValue: boolean; title: string; subtitle?: string; width?: number }>(),
  { width: 460 },
)

const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>()

function close() {
  emit('update:modelValue', false)
}

function onKey(e: KeyboardEvent) {
  if (e.key === 'Escape' && props.modelValue) close()
}

window.addEventListener('keydown', onKey)
onUnmounted(() => window.removeEventListener('keydown', onKey))

watch(
  () => props.modelValue,
  (v) => {
    document.body.style.overflow = v ? 'hidden' : ''
  },
)
onUnmounted(() => {
  document.body.style.overflow = ''
})
</script>

<style scoped>
.dr {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  justify-content: flex-end;
  background: var(--xf-bg-mask);
  backdrop-filter: blur(2px);
}

.dr__panel {
  max-width: 92vw;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-card);
  border-radius: var(--r-3) 0 0 var(--r-3);
  box-shadow: -18px 0 44px -12px color-mix(in srgb, var(--xf-text-primary) 28%, transparent);
  overflow: hidden;
}

.dr__head {
  flex: none;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-4) var(--sp-4) 14px;
  border-bottom: 1px solid var(--bd-2);
}

.dr__hd h3 {
  font-size: var(--fs-4);
  font-weight: 650;
  letter-spacing: -0.3px;
  color: var(--t-1);
}

.dr__hd p {
  margin-top: 4px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.dr__x {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: var(--xf-radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--t-3);
  cursor: pointer;
  transition: background 0.18s, color 0.18s;
}

.dr__x:hover {
  background: var(--bg-soft);
  color: var(--t-1);
}

.dr__body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: var(--sp-4);
}

.dr__foot {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px var(--sp-4);
  border-top: 1px solid var(--bd-2);
  background: var(--bg-brand-ghost);
}

.dr__foot :deep(.grow) {
  flex: 1;
}

.dr-enter-active,
.dr-leave-active {
  transition: opacity 0.22s ease;
}

.dr-enter-from,
.dr-leave-to {
  opacity: 0;
}

.dr-enter-active .dr__panel {
  transition: transform 0.34s cubic-bezier(0.22, 0.82, 0.24, 1);
}

.dr-enter-from .dr__panel,
.dr-leave-to .dr__panel {
  transform: translateX(28px);
}
</style>
