<script setup lang="ts">
import { computed } from 'vue'
import XIcon from './XIcon.vue'

const props = withDefaults(
  defineProps<{
    total: number
    page: number
    pages: number
    size: number
    /** 量词，默认「条」 */
    unit?: string
    sizeOptions?: number[]
  }>(),
  { unit: '条', sizeOptions: () => [10, 20, 50] },
)

const emit = defineEmits<{ (e: 'size', n: number): void; (e: 'page', n: number): void }>()

/** 页数多时只显示 7 个连续页码，跟随当前页滑动 */
const shown = computed<number[]>(() => {
  if (props.pages <= 7) return Array.from({ length: props.pages }, (_, i) => i + 1)
  const start = Math.max(1, Math.min(props.page - 3, props.pages - 6))
  return Array.from({ length: 7 }, (_, i) => start + i)
})
</script>

<template>
  <footer class="pager">
    <span class="muted">共 {{ total }} {{ unit }}</span>
    <select class="pg-size" :value="size" @change="emit('size', Number(($event.target as HTMLSelectElement).value))">
      <option v-for="n in sizeOptions" :key="n" :value="n">{{ n }} {{ unit }}/页</option>
    </select>
    <span class="grow" />
    <button class="ibtn" aria-label="上一页" :disabled="page === 1" @click="emit('page', page - 1)">
      <XIcon name="chevronLeft" :size="15" />
    </button>
    <button
      v-for="p in shown"
      :key="p"
      class="pg"
      :class="{ 'is-on': p === page }"
      :aria-label="`第 ${p} 页`"
      :aria-current="p === page ? 'page' : undefined"
      @click="emit('page', p)"
    >
      {{ p }}
    </button>
    <button class="ibtn" aria-label="下一页" :disabled="page === pages" @click="emit('page', page + 1)">
      <XIcon name="chevronRight" :size="15" />
    </button>
  </footer>
</template>
