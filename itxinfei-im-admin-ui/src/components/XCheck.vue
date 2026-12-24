<template>
  <!-- 勾选统一用 Element Plus el-checkbox；点击冒泡由调用方按需处理，这里先拦住，保持原行为 -->
  <el-checkbox
    :model-value="checked"
    :indeterminate="mixed"
    :disabled="disabled"
    :label="label"
    @change="emit('toggle')"
    @click.stop
  />
</template>

<script setup lang="ts">
defineProps<{ checked?: boolean; mixed?: boolean; disabled?: boolean; label: string }>()
const emit = defineEmits<{ (e: 'toggle'): void }>()
</script>
