<template>
  <view class="pane">
    <view class="head">
      <text class="head__title">消息</text>
      <view class="head__acts">
        <view class="ibtn" @tap="toSearch">
          <XIcon name="search" :size="20" color="var(--t-1)" />
        </view>
        <view class="ibtn" @tap="toSearch">
          <XIcon name="plus" :size="20" color="var(--t-1)" :stroke-width="2" />
        </view>
      </view>
    </view>

    <view class="filter">
      <view class="filter__track">
        <view
          v-for="f in filters"
          :key="f.key"
          class="fchip"
          :class="{ 'fchip--on': f.key === cur }"
          @tap="cur = f.key"
        >
          <text class="fchip__txt">{{ f.label }}</text>
          <text v-if="f.badge" class="fchip__badge">{{ f.badge }}</text>
        </view>
      </view>
    </view>

    <scroll-view scroll-y class="list" :show-scrollbar="false">
      <view
        v-for="s in filtered"
        :key="s.id"
        class="sess"
        @tap="openChat(s)"
        @longpress="openSessionActs(s, true)"
        @touchend="onSessTouchEnd"
        @contextmenu.prevent="openSessionActs(s)"
      >
        <XAvatar :name="s.avatar" :size="40" :group="s.group" :online="s.online" />
        <view class="sess__main">
          <view class="sess__r1">
            <text class="sess__name">{{ s.name }}</text>
            <text class="sess__time">{{ s.time }}</text>
          </view>
          <view class="sess__r2">
            <view class="sess__sum-wrap">
              <text v-if="s.atMe" class="sess__at">[有人@你] </text>
              <text v-if="s.draft" class="sess__draft">[草稿] </text>
              <text class="sess__sum">{{ s.summary }}</text>
            </view>
            <view
              v-if="s.unread"
              class="sess__unread"
              :class="{ 'sess__unread--mute': s.mute }"
              @tap.stop="clear(s)"
            >
              <text class="sess__unread-txt">{{ s.unread > 99 ? '99+' : s.unread }}</text>
            </view>
          </view>
        </view>
      </view>

      <view v-if="cur === 'all' && snoozedSessions.length" class="snoozed">
        <view class="snoozed__head">
          <text class="snoozed__title">稍后处理 {{ snoozedSessions.length }}</text>
          <text class="snoozed__hint">到点自动回来</text>
        </view>
        <view
          v-for="s in snoozedSessions"
          :key="s.id"
          class="snoozed__row"
          @tap="wakeSnoozed(s)"
        >
          <XIcon name="clock" :size="16" color="var(--t-3)" />
          <view class="snoozed__main">
            <text class="snoozed__name">{{ s.name }}</text>
            <text class="snoozed__left">{{ snoozeLeft(s) }}</text>
          </view>
          <text class="snoozed__wake">恢复</text>
        </view>
      </view>

      <view v-if="!filtered.length && !(cur === 'all' && snoozedSessions.length)" class="empty">
        <XIcon name="search" :size="40" color="var(--t-4)" />
        <text class="empty__txt">{{ emptyText }}</text>
      </view>

      <view class="list__foot" />
    </scroll-view>

    <XSheet :visible="Boolean(actSession)" :title="actSession?.name || '会话设置'" @close="closeSessionActs">
      <view class="sact">
        <view
          v-if="actSession && !actSession.unread"
          class="sact__item"
          @tap="applyMarkUnread"
        >
          <text class="sact__txt">标为未读</text>
          <text class="sact__sub">重新放回待办，打开后自动清除</text>
        </view>
        <view v-else class="sact__item" @tap="applyMarkRead">
          <text class="sact__txt">标为已读</text>
          <text class="sact__sub">清掉红点和 @ 提醒</text>
        </view>
        <view class="sact__item" @tap="applySnooze">
          <text class="sact__txt">稍后处理</text>
          <text class="sact__sub">1 小时后回到列表，并挂 1 条未读</text>
        </view>
        <view class="sact__cancel" @tap="closeSessionActs">
          <text class="sact__cancel-txt">取消</text>
        </view>
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import { showToast } from '@/ui/feedback'
import { computed, onUnmounted, ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import XSheet from '@/components/XSheet.vue'
import type { Session } from '@/api/types'
import { clearUnread, markUnread, sessions, snoozeSession, wakeSession } from '@/store/im'

const cur = ref('all')
const actSession = ref<Session | null>(null)
/* 稍后处理到期不靠轮询接口：30 秒刷一次本地时间，到点自动回到列表 */
const nowTick = ref(Date.now())
const snoozeTimer = setInterval(() => {
  nowTick.value = Date.now()
}, 30_000)
onUnmounted(() => clearInterval(snoozeTimer))
const isSnoozed = (s: Session) => Boolean(s.snoozeUntil && s.snoozeUntil > nowTick.value)
const activeSessions = computed(() => sessions.filter((s) => !isSnoozed(s)))
const snoozedSessions = computed(() =>
  sessions.filter((s) => isSnoozed(s)).sort((a, b) => (a.snoozeUntil ?? 0) - (b.snoozeUntil ?? 0)),
)
/* 长按在手指未抬起时就打开面板，松手产生的 tap 会落到遮罩上；250ms 内忽略关闭 */
let suppressTapUntil = 0
let ignoreCloseUntil = 0
let longPressSession = false

/** 空态按筛选给具体文案：用户知道是「没有未读」还是「根本没有会话」 */
const EMPTY: Record<string, string> = {
  all: '暂无会话',
  at: '没有 @ 你的会话',
  unread: '没有未读会话',
}
const emptyText = computed(() => EMPTY[cur.value] || '暂无会话')

/* 会话筛选只留「全部 / @我 / 未读」三项，文件检索走全局搜索，不再单独占一格 */
const filters = computed(() => [
  { key: 'all', label: '全部', badge: activeSessions.value.length },
  { key: 'unread', label: '未读', badge: activeSessions.value.filter((s) => (s.unread || 0) > 0).length },
  { key: 'at', label: '@我', badge: activeSessions.value.filter((s) => s.atMe).length },
])

const filtered = computed<Session[]>(() => {
  if (cur.value === 'all') return activeSessions.value
  if (cur.value === 'at') return activeSessions.value.filter((s) => s.atMe)
  if (cur.value === 'unread') return activeSessions.value.filter((s) => (s.unread || 0) > 0)
  return activeSessions.value
})

function clear(s: Session) {
  clearUnread(s.id)
  showToast({ title: '已标为已读', icon: 'none' })
}

function openSessionActs(s: Session, fromLongPress = false) {
  actSession.value = s
  if (!fromLongPress) return
  longPressSession = true
  // 长按触发时手指仍在屏上，松手会补一个延迟 tap；2 秒内忽略遮罩关闭，防止面板刚开就消失
  suppressTapUntil = Date.now() + 2000
  ignoreCloseUntil = Date.now() + 2000
}

/** 长按松手后重置导航防误触窗口；遮罩关闭仍用长按打开时的 2 秒窗口，避免合成 tap 延迟穿透 */
function onSessTouchEnd() {
  if (!longPressSession) return
  longPressSession = false
  suppressTapUntil = Date.now() + 800
}

function closeSessionActs() {
  if (Date.now() < ignoreCloseUntil) return
  actSession.value = null
}

function applyMarkUnread() {
  const s = actSession.value
  if (!s) return
  markUnread(s.id)
  actSession.value = null
  showToast({ title: `「${s.name}」已标为未读`, icon: 'none' })
}

function applyMarkRead() {
  const s = actSession.value
  if (!s) return
  clearUnread(s.id)
  actSession.value = null
  showToast({ title: `「${s.name}」已标为已读`, icon: 'none' })
}

function applySnooze() {
  const s = actSession.value
  if (!s) return
  // 面板动作离上一次 tick 可能隔了几十秒，先对齐本地时间，倒计时才不会一上来就 61 分钟
  nowTick.value = Date.now()
  snoozeSession(s.id)
  actSession.value = null
  cur.value = 'all'
  showToast({ title: `「${s.name}」1 小时后提醒`, icon: 'none' })
}

function snoozeLeft(s: Session) {
  const mins = Math.max(1, Math.ceil(((s.snoozeUntil ?? 0) - nowTick.value) / 60_000))
  return `${mins} 分钟后`
}

function wakeSnoozed(s: Session) {
  wakeSession(s.id)
  showToast({ title: `「${s.name}」已恢复`, icon: 'none' })
}

function openChat(s: Session) {
  // 长按松手后浏览器还会补一个 tap，不能顺势进会话，否则面板刚开就被带走
  if (Date.now() < suppressTapUntil) return
  // 从搜索/通知进来时，稍后处理状态要自动解除，不能列表里消失但聊天还开着
  if (isSnoozed(s)) wakeSession(s.id)
  uni.navigateTo({ url: `/pages/chat/chat?id=${s.id}` })
}

function toSearch() {
  uni.navigateTo({ url: '/pages/search/search' })
}
</script>

<style scoped>
.pane {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: var(--bg-card);
}

.head {
  flex: none;
  height: var(--h-nav);
  padding: 0 var(--sp-3) 0 var(--sp-4);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.head__title {
  font-size: var(--fs-18);
  font-weight: 600;
  color: var(--t-1);
  letter-spacing: 0.3rpx;
}

.head__acts {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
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

/* 筛选：四段装进一条浅灰轨道，选中段浮白，不再四颗各自发亮的胶囊 */
.filter {
  flex: none;
  padding: 0 var(--sp-4) var(--sp-3);
}

.filter__track {
  display: flex;
  align-items: center;
  padding: 4rpx;
  border-radius: var(--r-2);
  background: var(--seg-track);
}

.fchip {
  flex: 1;
  height: 56rpx;
  padding: 0 var(--sp-1);
  border-radius: var(--r-1);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6rpx;
  transition: background 0.15s;
}

.fchip--on {
  background: var(--bg-card);
}

.fchip__txt {
  font-size: var(--fs-12);
  color: var(--t-2);
  line-height: 1;
}

.fchip--on .fchip__txt {
  color: var(--t-1);
  font-weight: 600;
}

.fchip__badge {
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1;
}

.fchip--on .fchip__badge {
  color: var(--t-2);
}

/* 会话列表 */
.list {
  flex: 1;
  min-height: 0;
}

.sess {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 20rpx var(--sp-4);
  position: relative;
}

.sess:active {
  background: var(--bg-soft);
}

.sess__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.sess__r1,
.sess__r2 {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
}

.sess__name {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-15);
  font-weight: 600;
  color: var(--t-1);
  line-height: 1.2;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.sess__time {
  flex: none;
  font-size: var(--fs-11);
  color: var(--t-3);
}

.sess__sum-wrap {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 4rpx;
  overflow: hidden;
}

.sess__at {
  flex: none;
  font-size: var(--fs-11);
  font-weight: 600;
  color: var(--c-danger);
}

/* 草稿和 @ 都能同时出现：草稿是灰的、@ 是红的，先看到提醒再看到自己写到哪 */
.sess__draft {
  flex: none;
  font-size: var(--fs-11);
  color: var(--t-3);
}

.sess__sum {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-12);
  color: var(--t-3);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.sess__mute {
  flex: none;
}

.sess__unread {
  flex: none;
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 6rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.12s;
}

/* 能点才敢给按压反馈：点一下把这条会话标成已读 */
.sess__unread:active {
  transform: scale(0.92);
}

/* 免打扰会话的未读是弱一档，但还得是个徽标：透明底会让它看起来只是一串灰数字 */
.sess__unread--mute {
  background: var(--bg-soft);
}

.sess__unread-txt {
  /* 18rpx≈9px 已经小到看不清，12pt 是徽标数字的下限 */
  font-size: var(--fs-11);
  font-weight: 600;
  color: #fff;
  line-height: 1;
}

.sess__unread--mute .sess__unread-txt {
  color: var(--t-3);
}

/* 分隔线：缩进对齐文字，钉钉做法 */
.sess::after {
  content: '';
  position: absolute;
  left: 132rpx;
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.sess:last-child::after {
  display: none;
}

/* 稍后处理收在列表底部：只露倒计时和恢复，不和时间线抢注意力 */
.snoozed {
  margin: var(--sp-2) var(--sp-3) 0;
  padding: var(--sp-2) var(--sp-2) var(--sp-1);
  background: var(--bg-soft);
  border-radius: var(--r-2);
}

.snoozed__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--sp-1) var(--sp-1);
}

.snoozed__title {
  font-size: var(--fs-12);
  color: var(--t-2);
}

.snoozed__hint {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.snoozed__row {
  min-height: 88rpx;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  border-top: 1rpx solid var(--bd-2);
}

.snoozed__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2rpx;
}

.snoozed__name {
  font-size: var(--fs-12);
  color: var(--t-1);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.snoozed__left {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.snoozed__wake {
  flex: none;
  padding: var(--sp-1) var(--sp-2);
  font-size: var(--fs-11);
  color: var(--c-brand);
}

.empty {
  padding: 160rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-2);
}

.empty__txt {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.list__foot {
  height: 16rpx;
}

/* 会话操作：和聊天页长按动作同一套白底、44pt 行高，不做彩色按钮 */
.sact {
  padding: 0 var(--sp-3) var(--sp-3);
}

.sact__item {
  min-height: 104rpx;
  padding: var(--sp-2) var(--sp-2);
  border-bottom: 1rpx solid var(--bd-2);
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 4rpx;
}

.sact__item:active {
  background: var(--bg-soft);
}

.sact__txt {
  font-size: var(--fs-14);
  color: var(--t-1);
}

.sact__sub {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.sact__cancel {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.sact__cancel-txt {
  font-size: var(--fs-14);
  color: var(--t-2);
}
</style>
