<template>
  <!-- 勾选框本身没有可见文字，必须由调用方给出可读名称，否则读屏只会念「复选框」 -->
  <label class="xcheck" :class="{ 'is-disabled': disabled }">
    <input
      type="checkbox"
      :checked="checked"
      :indeterminate.prop="mixed"
      :disabled="disabled"
      :aria-label="label"
      @click.stop
      @change="$emit('toggle')"
    />
    <span class="xcheck__box">
      <XIcon v-if="checked" name="check" :size="11" />
      <i v-else-if="mixed" class="xcheck__dash" />
    </span>
  </label>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'

defineProps<{ checked?: boolean; mixed?: boolean; disabled?: boolean; label: string }>()
defineEmits<{ (e: 'toggle'): void }>()
</script>

<style scoped>
.xcheck {
  position: relative;
  display: inline-flex;
  width: 16px;
  height: 16px;
  flex: none;
  vertical-align: middle;
  cursor: pointer;
}

.xcheck input {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  opacity: 0;
  cursor: pointer;
}

.xcheck__box {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border: 1.5px solid var(--bd-1);
  border-radius: var(--xf-radius-sm);
  background: var(--xf-bg-card);
  color: var(--xf-text-inverse);
  transition: border-color 0.15s, background 0.15s;
}

.xcheck:hover .xcheck__box {
  border-color: var(--c-brand);
}

.xcheck input:checked + .xcheck__box,
.xcheck input:indeterminate + .xcheck__box {
  border-color: var(--c-brand);
  background: var(--c-brand);
}

.xcheck input:focus-visible + .xcheck__box {
  box-shadow: 0 0 0 3px var(--c-brand-50);
}

.xcheck__dash {
  width: 8px;
  height: 1.5px;
  border-radius: var(--xf-radius-sm);
  background: var(--xf-text-inverse);
}

.xcheck.is-disabled {
  cursor: not-allowed;
  opacity: 0.45;
}
</style>
