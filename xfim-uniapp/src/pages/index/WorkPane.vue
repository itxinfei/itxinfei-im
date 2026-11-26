<template>
  <view class="pane">
    <view class="hero">
      <view class="hero__top">
        <view class="hero__user">
          <view class="hero__av">
            <XAvatar :name="me.avatar" :size="46" />
          </view>
          <view class="hero__info">
            <text class="hero__name">{{ me.name }}</text>
            <text class="hero__dept">{{ me.dept }} · {{ me.title }}</text>
          </view>
        </view>
        <view class="hero__bell" @tap="notice">
          <XIcon name="bell" :size="20" color="#ffffff" />
          <view v-if="unreadCount" class="hero__dot" />
        </view>
      </view>

      <view class="punch">
        <view class="punch__left">
          <text class="punch__time">{{ punched ? '18:06' : '09:02' }}</text>
          <text class="punch__meta">{{ punched ? '已下班打卡 · 公司 A 座' : '已到岗 · 公司 A 座' }}</text>
          <view class="punch__stats">
            <text class="punch__stat">迟到 1</text>
            <text class="punch__sep">·</text>
            <text class="punch__stat">早退 0</text>
            <text class="punch__sep">·</text>
            <text class="punch__stat">请假 2</text>
          </view>
        </view>
        <view class="punch__btn" @tap="punch">
          <text class="punch__btn-txt">{{ punched ? '上班打卡' : '下班打卡' }}</text>
        </view>
      </view>
    </view>

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="sec sec--flat">
        <text class="sec__title">快捷操作</text>
      </view>

      <view class="quick">
        <view v-for="q in quickApps" :key="q.label" class="quick__item" @tap="openApps(q.label)">
          <view class="quick__ico" :style="{ background: q.bg }">
            <XIcon :name="q.icon" :size="22" :color="q.color" />
          </view>
          <text class="quick__label">{{ q.label }}</text>
        </view>
      </view>

      <view class="sec">
        <text class="sec__title">常用应用</text>
        <view class="sec__more" @tap="openApps()">
          <text class="sec__more-txt">全部</text>
          <XIcon name="chevronRight" :size="13" color="var(--t-3)" />
        </view>
      </view>

      <view class="apps">
        <view v-for="a in commonApps" :key="a.label" class="apps__item" @tap="openApps(a.label)">
          <view class="apps__ico" :style="{ background: a.bg }">
            <XIcon :name="a.icon" :size="24" :color="a.color" />
            <view v-if="a.badge" class="apps__badge">
              <text class="apps__badge-txt">{{ a.badge }}</text>
            </view>
          </view>
          <text class="apps__label">{{ a.label }}</text>
        </view>
      </view>

      <view class="sec">
        <text class="sec__title">最近使用</text>
      </view>

      <view class="recent">
        <view class="recent__item" @tap="openApps('审批')">
          <view class="recent__ico" style="background: var(--bg-chip)">
            <XIcon name="edit" :size="20" color="var(--c-brand)" />
          </view>
          <text class="recent__label">日常审批</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="recent__item" @tap="openApps('文档')">
          <view class="recent__ico" style="background: var(--bg-chip)">
            <XIcon name="file" :size="20" color="var(--c-success)" />
          </view>
          <text class="recent__label">团队日志</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { showToast } from '@/ui/feedback'
import { ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { commonApps, quickApps } from '@/store/catalog'
import { me } from '@/store/me'
import { openAppCenter } from '@/store/apps'
import { unreadCount } from '@/store/notice'

const punched = ref(false)

function punch() {
  punched.value = !punched.value
  showToast({ title: punched.value ? '已下班打卡 18:06' : '已上班打卡 09:02', icon: 'none' })
}

/* 点应用直接进应用中心并定位到该应用，找不到就停在列表 */
function openApps(name?: string) {
  openAppCenter(name)
}

function notice() {
  uni.navigateTo({ url: '/pages/notice/notice' })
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

/* 顶部主色区：纯色，不用渐变（11 规范与设计红线：禁止渐变底） */
.hero {
  flex: none;
  padding: calc(var(--h-status) + env(safe-area-inset-top, 0px) + 20rpx) var(--sp-4) var(--sp-4);
  background: var(--c-hero);
  border-radius: 0 0 var(--r-4) var(--r-4);
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero__user {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.hero__av {
  width: 92rpx;
  height: 92rpx;
  border-radius: var(--r-2);
  border: 2rpx solid rgba(255, 255, 255, 0.4);
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.18);
}

.hero__info {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.hero__name {
  font-size: var(--fs-17);
  font-weight: 600;
  color: #fff;
  line-height: 1.1;
}

.hero__dept {
  font-size: var(--fs-12);
  color: rgba(255, 255, 255, 0.78);
}

.hero__bell {
  position: relative;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
}

.hero__dot {
  position: absolute;
  top: 12rpx;
  right: 12rpx;
  width: 10rpx;
  height: 10rpx;
  border-radius: 50%;
  background: var(--c-warning);
}

/* 打卡卡：纯白实心 + 蓝底按钮，不用半透明玻璃 */
.punch {
  margin-top: var(--sp-3);
  padding: var(--sp-3);
  border-radius: var(--r-3);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
}

.punch__left {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  min-width: 0;
}

.punch__time {
  font-size: 38rpx;
  font-weight: 600;
  color: var(--t-1);
  line-height: 1.1;
  letter-spacing: 0.5rpx;
}

.punch__meta {
  font-size: var(--fs-12);
  color: var(--t-2);
}

.punch__stats {
  display: flex;
  align-items: center;
  gap: 6rpx;
  margin-top: 2rpx;
}

.punch__stat {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.punch__sep {
  font-size: var(--fs-11);
  color: var(--t-4);
}

.punch__btn {
  flex: none;
  height: 68rpx;
  padding: 0 var(--sp-3);
  border-radius: var(--r-full);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.punch__btn-txt {
  font-size: var(--fs-13);
  font-weight: 600;
  color: #fff;
  line-height: 1;
}

/* 内容区 */
.body {
  flex: 1;
  min-height: 0;
  padding: var(--sp-3) var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.quick {
  margin-top: 0;
  padding: var(--sp-3) var(--sp-2);
  background: var(--bg-card);
  border-radius: var(--r-3);
  display: flex;
  align-items: center;
}

.quick__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.quick__ico {
  width: 88rpx;
  height: 88rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.quick__label {
  font-size: var(--fs-12);
  color: var(--t-2);
}

/* 区块头 */
.sec {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-4) 4rpx var(--sp-2);
}

/* 第一个区块头紧贴 hero 底部，不要再叠一层上间距 */
.sec--flat {
  padding-top: var(--sp-1);
}
.sec__title {
  font-size: var(--fs-13);
  font-weight: 600;
  color: var(--t-1);
}

.sec__more {
  display: flex;
  align-items: center;
  gap: 2rpx;
}

.sec__more-txt {
  font-size: var(--fs-12);
  color: var(--t-3);
}

/* 应用宫格 */
.apps {
  background: var(--bg-card);
  border-radius: var(--r-3);
  padding: var(--sp-3) var(--sp-1);
  display: flex;
  flex-wrap: wrap;
}

.apps__item {
  width: 25%;
  padding: var(--sp-2) 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.apps__ico {
  position: relative;
  width: 88rpx;
  height: 88rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.apps__ico--add {
  background: var(--bg-soft);
  border: 1rpx dashed var(--bd-1);
}

.apps__badge {
  position: absolute;
  top: -6rpx;
  right: -6rpx;
  min-width: 28rpx;
  height: 28rpx;
  padding: 0 6rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  display: flex;
  align-items: center;
  justify-content: center;
}

.apps__badge-txt {
  font-size: 18rpx;
  color: #fff;
  font-weight: 600;
  line-height: 1;
}

.apps__label {
  font-size: var(--fs-12);
  color: var(--t-2);
}

/* 最近使用 */
.recent {
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.recent__item {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  min-height: var(--h-row);
  padding: 0 var(--sp-4);
  position: relative;
}

.recent__item:active {
  background: var(--bg-soft);
}

.recent__item::after {
  content: '';
  position: absolute;
  left: 100rpx;
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.recent__item:last-child::after {
  display: none;
}

.recent__ico {
  width: 60rpx;
  height: 60rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.recent__label {
  flex: 1;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.body__foot {
  height: 16rpx;
}
</style>
