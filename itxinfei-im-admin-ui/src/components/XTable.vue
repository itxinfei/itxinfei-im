<template>
  <!-- 统一表格出口：内部为 Element Plus el-table，属性 / 事件 / 插槽全量透传 -->
  <ElTable v-bind="$attrs">
    <slot />
  </ElTable>
</template>

<script setup lang="ts">
import { ElTable } from 'element-plus'

defineOptions({ inheritAttrs: false })
</script>
