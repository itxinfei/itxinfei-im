<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <view class="status" />
    <XNav title="聊天设置" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <!-- 群成员 -->
      <view v-if="isGroup" class="members">
        <view v-for="m in memberList" :key="m" class="members__item" @tap="toProfile(m)">
          <XAvatar :name="m" :size="40" />
          <text class="members__name">{{ m }}</text>
        </view>
        <view class="members__item" @tap="toast('邀请成员')">
          <view class="members__add">
            <XIcon name="plus" :size="20" color="var(--t-3)" />
          </view>
          <text class="members__name">添加</text>
        </view>
      </view>

      <!-- 群名称 / 群公告只对群有意义，单聊里出现这两行纯属胡说 -->
      <view v-if="isGroup" class="card">
        <view class="row" @tap="toast('修改群名称')">
          <text class="row__label">群名称</text>
          <text class="row__value">{{ session.name }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="toast('编辑群公告')">
          <text class="row__label">群公告</text>
          <text class="row__value">本周五 16:00 需求评审，全员参加</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="card">
        <view class="row">
          <text class="row__label">消息免打扰</text>
          <XSwitch v-model="mute" />
        </view>
        <view class="row">
          <text class="row__label">置顶聊天</text>
          <XSwitch v-model="pinned" />
        </view>
        <view class="row">
          <text class="row__label">保存到通讯录</text>
          <XSwitch v-model="saved" />
        </view>
      </view>

      <view class="card">
        <view class="row" @tap="toast('查找聊天记录')">
          <text class="row__label">查找聊天记录</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="card">
        <view class="row row--danger" @tap="confirmClear">
          <text class="row__label row__label--danger">清空聊天记录</text>
        </view>
        <view v-if="isGroup" class="row row--danger row--center" @tap="confirmQuit">
          <text class="row__label row__label--danger">退出群聊</text>
        </view>
      </view>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { isDark } from '@/store/theme'
import { onLoad } from '@dcloudio/uni-app'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XSwitch from '@/components/XSwitch.vue'
import { SESSIONS, DEPTS } from '@/mock'

const id = ref(0)
const mute = ref(false)
const pinned = ref(false)
const saved = ref(false)

onLoad((q) => {
  id.value = Number(q?.id ?? 0)
})

const session = computed(() => SESSIONS.find((s) => s.id === id.value) || SESSIONS[0])
const isGroup = computed(() => !!session.value.group)

// 群成员取产品设计部前 8 人当示例数据
const memberList = computed(() => DEPTS[0].members.map((m) => m.name))

function toProfile(n: string) {
  uni.navigateTo({ url: `/pages/profile/profile?name=${n}` })
}

function confirmClear() {
  uni.showModal({
    title: '清空聊天记录',
    content: '清空后不可恢复，确定继续吗？',
    confirmColor: '#f53f3f',
    success: (r) => {
      if (r.confirm) uni.showToast({ title: '已清空', icon: 'success' })
    },
  })
}

function confirmQuit() {
  uni.showModal({
    title: '退出群聊',
    content: '退出后将不再接收该群消息',
    confirmColor: '#f53f3f',
    success: (r) => {
      if (r.confirm) {
        uni.showToast({ title: '已退出', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 800)
      }
    },
  })
}

function toast(t: string) {
  uni.showToast({ title: `${t}（原型占位）`, icon: 'none' })
}
</script>

<style scoped>
.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-card);
}

.body {
  flex: 1;
  min-height: 0;
  padding: 0 var(--sp-4);
}

.members {
  margin-top: var(--sp-3);
  padding: var(--sp-3) var(--sp-1);
  background: var(--bg-card);
  border-radius: var(--r-3);
  display: flex;
  flex-wrap: wrap;
}

.members__item {
  width: 20%;
  padding: 10rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.members__name {
  max-width: 100%;
  font-size: var(--fs-11);
  color: var(--t-3);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.members__add {
  width: 80rpx;
  height: 80rpx;
  border-radius: var(--r-2);
  border: 1rpx dashed var(--bd-1);
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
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
  max-width: 60%;
  font-size: var(--fs-13);
  color: var(--t-3);
  text-align: right;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.row--danger .row__label--danger {
  color: var(--c-danger);
}

.row--center {
  justify-content: center;
}

.row--center .row__label {
  flex: none;
}

.body__foot {
  height: var(--sp-6);
}
</style>
