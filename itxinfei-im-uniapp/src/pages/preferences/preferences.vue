<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="设置" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="sechead"><text class="sechead__txt">消息通知</text></view>
      <view class="card">
        <view class="row">
          <text class="row__label">新消息通知</text>
          <XSwitch v-model="notify" />
        </view>
        <view class="row">
          <text class="row__label">声音提示</text>
          <XSwitch v-model="sound" />
        </view>
        <view class="row">
          <text class="row__label">震动提示</text>
          <XSwitch v-model="vibrate" />
        </view>
      </view>

      <view class="sechead"><text class="sechead__txt">隐私</text></view>
      <view class="card">
        <view class="row">
          <text class="row__label">加我为好友时需要验证</text>
          <XSwitch v-model="verify" />
        </view>
        <view class="row">
          <text class="row__label">允许通过手机号搜索到我</text>
          <XSwitch v-model="searchable" />
        </view>
      </view>

      <view class="sechead"><text class="sechead__txt">通用</text></view>
      <view class="card">
        <view class="row" @tap="fontOpen = true">
          <text class="row__label">字体大小</text>
          <text class="row__value">{{ fontLabel }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="clearCache">
          <text class="row__label">清除缓存</text>
          <text class="row__value">{{ cache }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row">
          <text class="row__label">跟随系统外观</text>
          <XSwitch :model-value="followSystem" @update:model-value="onFollow" />
        </view>
        <view class="row">
          <text class="row__label">深色模式</text>
          <text v-if="followSystem" class="row__value">{{ isDark ? '系统深色' : '系统浅色' }}</text>
          <XSwitch :model-value="isDark" :disabled="followSystem" @update:model-value="onDark" />
        </view>
      </view>

      <view class="sechead"><text class="sechead__txt">关于</text></view>
      <view class="card">
        <view class="row">
          <text class="row__label">版本</text>
          <text class="row__value">v8.2.0</text>
        </view>
        <!-- 协议、许可、检查更新都在关于页里，设置页只留一个入口，别两处各摆一套 -->
        <view class="row" @tap="toAbout">
          <text class="row__label">关于 心飞IM</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="logout" @tap="logout">
        <text class="logout__txt">退出登录</text>
      </view>

      <view class="body__foot" />
    </scroll-view>

    <XSheet :visible="fontOpen" title="字体大小" @close="fontOpen = false">
      <view
        v-for="l in FONT_LEVELS"
        :key="l"
        class="opt"
        :class="{ 'opt--on': l === fontLevel }"
        @tap="pickFont(l)"
      >
        <text class="opt__label">{{ FONT_LABEL[l] }}</text>
        <text class="opt__sample" :style="{ fontSize: SAMPLE[l] }">心飞 IM 消息预览</text>
        <XIcon v-if="l === fontLevel" name="check" :size="16" color="var(--c-brand)" />
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast, showModal } from '@/ui/feedback'
import { ref } from 'vue'
import { isDark, followSystem, setMode } from '@/store/theme'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XSwitch from '@/components/XSwitch.vue'
import XSheet from '@/components/XSheet.vue'
import { FONT_LABEL, FONT_LEVELS, fontLabel, fontLevel, setFontLevel, type FontLevel } from '@/store/font'
import { authApi } from '@/api'

const notify = ref(true)
const sound = ref(true)
const vibrate = ref(false)
const verify = ref(true)
const searchable = ref(true)
const cache = ref('32.6 MB')

const fontOpen = ref(false)
/* 预览行用写死的 rpx，不跟随当前 scale，否则三档看起来一模一样 */
const SAMPLE: Record<FontLevel, string> = {
  standard: '26rpx',
  large: '30rpx',
  xlarge: '34rpx',
}

function pickFont(l: FontLevel) {
  setFontLevel(l)
  fontOpen.value = false
}

function toAbout() {
  uni.navigateTo({ url: '/pages/about/about' })
}

/** 跟随系统开关：关掉时落到明确的浅色，避免停在"既非跟随也非手选"的中间态 */
function onFollow(v: boolean) {
  setMode(v ? 'system' : 'light')
}

function onDark(v: boolean) {
  if (followSystem.value) return
  setMode(v ? 'dark' : 'light')
}

function clearCache() {
  showModal({
    title: '清除缓存',
    content: '将清除图片与文件缓存，聊天记录不会丢失',
    success: (r) => {
      if (r.confirm) {
        cache.value = '0 B'
        showToast({ title: '已清除', icon: 'success' })
      }
    },
  })
}

async function logout() {
  showModal({
    title: '退出登录',
    content: '退出后需要重新登录',
    confirmColor: '#f53f3f',
    success: async (r) => {
      if (!r.confirm) return
      // 真实清 token / 调后端登出，再回登录页；失败也要本地退出，不能停在原页
      await authApi.logout()
      uni.reLaunch({ url: '/pages/login/login' })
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
  padding: 0 var(--sp-4);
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

.row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 0 var(--sp-4);
  min-height: var(--h-row);
  position: relative;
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
  min-width: 0;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.row__value {
  flex: none;
  font-size: var(--fs-13);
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

.body__foot {
  height: var(--sp-6);
}

/* 字体大小档位：左侧档名 + 右侧同款字号的预览，选中的打勾 */
.opt {
  height: 104rpx;
  padding: 0 var(--sp-4);
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  border-top: 1rpx solid var(--bd-2);
}

.opt:active {
  background: var(--bg-soft);
}

.opt__label {
  flex: none;
  width: 120rpx;
  font-size: var(--fs-14);
  color: var(--t-1);
}

.opt__sample {
  flex: 1;
  min-width: 0;
  color: var(--t-3);
  line-height: 1.3;
}

.opt--on .opt__label {
  color: var(--c-brand);
  font-weight: 600;
}

.opt--on .opt__sample {
  color: var(--t-1);
}
</style>
