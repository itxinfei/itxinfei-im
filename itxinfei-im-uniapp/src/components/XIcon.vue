<template>
  <svg
    class="x-icon"
    viewBox="0 0 24 24"
    :style="{ width: size + 'px', height: size + 'px' }"
    preserveAspectRatio="xMidYMid meet"
  >
    <path
      v-for="(d, i) in paths"
      :key="i"
      :d="d"
      fill="none"
      :style="{ stroke: color, strokeWidth: String(strokeWidth) }"
      stroke-linecap="round"
      stroke-linejoin="round"
    />
  </svg>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ICONS } from './icons'

const props = withDefaults(
  defineProps<{
    name: string
    size?: number
    color?: string
    strokeWidth?: number
  }>(),
  { size: 18, color: 'var(--t-2)', strokeWidth: 1.6 }
)

const paths = computed(() => ICONS[props.name] || [])
</script>

<style scoped>
.x-icon {
  flex: none;
  display: block;
}
</style>
