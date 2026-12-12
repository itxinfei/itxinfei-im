<template>
  <router-view />
  <XToast />
</template>

<script setup lang="ts">
// 全局壳：具体布局由路由决定（登录页自成一体，其余走 AdminLayout）
import XToast from '@/components/XToast.vue'
</script>
