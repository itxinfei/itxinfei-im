<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view v-if="tab !== 'wb'" class="xf-status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />

    <view class="xf-body">
      <MsgPane v-if="tab === 'msg'" />
      <WorkPane v-else-if="tab === 'wb'" />
      <DingPane v-else-if="tab === 'ding'" />
      <ContactPane v-else-if="tab === 'contact'" />
      <MyPane v-else />
    </view>

    <TabBar v-model="tab" />
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { ref } from 'vue'
import { isDark } from '@/store/theme'
import TabBar from '@/components/TabBar.vue'
import MsgPane from './MsgPane.vue'
import WorkPane from './WorkPane.vue'
import DingPane from './DingPane.vue'
import ContactPane from './ContactPane.vue'
import MyPane from './MyPane.vue'

const tab = ref('msg')
</script>

<style scoped>
/* 布局基线在 global.scss（.xf-app / .xf-body） */
</style>
