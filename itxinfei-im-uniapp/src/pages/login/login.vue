<template>
  <view class="xf-app login" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="xf-status" />

    <view class="main">
      <view class="brand">
        <view class="brand__mark">心</view>
        <text class="brand__name">心飞 IM</text>
        <text class="brand__desc">让沟通回到工作本身</text>
      </view>

    <view class="form">
      <view class="field" :class="{ 'field--err': error && !account }">
        <XIcon name="user" :size="18" color="var(--t-3)" />
        <input
          class="field__input"
          v-model="account"
          type="text"
          placeholder="账号 / 手机号 / 邮箱"
          placeholder-class="field__ph"
          :maxlength="40"
          @confirm="focusPwd"
        />
      </view>

      <view class="field" :class="{ 'field--err': error && !password }">
        <XIcon name="lock" :size="18" color="var(--t-3)" />
        <input
          class="field__input"
          v-model="password"
          :password="!showPwd"
          placeholder="登录密码"
          placeholder-class="field__ph"
          :maxlength="32"
          @confirm="submit"
        />
        <view class="field__eye" @click="showPwd = !showPwd">
          <XIcon :name="showPwd ? 'eyeOff' : 'eye'" :size="18" color="var(--t-3)" />
        </view>
      </view>

      <text v-if="error" class="err">{{ error }}</text>

      <view class="row">
        <view class="remember" @click="remember = !remember">
          <view class="checkbox" :class="{ 'checkbox--on': remember }">
            <XIcon v-if="remember" name="check" :size="12" color="#fff" :stroke-width="2.4" />
          </view>
          <text class="remember__txt">记住账号</text>
        </view>
        <text class="link" @click="toHelp">忘记密码？</text>
      </view>

      <button class="btn" :class="{ 'btn--busy': busy }" :disabled="busy" @click="submit">
        <text v-if="!busy">登 录</text>
        <text v-else>登录中…</text>
      </button>
    </view>

    <view class="agreement">
      <view class="checkbox" :class="{ 'checkbox--on': agreed }" @click="agreed = !agreed">
        <XIcon v-if="agreed" name="check" :size="12" color="#fff" :stroke-width="2.4" />
      </view>
      <text class="agreement__txt">
        已阅读并同意
        <text class="link" @click.stop="toDoc('user')">《用户协议》</text>
        与
        <text class="link" @click.stop="toDoc('privacy')">《隐私政策》</text>
      </text>
    </view>
    </view>

    <view class="foot">
      <text class="foot__txt">心飞 IM · 企业内部沟通</text>
    </view>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showModal } from '@/ui/feedback'
import { ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import { isDark } from '@/store/theme'
import { authApi } from '@/api'
import { loadMe } from '@/store/me'
import { loadSessions } from '@/store/im'
import { loadDepts } from '@/store/org'
import { loadDings } from '@/store/ding'
import { loadNotices } from '@/store/notice'
import { loadApps } from '@/store/catalog'

const ACCOUNT_KEY = 'itxinfei-im.account'

const account = ref('')
const password = ref('')
const showPwd = ref(false)
const remember = ref(true)
const agreed = ref(true)
const busy = ref(false)
const error = ref('')

/* 上次登录过的账号回填，只回填账号不碰密码 */
try {
  const saved = uni.getStorageSync(ACCOUNT_KEY) as string
  if (saved) account.value = saved
} catch {
  /* storage 不可用时忽略 */
}

function focusPwd() {
  /* input 无法用代码聚焦（uni 限制），这里仅作为「回车到下一项」的语义占位 */
}

function validate() {
  if (!agreed.value) return '请先阅读并同意用户协议与隐私政策'
  if (!account.value.trim()) return '请输入账号'
  if (!password.value.trim()) return '请输入登录密码'
  if (password.value.length < 6) return '密码至少 6 位'
  return ''
}

async function submit() {
  if (busy.value) return
  error.value = validate()
  if (error.value) return

  busy.value = true
  try {
    await authApi.login(account.value.trim(), password.value)
    // 登录后重拉整套工作区：App 的 onLaunch 只在启动时跑一次，reLaunch 不会重放
    await Promise.all([loadMe(), loadSessions(), loadDepts(), loadDings(), loadNotices(), loadApps()])
    if (remember.value) uni.setStorageSync(ACCOUNT_KEY, account.value.trim())
    else uni.removeStorageSync(ACCOUNT_KEY)
    uni.reLaunch({ url: '/pages/index/index' })
  } catch (e: any) {
    error.value = e?.message || '登录失败，请稍后重试'
  } finally {
    busy.value = false
  }
}

function toDoc(kind: 'user' | 'privacy') {
  const type = kind === 'privacy' ? 'privacy' : 'agreement'
  uni.navigateTo({ url: `/pages/doc/doc?type=${type}` })
}

function toHelp() {
  showModal({
    title: '忘记密码',
    content: '请联系企业管理员重置密码，或使用绑定的手机号接收验证码重置。',
    showCancel: false,
    confirmText: '知道了',
  })
}
</script>

<style scoped>
.login {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-body);
  padding: 0 var(--sp-6);
}

/* 登录页不需要顶部白色安全区色块，让底色通到状态栏 */
.login .xf-status {
  background: transparent;
}

.main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: var(--sp-4) 0;
}

.brand {
  padding: 0 0 var(--sp-6);
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.brand__mark {
  width: 96rpx;
  height: 96rpx;
  border-radius: var(--r-4);
  background: var(--c-brand);
  color: #fff;
  font-size: 40rpx;
  font-weight: 700;
  line-height: 96rpx;
  text-align: center;
  margin-bottom: var(--sp-4);
}

.brand__name {
  font-size: var(--fs-20);
  font-weight: 600;
  color: var(--t-1);
  letter-spacing: 1rpx;
}

.brand__desc {
  margin-top: var(--sp-1);
  font-size: var(--fs-13);
  color: var(--t-3);
}

.form {
  background: var(--bg-card);
  border-radius: var(--r-4);
  padding: var(--sp-2) var(--sp-4) var(--sp-4);
  border: 1rpx solid var(--bd-2);
}

.field {
  display: flex;
  align-items: center;
  height: var(--h-row);
  gap: var(--sp-2);
  border-bottom: 1rpx solid var(--bd-2);
}

.field:last-of-type {
  border-bottom: none;
}

.field--err {
  /* 仅提示，不描红整行，避免和聚焦态打架 */
}

.field__input {
  flex: 1;
  height: var(--h-row);
  font-size: var(--fs-15);
  color: var(--t-1);
}

.field__ph {
  color: var(--t-4);
  font-size: var(--fs-15);
}

.field__eye {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: -12rpx;
}

.err {
  display: block;
  padding: var(--sp-2) 0 0;
  font-size: var(--fs-12);
  color: var(--c-danger);
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-3) 0 var(--sp-4);
}

.remember {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
}

.remember__txt {
  font-size: var(--fs-12);
  color: var(--t-2);
}

.checkbox {
  width: 32rpx;
  height: 32rpx;
  border-radius: 8rpx;
  border: 1rpx solid var(--bd-1);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.checkbox--on {
  background: var(--c-brand);
  border-color: var(--c-brand);
}

.link {
  font-size: var(--fs-12);
  color: var(--c-brand);
}

.btn {
  height: 88rpx;
  border-radius: var(--r-3);
  background: var(--c-brand);
  color: #fff;
  font-size: var(--fs-16);
  font-weight: 600;
  line-height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.btn--busy {
  background: var(--c-brand-hover);
  opacity: 0.8;
}

.agreement {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-1);
  padding: var(--sp-4) 0 0;
}

.agreement__txt {
  flex: 1;
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1.6;
}

.agreement .checkbox {
  margin-top: 2rpx;
  width: 28rpx;
  height: 28rpx;
}

.foot {
  padding: var(--sp-5) 0 calc(var(--sp-5) + var(--safe-bottom));
  text-align: center;
}

.foot__txt {
  font-size: var(--fs-11);
  color: var(--t-4);
}
</style>
