<script setup lang="ts">
withDefaults(
  defineProps<{
    /** 列名 */
    label: string
    /** 排序 key，须与页面 useTable 的 sorters 对应 */
    k: string
    /** 当前排序 key */
    sortKey: string
    /** 当前排序方向 */
    sortDir: string
    /** 额外的列宽类，如 w-at */
    cls?: string
  }>(),
  { cls: '' },
)

const emit = defineEmits<{ (e: 'sort'): void }>()
</script>

<template>
  <!-- 表头排序单元格：在 el-table 的 #header 插槽里使用 -->
  <span :class="[cls, 'th--sort']" @click="emit('sort')">
    {{ label }}
    <span class="th__ar" :class="{ 'is-on': sortKey === k }">
      <i class="u" :class="{ 'is-act': sortKey === k && sortDir === 'asc' }" />
      <i class="d" :class="{ 'is-act': sortKey === k && sortDir === 'desc' }" />
    </span>
  </span>
</template>
