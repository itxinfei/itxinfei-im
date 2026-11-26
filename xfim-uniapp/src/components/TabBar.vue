<template>
  <view class="tabbar">
    <view
      v-for="it in tabs"
      :key="it.key"
      class="tab"
      :class="{ 'tab--active': it.key === modelValue, 'tab--center': it.center }"
      @tap="$emit('update:modelValue', it.key)"
    >
      <view v-if="it.center" class="tab__fab">
        <XIcon name="plus" :size="20" color="#ffffff" :stroke-width="2.2" />
      </view>
      <view v-else class="tab__ico">
        <XIcon
          :name="it.icon"
          :size="21"
          :color="it.key === modelValue ? 'var(--c-brand)' : 'var(--t-3)'"
          :stroke-width="1.8"
        />
        <view v-if="it.badge" class="tab__badge">
          <text class="tab__badge-txt">{{ it.badge > 99 ? '99+' : it.badge }}</text>
        </view>
      </view>
      <text class="tab__label" :class="{ 'tab__label--center': it.center }">{{ it.label }}</text>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import XIcon from '@/components/XIcon.vue'
import { sessions } from '@/store/im'

defineProps<{ modelValue: string }>()
defineEmits<{ (e: 'update:modelValue', v: string): void }>()

/** 未读角标按会话真实汇总，别写死一个 9 —— 清完未读它必须跟着消失 */
const totalUnread = computed(() => sessions.reduce((n, s) => n + (s.unread || 0), 0))

const tabs = computed(() => [
  { key: 'msg', label: '消息', icon: 'message', badge: totalUnread.value },
  { key: 'wb', label: '工作台', icon: 'grid' },
  { key: 'ding', label: 'DING', icon: 'plus', center: true },
  { key: 'contact', label: '通讯录', icon: 'users' },
  { key: 'my', label: '我的', icon: 'user' },
])
</script>

<style scoped>
.tabbar {
  flex: none;
  display: flex;
  align-items: stretch;
  height: var(--h-tab);
  padding-bottom: var(--safe-bottom);
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-1);
  overflow: visible;
}

.tab {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6rpx;
  height: var(--h-tab);
}

.tab__ico {
  position: relative;
  width: 42rpx;
  height: 42rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.tab__label {
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1;
}

.tab--active .tab__label {
  color: var(--c-brand);
  font-weight: 600;
}

.tab__badge {
  position: absolute;
  top: -10rpx;
  right: -22rpx;
  min-width: 30rpx;
  height: 30rpx;
  padding: 0 7rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  display: flex;
  align-items: center;
  justify-content: center;
}

.tab__badge-txt {
  color: #fff;
  font-size: 18rpx;
  font-weight: 600;
  line-height: 1;
}

.tab--center {
  justify-content: flex-start;
  padding-top: 0;
  gap: 0;
}

.tab__fab {
  width: 84rpx;
  height: 84rpx;
  margin-top: -18rpx;
  border-radius: 50%;
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6rpx 16rpx var(--c-brand-glow);
}

.tab__label--center {
  margin-top: 2rpx;
}

.tab--active .tab__label--center {
  color: var(--c-brand);
}
</style>
