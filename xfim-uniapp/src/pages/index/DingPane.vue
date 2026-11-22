<template>
  <view class="pane">
    <view class="head">
      <text class="head__title">DING</text>
      <view class="ibtn" @tap="toast('新建 DING')">
        <XIcon name="plus" :size="20" color="#1f2329" :stroke-width="2" />
      </view>
    </view>

    <view class="seg">
      <view class="seg__item" :class="{ 'seg__item--on': tab === 'in' }" @tap="tab = 'in'">
        <text class="seg__txt">收到的</text>
      </view>
      <view class="seg__item" :class="{ 'seg__item--on': tab === 'out' }" @tap="tab = 'out'">
        <text class="seg__txt">发出的</text>
      </view>
    </view>

    <scroll-view scroll-y class="list" :show-scrollbar="false">
      <view v-for="(d, i) in list" :key="i" class="ding" @tap="toast(d.title)">
        <view class="ding__row">
          <view class="ding__mark" :class="d.status === 'pending' ? 'ding__mark--wait' : ''">
            <XIcon :name="d.status === 'pending' ? 'clock' : 'check'" :size="14" :color="d.status === 'pending' ? '#ff7d00' : '#1b7dff'" />
          </view>
          <text class="ding__title">{{ d.title }}</text>
        </view>
        <view class="ding__meta">
          <text class="ding__from">{{ d.from }}</text>
          <text class="ding__dot">·</text>
          <text class="ding__time">{{ d.time }}</text>
          <view class="ding__status" :class="d.status === 'pending' ? 'ding__status--wait' : ''">
            <text class="ding__status-txt">{{ d.statusText }}</text>
          </view>
        </view>
      </view>

      <view v-if="!list.length" class="empty">
        <XIcon name="bell" :size="40" color="#c9cdd4" />
        <text class="empty__txt">暂无 DING</text>
      </view>

      <view class="list__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import { DINGS_IN, DINGS_OUT } from '@/mock'

const tab = ref('in')
const list = computed(() => (tab.value === 'in' ? DINGS_IN : DINGS_OUT))

function toast(t: string) {
  uni.showToast({ title: `查看：「${t.slice(0, 12)}…」`, icon: 'none' })
}
</script>

<style scoped>
.pane {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: var(--bg-body);
}

.head {
  flex: none;
  height: var(--h-nav);
  padding: 0 var(--sp-3) 0 var(--sp-4);
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--bg-card);
}

.head__title {
  font-size: var(--fs-20);
  font-weight: 600;
  color: var(--t-1);
}

.ibtn {
  width: 72rpx;
  height: 72rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.ibtn:active {
  background: var(--bg-soft);
}

.seg {
  flex: none;
  margin: var(--sp-2) var(--sp-4) var(--sp-1);
  padding: 4rpx;
  border-radius: var(--r-full);
  background: #eceef1;
  display: flex;
  align-items: center;
}

.seg__item {
  flex: 1;
  height: 60rpx;
  border-radius: var(--r-full);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}

.seg__item--on {
  background: #fff;
  box-shadow: 0 2rpx 8rpx rgba(31, 35, 41, 0.08);
}

.seg__txt {
  font-size: var(--fs-13);
  color: var(--t-2);
  line-height: 1;
}

.seg__item--on .seg__txt {
  color: var(--t-1);
  font-weight: 600;
}

.list {
  flex: 1;
  min-height: 0;
  padding: var(--sp-2) var(--sp-4) 0;
}

.ding {
  padding: var(--sp-3);
  margin-bottom: var(--sp-2);
  background: var(--bg-card);
  border-radius: var(--r-3);
}

.ding:active {
  background: #fbfbfc;
}

.ding__row {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-2);
}

.ding__mark {
  flex: none;
  width: 36rpx;
  height: 36rpx;
  margin-top: 4rpx;
  border-radius: 50%;
  background: var(--c-brand-light);
  display: flex;
  align-items: center;
  justify-content: center;
}

.ding__mark--wait {
  background: var(--c-warning-light);
}

.ding__title {
  flex: 1;
  font-size: var(--fs-14);
  font-weight: 500;
  color: var(--t-1);
  line-height: 1.45;
}

.ding__meta {
  margin-top: var(--sp-2);
  padding-left: 52rpx;
  display: flex;
  align-items: center;
  gap: 6rpx;
  flex-wrap: wrap;
}

.ding__from,
.ding__dot,
.ding__time {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.ding__status {
  margin-left: auto;
  height: 40rpx;
  padding: 0 14rpx;
  border-radius: var(--r-full);
  background: var(--c-brand-light);
  display: flex;
  align-items: center;
}

.ding__status--wait {
  background: var(--c-warning-light);
}

.ding__status-txt {
  font-size: var(--fs-11);
  font-weight: 500;
  color: var(--c-brand);
  line-height: 1;
}

.ding__status--wait .ding__status-txt {
  color: var(--c-warning);
}

.empty {
  padding: 160rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-2);
}

.empty__txt {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.list__foot {
  height: 40rpx;
}
</style>
