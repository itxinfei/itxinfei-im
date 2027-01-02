<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="关于 心飞IM" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="brand">
        <view class="brand__logo">
          <XIcon name="message" :size="54" color="#ffffff" :stroke-width="1.6" />
        </view>
        <text class="brand__name">心飞 IM</text>
        <text class="brand__ver">版本 8.2.0 · 2026-11-20</text>
      </view>

      <view class="card">
        <view class="row" @tap="checkUpdate">
          <text class="row__label">检查更新</text>
          <text class="row__value">{{ checked ? '已是最新版本' : '' }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="openDoc('agreement')">
          <text class="row__label">用户协议</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="openDoc('privacy')">
          <text class="row__label">隐私政策</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="openDoc('oss')">
          <text class="row__label">开源许可</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="card">
        <view class="row" @tap="feedback">
          <text class="row__label">帮助与反馈</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="rate">
          <text class="row__label">给我们评分</text>
          <XIcon name="star" :size="14" color="var(--c-gold)" />
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="foot">
        <text class="foot__txt">© 2026 心飞科技有限公司</text>
        <text class="foot__txt foot__txt--weak">本客户端为企业内部协作工具，仅限授权员工使用</text>
      </view>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast, showModal } from '@/ui/feedback'
import { ref } from 'vue'
import { isDark } from '@/store/theme'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'

const checked = ref(false)

function checkUpdate() {
  if (checked.value) {
    showToast({ title: '当前已是最新版本', icon: 'none' })
    return
  }
  uni.showLoading({ title: '检查中' })
  setTimeout(() => {
    uni.hideLoading()
    checked.value = true
    showToast({ title: '已是最新版本 8.2.0', icon: 'none' })
  }, 900)
}

function openDoc(type: 'agreement' | 'privacy' | 'oss') {
  uni.navigateTo({ url: `/pages/doc/doc?type=${type}` })
}

function feedback() {
  showModal({
    title: '帮助与反馈',
    content: '遇到问题可发邮件至 support@itxinfei-im.cn，或在群内 @ 管理员，工作日内 4 小时响应。',
    showCancel: false,
    confirmText: '知道了',
  })
}

function rate() {
  showModal({
    title: '给我们评分',
    content: '感谢使用心飞 IM。你的评价会直接同步到产品团队。',
    confirmText: '去评分',
    success: (r) => {
      if (r.confirm) showToast({ title: '内测版本暂未上架应用市场', icon: 'none' })
    },
  })
}
</script>

<style scoped>
.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-body);
}

.body {
  flex: 1;
  min-height: 0;
  padding: var(--sp-3) var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.brand {
  padding: var(--sp-5) 0 var(--sp-4);
  display: flex;
  flex-direction: column;
  align-items: center;
}

.brand__logo {
  width: 132rpx;
  height: 132rpx;
  border-radius: var(--r-3);
  background: var(--c-brand);
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand__name {
  margin-top: var(--sp-2);
  font-size: var(--fs-17);
  font-weight: 600;
  color: var(--t-1);
}

.brand__ver {
  margin-top: 6rpx;
  font-size: var(--fs-11);
  color: var(--t-3);
}

.card {
  margin-bottom: var(--sp-3);
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.row {
  position: relative;
  height: var(--h-row);
  padding: 0 var(--sp-4);
  display: flex;
  align-items: center;
  gap: var(--sp-1);
}

.row:active {
  background: var(--bg-soft);
}

.row::after {
  content: '';
  position: absolute;
  left: var(--sp-4);
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.row:last-child::after {
  display: none;
}

.row__label {
  flex: 1;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.row__value {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.foot {
  padding: var(--sp-4) var(--sp-3) 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.foot__txt {
  font-size: var(--fs-11);
  color: var(--t-3);
  text-align: center;
}

.foot__txt--weak {
  color: var(--t-4);
}

.body__foot {
  height: var(--sp-4);
}
</style>
