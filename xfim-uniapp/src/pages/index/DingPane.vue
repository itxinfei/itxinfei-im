<template>
  <view class="pane">
    <view class="head">
      <text class="head__title">DING</text>
      <view class="ibtn" @tap="toast('新建 DING')">
        <XIcon name="plus" :size="20" color="var(--t-1)" :stroke-width="2" />
      </view>
    </view>

    <view class="seg">
      <view class="seg__item" :class="{ 'seg__item--on': tab === 'in' }" @tap="tab = 'in'">
        <text class="seg__txt">收到的</text>
        <text v-if="pendingCount" class="seg__badge">{{ pendingCount }}</text>
      </view>
      <view class="seg__item" :class="{ 'seg__item--on': tab === 'out' }" @tap="tab = 'out'">
        <text class="seg__txt">发出的</text>
      </view>
    </view>

    <scroll-view scroll-y class="list" :show-scrollbar="false">
      <view v-for="d in list" :key="d.id ?? d.title" class="ding" @tap="openDing(d)">
        <view class="ding__row">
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
        <XIcon name="bell" :size="40" color="var(--t-4)" />
        <text class="empty__txt">{{ tab === 'in' ? '没有收到的 DING' : '没有发出的 DING' }}</text>
      </view>

      <view class="list__foot" />
    </scroll-view>

    <XSheet :visible="!!active" :title="active?.title" @close="active = null">
      <view class="act" @tap="confirmDing">
        <text class="act__txt act__txt--main">确认收到</text>
      </view>
      <view class="act" @tap="remindLater">
        <text class="act__txt">稍后提醒</text>
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import { showToast } from '@/ui/feedback'
import { computed, ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XSheet from '@/components/XSheet.vue'
import { type DingItem } from '@/api/types'
import { confirmDing as confirmDingApi, dingsIn, dingsOut } from '@/store/ding'

const tab = ref('in')
/* 收发列表由 store 持有，接口刷新与确认动作都在 store 里落库 */
const list = computed(() => (tab.value === 'in' ? dingsIn : dingsOut))
const pendingCount = computed(() => dingsIn.filter((d) => d.status === 'pending').length)
const active = ref<DingItem | null>(null)

function toast(t: string) {
  showToast({ title: `正在打开「${t}」`, icon: 'none' })
}

function openDing(d: DingItem) {
  if (d.status === 'pending') {
    active.value = d
    return
  }
  showToast({ title: `查看：「${d.title.slice(0, 12)}…」`, icon: 'none' })
}

async function confirmDing() {
  if (!active.value) return
  const id = active.value.id
  active.value = null
  await confirmDingApi(id)
  showToast({ title: '已确认收到', icon: 'success' })
}

function remindLater() {
  active.value = null
  showToast({ title: '已设为稍后提醒', icon: 'none' })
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
  width: 88rpx;
  height: 88rpx;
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
  background: var(--seg-track);
  display: flex;
  align-items: center;
}

.seg__item {
  flex: 1;
  height: 68rpx;
  border-radius: var(--r-full);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}

.seg__item--on {
  background: var(--bg-card);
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

/* 待确认条数：挂在「收到的」后面，逼着用户处理 */
.seg__badge {
  margin-left: 6rpx;
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 6rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  font-size: var(--fs-11);
  font-weight: 600;
  color: var(--c-badge-txt);
  line-height: 32rpx;
  text-align: center;
  box-sizing: border-box;
}

/* 确认面板的行 */
.act {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-top: 1rpx solid var(--bd-2);
}

.act:active {
  background: var(--bg-soft);
}

.act__txt {
  font-size: var(--fs-16);
  color: var(--t-2);
}

.act__txt--main {
  color: var(--c-brand);
  font-weight: 500;
}

.list {
  flex: 1;
  min-height: 0;
  padding: var(--sp-2) var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.ding {
  padding: var(--sp-3);
  margin-bottom: var(--sp-2);
  background: var(--bg-card);
  border-radius: var(--r-3);
}

.ding:active {
  background: var(--bg-soft);
}

.ding__row {
  display: flex;
  align-items: flex-start;
}

.ding__title {
  flex: 1;
  font-size: var(--fs-16);
  font-weight: 500;
  color: var(--t-1);
  line-height: 1.45;
}

.ding__meta {
  margin-top: var(--sp-2);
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
