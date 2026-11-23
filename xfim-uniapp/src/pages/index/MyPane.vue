<template>
  <view class="pane">
    <view class="head">
      <text class="head__title">我的</text>
      <view class="ibtn" @tap="toPrefs">
        <XIcon name="settings" :size="20" color="var(--t-1)" />
      </view>
    </view>

    <scroll-view scroll-y class="list" :show-scrollbar="false">
      <view class="profile" @tap="toProfile">
        <XAvatar :name="ME.avatar" :size="56" />
        <view class="profile__info">
          <view class="profile__name-row">
            <text class="profile__name">{{ ME.name }}</text>
            <view class="profile__vip">
              <XIcon name="star" :size="11" color="var(--c-warning)" />
              <text class="profile__vip-txt">{{ ME.vip }}</text>
            </view>
          </view>
          <text class="profile__acc">{{ ME.account }}</text>
          <text class="profile__dept">{{ ME.dept }} · {{ ME.title }}</text>
        </view>
        <XIcon name="chevronRight" :size="15" color="var(--t-4)" />
      </view>

      <view class="card">
        <view v-for="it in list1" :key="it.label" class="row" @tap="onRow(it)">
          <view class="row__ico" :style="{ background: it.bg }">
            <XIcon :name="it.icon" :size="19" :color="it.color" />
          </view>
          <text class="row__label">{{ it.label }}</text>
          <text v-if="it.value" class="row__value">{{ it.value }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="card">
        <view v-for="it in list2" :key="it.label" class="row" @tap="onRow2(it)">
          <view class="row__ico" :style="{ background: it.bg }">
            <XIcon :name="it.icon" :size="19" :color="it.color" />
          </view>
          <text class="row__label">{{ it.label }}</text>
          <text v-if="it.value" class="row__value">{{ it.value }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="logout">
        <text class="logout__txt">退出登录</text>
      </view>

      <view class="ver">
        <text class="ver__txt">心飞IM v8.2.0</text>
        <text class="ver__txt">© 2026 心飞科技有限公司</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { ME } from '@/mock'

/* 图标统一为品牌单色底，避免一页出现五种色块（11 规范：纯色、统一圆角） */
const ICON_COLOR = 'var(--c-brand)'
const ICON_BG = 'var(--c-brand-light)'

const list1 = [
  { label: '个人资料', icon: 'user', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '账号与安全', icon: 'lock', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '消息通知', icon: 'bell', color: ICON_COLOR, bg: ICON_BG, value: '已开启' },
  { label: '主题与外观', icon: 'grid', color: ICON_COLOR, bg: ICON_BG, value: '品牌蓝' },
  { label: '通用设置', icon: 'settings', color: ICON_COLOR, bg: ICON_BG, value: '' },
]

const list2 = [
  { label: '帮助与反馈', icon: 'award', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '关于 心飞IM', icon: 'info', color: ICON_COLOR, bg: ICON_BG, value: 'v8.2.0' },
]

function toast(t: string) {
  uni.showToast({ title: t, icon: 'none' })
}

function onRow(it: { label: string }) {
  if (it.label === '个人资料') return toProfile()
  if (it.label === '账号与安全') return toSecurity()
  if (it.label === '消息通知' || it.label === '主题与外观' || it.label === '通用设置') return toPrefs()
  toast(it.label)
}

/* 「帮助与反馈」「关于」给真实落点：前者给渠道，后者进关于页 */
function onRow2(it: { label: string }) {
  if (it.label === '关于 心飞IM') return toAbout()
  uni.showModal({
    title: '帮助与反馈',
    content: '遇到问题可发邮件至 support@xfim.cn，或在群内 @ 管理员，工作日内 4 小时响应。',
    showCancel: false,
    confirmText: '知道了',
  })
}

function toPrefs() {
  uni.navigateTo({ url: '/pages/preferences/preferences' })
}

function toSecurity() {
  uni.navigateTo({ url: '/pages/security/security' })
}

function toAbout() {
  uni.navigateTo({ url: '/pages/about/about' })
}

function toProfile() {
  uni.navigateTo({ url: `/pages/profile/profile?name=${ME.name}` })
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

.list {
  flex: 1;
  min-height: 0;
  padding: var(--sp-3) var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.profile {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3);
  background: var(--bg-card);
  border-radius: var(--r-3);
}

.profile:active {
  background: var(--bg-soft);
}

.profile__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.profile__name-row {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
}

.profile__name {
  font-size: var(--fs-17);
  font-weight: 600;
  color: var(--t-1);
}

.profile__vip {
  height: 36rpx;
  padding: 0 12rpx;
  border-radius: var(--r-full);
  background: var(--c-warning-light);
  display: flex;
  align-items: center;
  gap: 4rpx;
}

.profile__vip-txt {
  font-size: var(--fs-11);
  font-weight: 500;
  color: var(--c-warning);
  line-height: 1;
}

.profile__acc,
.profile__dept {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.card {
  margin-top: var(--sp-3);
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 0 var(--sp-3);
  min-height: var(--h-row);
  position: relative;
}

.row:active {
  background: var(--bg-soft);
}

.row::after {
  content: '';
  position: absolute;
  left: 92rpx;
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.row:last-child::after {
  display: none;
}

.row__ico {
  flex: none;
  width: 64rpx;
  height: 64rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.row__label {
  flex: 1;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.row__value {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.logout {
  margin-top: var(--sp-3);
  height: 104rpx;
  background: var(--bg-card);
  border-radius: var(--r-3);
  display: flex;
  align-items: center;
  justify-content: center;
}

.logout:active {
  background: var(--bg-soft);
}

.logout__txt {
  font-size: var(--fs-14);
  font-weight: 500;
  color: var(--c-danger);
}

.ver {
  padding: var(--sp-4) 0 var(--sp-6);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.ver__txt {
  font-size: var(--fs-11);
  color: var(--t-4);
}
</style>
