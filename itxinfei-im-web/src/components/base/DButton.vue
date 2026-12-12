<script setup lang="ts">
withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary' | 'ghost' | 'text' | 'danger' | 'warning'
    size?: 'md' | 'sm'
    block?: boolean
    disabled?: boolean
    loading?: boolean
    type?: 'button' | 'submit'
  }>(),
  { variant: 'secondary', size: 'md', block: false, disabled: false, loading: false, type: 'button' },
)
</script>

<template>
  <button
    :type="type"
    class="d-button"
    :class="[`v-${variant}`, `s-${size}`, { block, loading }]"
    :disabled="disabled || loading"
  >
    <span v-if="loading" class="spinner" aria-hidden="true" />
    <slot />
  </button>
</template>

<style scoped>
.d-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--dt-space-2);
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-4);
  border-radius: var(--dt-radius-md);
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-medium);
  white-space: nowrap;
  transition: background var(--dt-duration-fast) var(--dt-ease),
    border-color var(--dt-duration-fast) var(--dt-ease),
    color var(--dt-duration-fast) var(--dt-ease);
}

.d-button.s-sm {
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  font-size: var(--dt-fs-xs);
  /* 小号按钮里图标 14px + 13px 字，8px 间距太松，内聚到 4px；
     原先六个页面各写了一条 :deep 覆盖来压这个间距，收到组件里统一管。 */
  gap: var(--dt-space-1);
}

.d-button.block {
  width: 100%;
}

.d-button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.v-primary {
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
}
.v-primary:hover:not(:disabled) {
  background: var(--dt-brand-hover);
}
.v-primary:active:not(:disabled) {
  background: var(--dt-brand-active);
}

.v-secondary {
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-regular);
}
.v-secondary:hover:not(:disabled) {
  border-color: var(--dt-brand);
  color: var(--dt-brand);
}

.v-ghost {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}
.v-ghost:hover:not(:disabled) {
  background: color-mix(in srgb, var(--xf-brand) 12%, var(--dt-text-inverse));
}

.v-text {
  background: transparent;
  color: var(--dt-text-regular);
  padding: 0 var(--dt-space-2);
}
.v-text:hover:not(:disabled) {
  background: var(--dt-bg-hover);
}

.v-danger {
  background: var(--dt-danger);
  color: var(--dt-text-inverse);
}
.v-danger:hover:not(:disabled) {
  filter: brightness(0.94);
}

.v-warning {
  background: var(--dt-warning);
  color: var(--dt-text-inverse);
}
.v-warning:hover:not(:disabled) {
  filter: brightness(0.94);
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid currentColor;
  border-top-color: transparent;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
