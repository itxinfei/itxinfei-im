<template>
  <span class="x-av" :style="style" :title="name">{{ initials }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{ name: string; size?: number; square?: boolean; seed?: string }>(),
  { size: 36, square: false, seed: '' },
)

const PALETTE = [
  'var(--xf-av-1)',
  'var(--xf-av-2)',
  'var(--xf-av-3)',
  'var(--xf-av-4)',
  'var(--xf-av-5)',
  'var(--xf-av-6)',
  'var(--xf-av-9)',
  'var(--xf-av-10)',
]

function hash(str: string) {
  let h = 2166136261
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i)
    h = Math.imul(h, 16777619) >>> 0
  }
  return h
}

const initials = computed(() => {
  const n = props.name.trim()
  if (!n) return '?'
  // 中文取首字，英文取首字母
  if (/[\u4e00-\u9fa5]/.test(n)) return n.slice(0, 1)
  return n.slice(0, 1).toUpperCase()
})

const style = computed(() => {
  // 传了 seed（如工号）就用它定色，改名不会让头像变色
  const color = PALETTE[hash(props.seed || props.name) % PALETTE.length]
  return {
    width: `${props.size}px`,
    height: `${props.size}px`,
    fontSize: `${Math.round(props.size * 0.42)}px`,
    borderRadius: props.square ? 'var(--r-2)' : '50%',
    background: `linear-gradient(140deg, ${color}, color-mix(in srgb, ${color} 80%, transparent))`,
  }
})
</script>

<style scoped>
.x-av {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  color: var(--xf-text-inverse);
  font-weight: 600;
  letter-spacing: 0.2px;
  box-shadow: 0 2px 6px -1px color-mix(in srgb, var(--xf-text-primary) 18%, transparent);
  user-select: none;
}
</style>
