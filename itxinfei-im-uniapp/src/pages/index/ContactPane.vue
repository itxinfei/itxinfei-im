<template>
  <view class="pane">
    <view class="head">
      <text class="head__title">通讯录</text>
      <view class="ibtn" aria-label="新的好友" @tap="newFriends">
        <XIcon name="plus" :size="20" color="var(--t-1)" :stroke-width="2" />
      </view>
    </view>

    <view class="searchwrap">
      <view class="search" @tap="toSearch">
        <XIcon name="search" :size="16" color="var(--t-3)" />
        <text class="search__ph">搜索联系人、部门、群组</text>
      </view>
    </view>

    <scroll-view scroll-y class="list" :show-scrollbar="false">
      <view class="card">
        <view class="row" @tap="newFriends">
          <view class="row__ico">
            <XIcon name="user" :size="19" color="var(--c-brand)" />
          </view>
          <text class="row__label">新的好友</text>
          <view class="row__badge"><text class="row__badge-txt">4</text></view>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="myGroups">
          <view class="row__ico">
            <XIcon name="users" :size="19" color="var(--c-brand)" />
          </view>
          <text class="row__label">我的群组</text>
          <text class="row__value">{{ groupCount }}</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
        <view class="row" @tap="openAppCenter('通讯录')">
          <view class="row__ico">
            <XIcon name="building" :size="19" color="var(--c-brand)" />
          </view>
          <text class="row__label">组织通讯录</text>
          <text class="row__value">{{ memberCount }} 位</text>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view class="sechead">
        <text class="sechead__txt">组织架构</text>
        <text class="sechead__sub">{{ memberCount }} 人 · {{ depts.length }} 个部门</text>
      </view>

      <view class="card">
        <view v-for="d in depts" :key="d.name" class="dept">
          <view class="row row--dept" @tap="toggle(d.name)">
            <view class="row__ico">
              <XIcon name="building" :size="19" color="var(--c-brand)" />
            </view>
            <text class="row__label row__label--dept">{{ d.name }}</text>
            <text class="row__value">{{ d.count }} 人</text>
            <XIcon :name="open === d.name ? 'chevronDown' : 'chevronRight'" :size="14" color="var(--t-4)" />
          </view>
          <view v-if="open === d.name" class="members">
            <view v-if="!d.members.length" class="member-empty">
              <text class="member-empty__txt">该部门暂无成员</text>
            </view>
            <view v-for="m in d.members" :key="m.name" class="member" @tap="pick(m)">
              <XAvatar :name="m.name" :src="m.avatar" :size="34" />
              <view class="member__info">
                <text class="member__name">{{ m.name }}</text>
                <text class="member__title">{{ m.title }}</text>
              </view>
              <text class="member__phone">{{ m.phone }}</text>
            </view>
          </view>
        </view>
      </view>

      <view class="foot">
        <text class="foot__txt">已显示 {{ depts.length }} 个部门，点击部门展开成员</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { showModal } from '@/ui/feedback'
import { computed, ref, watch } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { type OrgMember } from '@/api/types'
import { depts, memberTotal } from '@/store/org'
import { sessions } from '@/store/im'
import { openAppCenter } from '@/store/apps'
import { USE_MOCK } from '@/api'

const open = ref('产品设计部')

// 真实组织数据回来后，默认展开第一个有人的部门；mock 的“产品设计部”仍然优先
watch(
  depts,
  () => {
    if (depts.some((d) => d.name === open.value)) return
    open.value = depts.find((d) => d.members.length)?.name || depts[0]?.name || ''
  },
  { immediate: true },
)

const memberCount = computed(() => memberTotal())
const groupCount = computed(() => sessions.filter((s) => s.group).length)

function toggle(name: string) {
  open.value = open.value === name ? '' : name
}

function pick(m: OrgMember) {
  uni.navigateTo({ url: `/pages/profile/profile?name=${m.name}` })
}

function toSearch() {
  uni.navigateTo({ url: '/pages/search/search' })
}

function newFriends() {
  // 好友申请是演示数据；真实模式没有假名单可列，只提示去搜索页加同事
  showModal({
    title: USE_MOCK ? '新的好友（4）' : '新的好友',
    content: USE_MOCK
      ? '张三、李四、王五、赵六 申请与你成为同事，可在搜索页确认。'
      : '暂无好友申请，可在搜索页添加同事。',
    cancelText: '稍后处理',
    confirmText: USE_MOCK ? '去处理' : '去搜索',
    success: (r) => {
      if (r.confirm) toSearch()
    },
  })
}

/* 群组不再空提示：直接列会话里的真实群，点确认进消息页 */
function myGroups() {
  const groups = sessions.filter((s) => s.group)
  showModal({
    title: `我的群组（${groups.length}）`,
    content: groups.map((g) => g.name).join('\n'),
    cancelText: '关闭',
    confirmText: '进入列表',
    success: (r) => {
      if (r.confirm) uni.switchTab({ url: '/pages/index/index' })
    },
  })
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

.searchwrap {
  flex: none;
  padding: 0 var(--sp-4) var(--sp-3);
  background: var(--bg-card);
}

.search {
  height: 68rpx;
  padding: 0 var(--sp-2);
  border-radius: var(--r-2);
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.search__ph {
  font-size: var(--fs-13);
  color: var(--t-3);
}

.list {
  flex: 1;
  min-height: 0;
  padding: var(--sp-3) var(--sp-4) calc(var(--sp-3) + var(--safe-bottom));
}

.list__pad {
  height: 40rpx;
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
  padding: 0 var(--sp-3);
  position: relative;
  min-height: var(--h-row);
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
  background: var(--c-brand-light);
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 部门行是分组头，字重抬一档跟下面成员区分；图标也从灰色文件夹换成部门楼宇 + 品牌色，
   原来灰底灰图标看着像禁用态 */
.row__label--dept {
  font-weight: 600;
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

/* 与消息列表的未读徽标、TabBar 角标保持同一套：实心 --c-badge + 白字，
   不用浅底红字——同一屏里出现两种徽标样式会被当成两种含义 */
.row__badge {
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 6rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  display: flex;
  align-items: center;
  justify-content: center;
}

.row__badge-txt {
  font-size: var(--fs-11);
  font-weight: 600;
  color: #fff;
  line-height: 1;
}

.sechead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-4) 4rpx var(--sp-2);
}

.sechead__txt {
  font-size: var(--fs-13);
  font-weight: 600;
  color: var(--t-1);
}

.sechead__sub {
  font-size: var(--fs-11);
  color: var(--t-3);
}

.dept:not(:last-child) {
  border-bottom: 1rpx solid var(--bd-2);
}

.row--dept::after {
  display: none;
}

.members {
  padding: 0 0 var(--sp-1);
}

.member-empty {
  padding: var(--sp-2) var(--sp-3) var(--sp-2) var(--sp-6);
}

.member-empty__txt {
  font-size: var(--fs-11);
  color: var(--t-4);
}

.member {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 12rpx var(--sp-3) 12rpx var(--sp-6);
}

.member:active {
  background: var(--bg-soft);
}

.member__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.member__name {
  font-size: var(--fs-13);
  color: var(--t-1);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.member__title {
  font-size: var(--fs-11);
  color: var(--t-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.member__phone {
  flex: none;
  max-width: 36%;
  margin-left: var(--sp-1);
  font-size: var(--fs-11);
  color: var(--t-3);
  font-variant-numeric: tabular-nums;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.foot {
  padding: var(--sp-3) 0 var(--sp-5);
  display: flex;
  justify-content: center;
}

.foot__txt {
  font-size: var(--fs-11);
  color: var(--t-4);
}
</style>
