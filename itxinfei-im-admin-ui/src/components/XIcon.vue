<template>
  <svg
    class="x-icon"
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    :style="{ stroke: color }"
    :stroke-width="strokeWidth"
    fill="none"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path v-for="(d, i) in paths" :key="i" :d="d" />
  </svg>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ICONS } from './icons'

const props = withDefaults(
  defineProps<{ name: string; size?: number; color?: string; strokeWidth?: number }>(),
  { size: 18, color: 'var(--xf-text-regular)', strokeWidth: 1.7 },
)

const paths = computed(() => ICONS[props.name] ?? [])
</script>

<style scoped>
.x-icon {
  flex: none;
  display: block;
}
</style>
