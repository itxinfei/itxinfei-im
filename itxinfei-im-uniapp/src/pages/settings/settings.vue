<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="聊天设置" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <!-- 群成员 -->
      <view v-if="isGroup" class="members">
        <view v-for="m in memberList" :key="m" class="members__item" @tap="toProfile(m)">
          <XAvatar :name="m" :size="40" />
          <text class="members__name">{{ m }}</text>
        </view>
        <view class="members__item" @tap="invite">
          <view class="members__add">
            <XIcon name="plus" :size="20" color="var(--t-3)" />
          </view>
          <text class="members__name">添加</text>
        </view>
      </view>

      <!-- 群名称 / 群公告只对群有意义，单聊里出现这两行纯属胡说 -->
      <view v-if="isGroup" class="card">
        <view class="row" @tap="openEdit('name')">
          <text class="row__label">群名称</text>
          <text class="row__value">{{ groupName }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="openEdit('notice')">
          <text class="row__label">群公告</text>
          <text class="row__value">{{ notice || '暂无群公告' }}</text>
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
        <view class="row" @tap="toSearch">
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

    <XSheet :visible="!!editKind" :title="editKind === 'name' ? '群名称' : '群公告'" @close="editKind = ''">
      <view class="edit">
        <textarea
          v-model="editText"
          class="edit__input"
          :maxlength="editMax"
          :auto-height="true"
          placeholder="请输入内容"
          placeholder-class="edit__ph"
          :show-confirm-bar="false"
        />
        <view class="edit__foot">
          <text class="edit__count">{{ editText.length }}/{{ editMax }}</text>
          <view class="edit__save" :class="{ 'edit__save--on': editText.trim() }" @tap="saveEdit">
            <text class="edit__save-txt">保存</text>
          </view>
        </view>
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast, showModal } from '@/ui/feedback'
import { computed, ref } from 'vue'
import { isDark } from '@/store/theme'
import { onLoad } from '@dcloudio/uni-app'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XSwitch from '@/components/XSwitch.vue'
import XSheet from '@/components/XSheet.vue'
import type { Session } from '@/api'
import { sessions } from '@/store/im'
import { depts } from '@/store/org'
import { USE_MOCK } from '@/api'

const id = ref(0)
const mute = ref(false)
const pinned = ref(false)
const saved = ref(false)

/* 群名称 / 群公告可编辑：改动同时落到 mock 会话对象（聊天页标题读它）与本地存储 */
const groupName = ref('')
const notice = ref('')
const editKind = ref<'' | 'name' | 'notice'>('')
const editText = ref('')
const editMax = computed(() => (editKind.value === 'name' ? 20 : 120))

function openEdit(kind: 'name' | 'notice') {
  editKind.value = kind
  editText.value = kind === 'name' ? groupName.value : notice.value
}

function saveEdit() {
  const v = editText.value.trim()
  if (!v) {
    showToast({ title: '内容不能为空', icon: 'none' })
    return
  }
  if (editKind.value === 'name') {
    groupName.value = v
    const s = sessions.find((x) => x.id === id.value)
    if (s) s.name = v
    session.value.name = v
  } else {
    notice.value = v
  }
  try {
    uni.setStorageSync(`xf-group-${id.value}-${editKind.value}`, v)
  } catch {
    // 存储失败不影响本次生效
  }
  editKind.value = ''
  showToast({ title: '已保存', icon: 'success' })
}

function toSearch() {
  uni.navigateTo({ url: `/pages/search/search?q=${encodeURIComponent(groupName.value)}` })
}

const FALLBACK: Session = { id: 0, name: '群聊', avatar: '', time: '', summary: '', group: true }

onLoad((q) => {
  id.value = Number(q?.id ?? 0)
  const s = sessions.find((x) => x.id === id.value) || sessions[0] || FALLBACK
  groupName.value = s.name
  try {
    const n = uni.getStorageSync(`xf-group-${id.value}-name`)
    if (typeof n === 'string' && n.trim()) groupName.value = n
    const g = uni.getStorageSync(`xf-group-${id.value}-notice`)
    if (typeof g === 'string' && g.trim()) notice.value = g
  } catch {
    // 读不到就用会话里的默认值
  }
})

const session = computed<Session>(
  () => sessions.find((s) => s.id === id.value) || sessions[0] || FALLBACK,
)
const isGroup = computed(() => !!session.value.group)

/* 群成员取产品设计部前 8 人当示例数据 */
const memberList = computed(() => (depts[0]?.members || []).map((m) => m.name))

function toProfile(n: string) {
  uni.navigateTo({ url: `/pages/profile/profile?name=${n}` })
}

function confirmClear() {
  showModal({
    title: '清空聊天记录',
    content: '清空后不可恢复，确定继续吗？',
    confirmColor: '#f53f3f',
    success: (r) => {
      if (r.confirm) showToast({ title: '已清空', icon: 'success' })
    },
  })
}

function confirmQuit() {
  showModal({
    title: '退出群聊',
    content: '退出后将不再接收该群消息',
    confirmColor: '#f53f3f',
    success: (r) => {
      if (r.confirm) {
        showToast({ title: '已退出', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 800)
      }
    },
  })
}

/* 「添加」不再是空提示：演示模式生成邀请码并复制；真实模式后端邀请接口未开放，不生成假码 */
function invite() {
  if (!USE_MOCK) {
    showToast({ title: '群邀请功能暂未开放', icon: 'none' })
    return
  }
  const code = `ITXINFEI-${id.value}-8K2M9Q`
  uni.setClipboardData({
    data: `邀请你加入「${groupName.value}」，邀请码：${code}`,
    success: () => showToast({ title: '邀请码已复制', icon: 'success' }),
  })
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
  border: 1rpx dashed var(--t-4);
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

/* 群名称 / 群公告编辑面板 */
.edit {
  padding: 0 var(--sp-4);
}

.edit__input {
  width: 100%;
  max-height: 300rpx;
  padding: 26rpx var(--sp-2);
  border-radius: var(--r-2);
  background: var(--bg-soft);
  font-size: var(--fs-14);
  color: var(--t-1);
  line-height: 44rpx;
}

.edit__ph {
  color: var(--t-3);
}

.edit__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-2) 0 var(--sp-1);
}

.edit__count {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.edit__save {
  height: 64rpx;
  padding: 0 var(--sp-3);
  border-radius: var(--r-full);
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.edit__save--on {
  background: var(--c-brand);
}

.edit__save-txt {
  font-size: var(--fs-13);
  font-weight: 500;
  color: var(--t-3);
}

.edit__save--on .edit__save-txt {
  color: #fff;
}
</style>
