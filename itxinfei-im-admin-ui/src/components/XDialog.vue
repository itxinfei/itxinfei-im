<template>
  <Teleport to="body">
    <Transition name="dlg">
      <div v-if="modelValue" class="dlg" @mousedown.self="cancel">
        <div class="dlg__box" role="dialog" aria-modal="true">
          <span class="dlg__ic" :class="`is-${tone}`">
            <XIcon
              :name="tone === 'danger' ? 'alert' : 'checkCircle'"
              :size="20"
              color="var(--xf-text-inverse)"
            />
          </span>
          <h3>{{ title }}</h3>
          <p>{{ desc }}</p>
          <footer class="dlg__act">
            <button class="btn btn--ghost" @click="cancel">取消</button>
            <button class="btn" :class="tone === 'danger' ? 'btn--danger' : 'btn--primary'" @click="confirm">
              {{ confirmText }}
            </button>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'

withDefaults(
  defineProps<{
    modelValue: boolean
    title: string
    desc: string
    confirmText?: string
    tone?: 'danger' | 'primary'
  }>(),
  { confirmText: '确认', tone: 'primary' },
)

const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'confirm'): void }>()

function cancel() {
  emit('update:modelValue', false)
}
function confirm() {
  emit('confirm')
  emit('update:modelValue', false)
}
</script>

<style scoped>
.dlg {
  position: fixed;
  inset: 0;
  z-index: 70;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--sp-4);
  background: var(--xf-bg-mask);
  backdrop-filter: blur(3px);
}

.dlg__box {
  width: 100%;
  max-width: 400px;
  padding: 26px var(--sp-4) var(--sp-4);
  border-radius: var(--r-3);
  background: var(--xf-bg-card);
  box-shadow: 0 28px 60px -20px color-mix(in srgb, var(--xf-text-primary) 42%, transparent);
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.dlg__ic {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 14px;
}

.dlg__ic.is-danger {
  background: var(--grad-danger);
  box-shadow: 0 10px 22px -10px color-mix(in srgb, var(--xf-danger) 90%, transparent);
}

.dlg__ic.is-primary {
  background: var(--grad-brand);
  box-shadow: 0 10px 22px -10px color-mix(in srgb, var(--xf-brand) 90%, transparent);
}

.dlg__box h3 {
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.dlg__box p {
  margin-top: 8px;
  font-size: var(--fs-2);
  line-height: 1.7;
  color: var(--t-3);
}

.dlg__act {
  width: 100%;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: var(--sp-4);
}

.dlg__act .btn {
  height: 38px;
  justify-content: center;
}

.dlg-enter-active,
.dlg-leave-active {
  transition: opacity 0.18s ease;
}

.dlg-enter-from,
.dlg-leave-to {
  opacity: 0;
}

.dlg-enter-active .dlg__box {
  transition: transform 0.22s cubic-bezier(0.2, 0.9, 0.3, 1);
}

.dlg-enter-from .dlg__box,
.dlg-leave-to .dlg__box {
  transform: scale(0.96) translateY(6px);
}
</style>
