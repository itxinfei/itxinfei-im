<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    modelValue: boolean
    disabled?: boolean
    label?: string
  }>(),
  { disabled: false, label: '' },
)

const emit = defineEmits<{ 'update:modelValue': [value: boolean]; change: [value: boolean] }>()

function toggle() {
  if (props.disabled) return
  const next = !props.modelValue
  emit('update:modelValue', next)
  emit('change', next)
}

function onKey(e: KeyboardEvent) {
  if (e.key === ' ' || e.key === 'Enter') {
    e.preventDefault()
    toggle()
  }
}
</script>

<template>
  <button
    type="button"
    class="d-switch"
    :class="{ on: modelValue }"
    role="switch"
    :aria-checked="modelValue"
    :aria-label="label"
    :disabled="disabled"
    @click="toggle"
    @keydown="onKey"
  >
    <span class="knob" />
  </button>
</template>

<style scoped>
.d-switch {
  position: relative;
  width: 40px;
  height: 22px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.d-switch.on {
  background: var(--dt-brand);
}

.d-switch:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.knob {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: var(--dt-text-inverse);
  box-shadow: var(--dt-shadow-1);
  transition: transform var(--dt-duration-fast) var(--dt-ease);
}

.d-switch.on .knob {
  transform: translateX(18px);
}
</style>
