<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="账号与安全" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="sechead"><text class="sechead__txt">账号信息</text></view>
      <view class="card">
        <view class="row" @tap="editPhone">
          <text class="row__label">手机号</text>
          <text class="row__value">{{ phone || '—' }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="editMail">
          <text class="row__label">企业邮箱</text>
          <text class="row__value">{{ mail || '—' }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="editPwd">
          <text class="row__label">登录密码</text>
          <text class="row__value">已设置</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="sechead"><text class="sechead__txt">安全设置</text></view>
      <view class="card">
        <view class="row" @tap="showDevices">
          <text class="row__label">登录设备管理</text>
          <text class="row__value">{{ devices ? devices + ' 台' : '—' }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row">
          <view class="row__text">
            <text class="row__label">安全锁</text>
            <text class="row__desc">打开后查看聊天记录需指纹或面容验证</text>
          </view>
          <XSwitch v-model="lock" />
        </view>
      </view>

      <view class="card">
        <view class="row row--center" @tap="closeAccount">
          <text class="row__label row__label--danger">注销账号</text>
        </view>
      </view>

      <text class="tip">注销后账号、聊天记录与文件会被永久删除且无法恢复，请先导出要保留的资料。</text>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast, showModal } from '@/ui/feedback'
import { computed, ref } from 'vue'
import { isDark } from '@/store/theme'
import { me } from '@/store/me'
import { USE_MOCK } from '@/api'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XSwitch from '@/components/XSwitch.vue'

/* 手机号与设备数只有演示数据可显示，真实模式无接口就留空 */
const phone = ref(USE_MOCK ? '138****6688' : '')
const mail = computed(() => (USE_MOCK ? 'arch@itxinfei-im.cn' : me.account || ''))
const devices = ref(USE_MOCK ? 3 : 0)
const lock = ref(false)

function editPhone() {
  showModal({
    title: '修改手机号',
    content: '验证码已发送至当前号码，请在新号码页面完成验证后生效。',
    showCancel: false,
    confirmText: '知道了',
  })
}

function editMail() {
  showModal({
    title: '企业邮箱',
    content: '企业邮箱由管理员统一分配，如需变更请联系 IT 服务台。',
    showCancel: false,
    confirmText: '知道了',
  })
}

function editPwd() {
  showModal({
    title: '修改登录密码',
    content: '新密码需 8 位以上，包含大小写字母与数字，且不得与最近三次相同。',
    confirmText: '去修改',
    success: (r) => {
      if (r.confirm) showToast({ title: '密码修改入口仅管理后台可用', icon: 'none' })
    },
  })
}

function showDevices() {
  showModal({
    title: '登录设备（3 台）',
    content: 'iPhone 15 · 武汉 · 刚刚\nMacBook Pro · 武汉 · 2 小时前\nWindows 客户端 · 武汉 · 昨天 18:40',
    confirmText: '全部下线',
    success: (r) => {
      if (r.confirm) {
        devices.value = 1
        showToast({ title: '已下线其他 2 台设备', icon: 'none' })
      }
    },
  })
}

function closeAccount() {
  showModal({
    title: '注销账号',
    content: '注销后聊天记录与文件将永久删除，且不可恢复。确定继续吗？',
    confirmColor: '#f53f3f',
    confirmText: '确定注销',
    success: (r) => {
      if (r.confirm) showToast({ title: '注销申请已提交，管理员审核后生效', icon: 'none' })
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
  padding: 0 var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.sechead {
  padding: var(--sp-4) 4rpx var(--sp-2);
}

.sechead__txt {
  font-size: var(--fs-13);
  font-weight: 600;
  color: var(--t-1);
}

.card {
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.card + .card {
  margin-top: var(--sp-3);
}

.row {
  position: relative;
  min-height: var(--h-row);
  padding: var(--sp-2) var(--sp-4);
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

.row--center {
  justify-content: center;
}

.row__text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: var(--sp-1) 0;
}

.row__label {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.row__value {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.row__desc {
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1.4;
}

.row__label--danger {
  color: var(--c-danger);
  flex: none;
}

.tip {
  display: block;
  padding: var(--sp-2) var(--sp-1) 0;
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 34rpx;
}

.body__foot {
  height: var(--sp-4);
}
</style>
