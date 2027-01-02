<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="通知">
      <template #right>
        <view class="allbtn" :class="{ 'allbtn--off': !unreadCount }" @tap="doReadAll">
          <text class="allbtn__txt">全部已读</text>
        </view>
      </template>
    </XNav>

    <view class="bar">
      <view class="bar__pill" :class="{ 'bar__pill--done': !unreadCount }">
        <XIcon
          v-if="!unreadCount"
          name="checkCircle"
          :size="12"
          color="var(--c-success)"
        />
        <text class="bar__txt">{{ unreadCount ? `${unreadCount} 条未读` : '已全部读完' }}</text>
      </view>
    </view>

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view v-for="g in groups" :key="g.key" class="grp">
        <text class="grp__title">{{ g.title }}</text>
        <view class="card">
          <view
            v-for="n in g.list"
            :key="n.id"
            class="nt"
            :class="{ 'nt--read': n.read }"
            @tap="open(n)"
          >
            <view class="nt__ico" :style="{ background: META[n.kind].bg }">
              <XIcon :name="META[n.kind].icon" :size="20" :color="META[n.kind].color" />
            </view>
            <view class="nt__main">
              <view class="nt__r1">
                <text class="nt__title">{{ n.title }}</text>
                <view v-if="!n.read" class="nt__dot" />
                <text class="nt__time">{{ n.time }}</text>
              </view>
              <text class="nt__body">{{ n.body }}</text>
            </view>
          </view>
        </view>
      </view>

      <view class="body__foot" />
    </scroll-view>

    <XSheet :visible="!!cur" title="通知详情" @close="cur = null">
      <view v-if="cur" class="det">
        <view class="det__ico" :style="{ background: META[cur.kind].bg }">
          <XIcon :name="META[cur.kind].icon" :size="24" :color="META[cur.kind].color" />
        </view>
        <text class="det__title">{{ cur.title }}</text>
        <text class="det__time">{{ cur.time }}</text>
        <text class="det__body">{{ cur.body }}</text>
        <view v-if="META[cur.kind].to" class="det__btn" @tap="go">
          <text class="det__btn-txt">{{ META[cur.kind].btn }}</text>
        </view>
        <view v-else class="det__btn det__btn--ghost" @tap="cur = null">
          <text class="det__btn-txt det__btn-txt--ghost">知道了</text>
        </view>
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast } from '@/ui/feedback'
import { computed, ref } from 'vue'
import { isDark } from '@/store/theme'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XSheet from '@/components/XSheet.vue'
import { openAppCenter } from '@/store/apps'
import { notices, readAll, readOne, unreadCount } from '@/store/notice'
import type { Notice, NoticeKind } from '@/api/types'

/** 五类通知各给一个语义图标，颜色沿用全局令牌，不另造色 */
const META: Record<NoticeKind, { icon: string; color: string; bg: string; btn: string; to: string }> = {
  approve: { icon: 'edit', color: 'var(--c-warning)', bg: 'var(--bg-chip)', btn: '去审批', to: '审批' },
  todo: { icon: 'checkCircle', color: 'var(--c-purple)', bg: 'var(--bg-chip)', btn: '看待办', to: '待办' },
  meeting: { icon: 'calendar', color: 'var(--c-brand)', bg: 'var(--bg-chip)', btn: '看日程', to: '日历' },
  security: { icon: 'lock', color: 'var(--c-danger)', bg: 'var(--bg-chip)', btn: '去检查设备', to: 'security' },
  system: { icon: 'megaphone', color: 'var(--t-3)', bg: 'var(--bg-chip)', btn: '', to: '' },
}

const cur = ref<Notice | null>(null)

const groups = computed(() =>
  [
    { key: 'today', title: '今天' },
    { key: 'earlier', title: '更早' },
  ]
    .map((g) => ({ ...g, list: notices.filter((n) => n.group === g.key) }))
    .filter((g) => g.list.length)
)

function open(n: Notice) {
  cur.value = n
  // 点开即视为已读，红点和计数要跟着变
  if (!n.read) readOne(n.id)
}

function doReadAll() {
  if (!unreadCount.value) {
    showToast({ title: '没有未读通知', icon: 'none' })
    return
  }
  readAll()
  showToast({ title: '已全部标为已读', icon: 'none' })
}

function go() {
  const to = cur.value ? META[cur.value.kind].to : ''
  cur.value = null
  if (!to) return
  if (to === 'security') {
    uni.navigateTo({ url: '/pages/security/security' })
    return
  }
  openAppCenter(to)
}
</script>

<style scoped>
.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-card);
}

.allbtn {
  height: 60rpx;
  padding: 0 16rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--r-1);
}

.allbtn:active {
  background: var(--bg-soft);
}

.allbtn__txt {
  font-size: var(--fs-13);
  color: var(--c-brand);
}

.allbtn--off .allbtn__txt {
  color: var(--t-4);
}

.bar {
  flex: none;
  display: flex;
  padding: var(--sp-2) var(--sp-4) 0;
  background: var(--bg-body);
}

/* 未读用一枚浅色胶囊压住重点，比一行灰字更容易一眼扫到 */
.bar__pill {
  height: 44rpx;
  padding: 0 18rpx;
  border-radius: var(--r-full);
  background: var(--c-brand-light);
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.bar__pill--done {
  background: var(--bg-soft);
}

.bar__txt {
  font-size: var(--fs-12);
  color: var(--c-brand);
}

.bar__pill--done .bar__txt {
  color: var(--t-3);
}

.body {
  flex: 1;
  min-height: 0;
  background: var(--bg-body);
}

.grp {
  padding-top: var(--sp-2);
}

.grp__title {
  display: block;
  padding: 0 var(--sp-4) var(--sp-1);
  font-size: var(--fs-12);
  color: var(--t-3);
}

.card {
  margin: 0 var(--sp-3);
  background: var(--bg-card);
  border-radius: var(--r-2);
  overflow: hidden;
}

.nt {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-3);
  position: relative;
}

.nt:active {
  background: var(--bg-soft);
}

/* 分隔线缩进对齐文字，删掉最后一条的线 */
.nt::after {
  content: '';
  position: absolute;
  left: 108rpx;
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.nt:last-child::after {
  display: none;
}

.nt__ico {
  flex: none;
  width: 68rpx;
  height: 68rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.nt__main {
  flex: 1;
  min-width: 0;
}

.nt__r1 {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.nt__title {
  flex: none;
  max-width: 420rpx;
  font-size: var(--fs-14);
  font-weight: 600;
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.nt__dot {
  flex: none;
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background: var(--c-brand);
}

.nt__time {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-11);
  color: var(--t-3);
  text-align: right;
}

.nt__body {
  margin-top: 8rpx;
  font-size: var(--fs-13);
  color: var(--t-2);
  line-height: 1.45;
  /* 摘要最多两行，长正文进详情再看 */
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

/* 已读的弱一档：标题退回次要色、不再加粗 */
.nt--read .nt__title {
  font-weight: 400;
  color: var(--t-2);
}

.nt--read .nt__body {
  color: var(--t-3);
}

/* 已读整行弱化，图标也要跟着退一档，否则标题灰了图标还跳出来 */
.nt--read .nt__ico {
  opacity: 0.55;
}

.det {
  padding: 0 var(--sp-4) var(--sp-4);
}

.det__ico {
  width: 96rpx;
  height: 96rpx;
  border-radius: var(--r-3);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: var(--sp-2) auto 0;
}

.det__title {
  display: block;
  margin-top: var(--sp-2);
  font-size: var(--fs-16);
  font-weight: 600;
  color: var(--t-1);
  text-align: center;
}

.det__time {
  display: block;
  margin-top: 8rpx;
  font-size: var(--fs-12);
  color: var(--t-3);
  text-align: center;
}

.det__body {
  display: block;
  margin-top: var(--sp-3);
  padding: var(--sp-3);
  background: var(--bg-soft);
  border-radius: var(--r-2);
  font-size: var(--fs-14);
  color: var(--t-2);
  line-height: 1.6;
}

.det__btn {
  height: 104rpx;
  margin-top: var(--sp-3);
  border-radius: var(--r-2);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.det__btn--ghost {
  background: var(--bg-soft);
  border: 1rpx solid var(--bd-1);
}

.det__btn-txt {
  font-size: var(--fs-15);
  font-weight: 600;
  color: #fff;
}

.det__btn-txt--ghost {
  color: var(--t-2);
}
</style>
