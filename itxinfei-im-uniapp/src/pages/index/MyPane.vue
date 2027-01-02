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
        <XAvatar :name="me.avatar" :size="48" />
        <view class="profile__info">
          <view class="profile__name-row">
            <text class="profile__name">{{ me.name }}</text>
            <view class="profile__vip">
              <XIcon name="star" :size="11" color="var(--c-warning)" />
              <text class="profile__vip-txt">{{ me.vip }}</text>
            </view>
          </view>
          <text class="profile__acc">{{ me.account }}</text>
          <text class="profile__dept">{{ me.dept }} · {{ me.title }}</text>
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

      <view class="logout" @tap="logout">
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
import { showToast, showModal } from '@/ui/feedback'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { me } from '@/store/me'
import { authApi } from '@/api'

/* 图标统一为中性单色，避免「我的」页出现一列重复蓝方块；页面颜色留给头像与会员标 */
const ICON_COLOR = 'var(--t-2)'
const ICON_BG = 'var(--bg-soft)'

/* 原来「消息通知」「主题与外观」「通用设置」三行都跳同一个设置页，点进去看到的是全部设置，
   跟行标题对不上；收成一个「设置」，避免三个入口指向同一页还各带一个假的静态状态值 */
const list1 = [
  { label: '个人资料', icon: 'user', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '账号与安全', icon: 'lock', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '设置', icon: 'settings', color: ICON_COLOR, bg: ICON_BG, value: '' },
]

const list2 = [
  { label: '帮助与反馈', icon: 'award', color: ICON_COLOR, bg: ICON_BG, value: '' },
  { label: '关于 心飞IM', icon: 'info', color: ICON_COLOR, bg: ICON_BG, value: 'v8.2.0' },
]

function toast(t: string) {
  showToast({ title: t, icon: 'none' })
}

function onRow(it: { label: string }) {
  if (it.label === '个人资料') return toProfile()
  if (it.label === '账号与安全') return toSecurity()
  if (it.label === '设置') return toPrefs()
  toast(it.label)
}

/* 「帮助与反馈」「关于」给真实落点：前者给渠道，后者进关于页 */
function onRow2(it: { label: string }) {
  if (it.label === '关于 心飞IM') return toAbout()
  showModal({
    title: '帮助与反馈',
    content: '遇到问题可发邮件至 support@itxinfei-im.cn，或在群内 @ 管理员，工作日内 4 小时响应。',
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
  uni.navigateTo({ url: `/pages/profile/profile?name=${me.name}` })
}

async function logout() {
  // 与设置页同一行为：确认后真实清 token / 调后端登出，再回登录页
  await authApi.logout()
  uni.reLaunch({ url: '/pages/login/login' })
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
  font-size: var(--fs-18);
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
