<script setup lang="ts">
// 分页统一用 Element Plus el-pagination 渲染，对外仍保持原有 props / 事件，页面无需改。
withDefaults(
  defineProps<{
    total: number
    page: number
    pages?: number
    size: number
    /** 量词，默认「条」 */
    unit?: string
    sizeOptions?: number[]
  }>(),
  { unit: '条', sizeOptions: () => [10, 20, 50] },
)

const emit = defineEmits<{ (e: 'size', n: number): void; (e: 'page', n: number): void }>()
</script>

<template>
  <footer class="pager">
    <span class="muted">共 {{ total }} {{ unit }}</span>
    <el-pagination
      :current-page="page"
      :page-size="size"
      :total="total"
      :page-sizes="sizeOptions"
      layout="sizes, prev, pager, next"
      @current-change="(n: number) => emit('page', n)"
      @size-change="(n: number) => emit('size', n)"
    />
  </footer>
</template>
