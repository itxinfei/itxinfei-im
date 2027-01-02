<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="个人资料">
      <template #right>
        <XIcon name="more" :size="20" color="var(--t-1)" />
      </template>
    </XNav>

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="hero">
        <XAvatar :name="member.name" :src="member.avatar" :size="56" />
        <text class="hero__name">{{ member.name }}</text>
        <text class="hero__sub">{{ member.dept }} · {{ member.title }}</text>
        <view class="hero__tags">
          <view class="hero__tag">在职</view>
          <view class="hero__tag hero__tag--vip">VIP</view>
        </view>
      </view>

      <view class="card">
        <view v-for="f in fields" :key="f.k" class="kv">
          <text class="kv__k">{{ f.k }}</text>
          <text class="kv__v">{{ f.v }}</text>
        </view>
      </view>

      <view class="sechead">
        <text class="sechead__txt">共同群组</text>
        <text class="sechead__sub">{{ groups.length }} 个</text>
      </view>

      <view class="chips">
        <view v-for="g in groups" :key="g" class="chip">
          <XIcon name="users" :size="14" color="var(--t-2)" />
          <text class="chip__txt">{{ g }}</text>
        </view>
      </view>

      <view class="body__foot" />
    </scroll-view>

    <view class="footbar">
      <view class="btn btn--primary" @tap="toChat">
        <XIcon name="message" :size="18" color="#ffffff" />
        <text class="btn__txt btn__txt--primary">发消息</text>
      </view>
      <view class="btn" @tap="videoCall">
        <XIcon name="video" :size="18" color="var(--c-brand)" />
        <text class="btn__txt">视频通话</text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast } from '@/ui/feedback'
import { computed, ref } from 'vue'
import { isDark } from '@/store/theme'
import { onLoad } from '@dcloudio/uni-app'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { depts } from '@/store/org'
import { me } from '@/store/me'
import { sessions } from '@/store/im'
import { USE_MOCK } from '@/api'

/* 无 name 参数时默认看自己；演示身份只在 USE_MOCK 下由 me 提供 */
const name = ref(me.name)

onLoad((q) => {
  if (q?.name) name.value = decodeURIComponent(q.name)
})

const member = computed(() => {
  for (const d of depts) {
    const hit = d.members.find((m) => m.name === name.value)
    if (hit) return hit
  }
  // 兜底资料里的手机号只来自演示数据，真实模式留空，避免假号码被当成本人信息
  return {
    name: me.name,
    title: me.title,
    dept: me.dept,
    phone: USE_MOCK ? '138****1024' : '',
    avatar: me.avatar,
  }
})

const leader = computed(() => {
  const d = depts.find((x) => x.name === member.value.dept)
  return d ? d.leader : '—'
})

/* 工号是演示数据里的派生字段，真实模式没有来源，留空而不是编一个 */
const empNo = computed(() =>
  USE_MOCK ? 'XF-10' + String(member.value.name.charCodeAt(0) % 99).padStart(2, '0') : '',
)

const fields = computed(() => [
  { k: '手机', v: member.value.phone || '—' },
  { k: '邮箱', v: USE_MOCK ? `${empNo.value.toLowerCase()}@xinfei.com` : '—' },
  { k: '部门', v: member.value.dept },
  { k: '职位', v: member.value.title },
  { k: '工号', v: empNo.value || '—' },
  { k: '汇报给', v: leader.value },
])

const groups = computed(() =>
  sessions.filter((s) => s.group).map((s) => s.name).slice(0, 4),
)

function toChat() {
  uni.navigateTo({ url: '/pages/chat/chat?id=1' })
}

function videoCall() {
  showToast({ title: '移动端视频通话暂未开放，可先用桌面端发起', icon: 'none' })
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
}

.hero {
  padding: var(--sp-4) var(--sp-4) var(--sp-4);
  background: var(--bg-body);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.hero__name {
  margin-top: var(--sp-2);
  font-size: var(--fs-17);
  font-weight: 600;
  color: var(--t-1);
}

.hero__sub {
  font-size: var(--fs-12);
  color: var(--t-3);
}

.hero__tags {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 6rpx;
}

/* 状态标签统一成浅底彩字：在职用成功色，跟旁边的 VIP 才是一套 */
.hero__tag {
  height: 36rpx;
  padding: 0 12rpx;
  border-radius: var(--r-full);
  background: var(--c-success-light);
  font-size: var(--fs-11);
  color: var(--c-success);
  line-height: 36rpx;
}

.hero__tag--vip {
  background: var(--c-warning-light);
  color: var(--c-warning);
}

.card {
  margin: var(--sp-3) var(--sp-4) 0;
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.kv {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: 0 var(--sp-4);
  min-height: var(--h-row);
  position: relative;
}

.kv::after {
  content: '';
  position: absolute;
  left: var(--sp-4);
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.kv:last-child::after {
  display: none;
}

.kv__k {
  flex: none;
  font-size: var(--fs-13);
  color: var(--t-3);
}

.kv__v {
  flex: 1;
  font-size: var(--fs-13);
  color: var(--t-1);
  text-align: right;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.sechead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-4) var(--sp-4) var(--sp-2);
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

.chips {
  padding: 0 var(--sp-4);
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2);
}

.chip {
  height: 64rpx;
  padding: 0 var(--sp-2);
  border-radius: var(--r-2);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.chip__txt {
  font-size: var(--fs-12);
  color: var(--t-2);
}

.body__foot {
  height: var(--sp-5);
}

.footbar {
  flex: none;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--sp-4) calc(var(--sp-2) + var(--safe-bottom));
  background: var(--bg-card);
  border-top: 1rpx solid var(--bd-2);
}

.btn {
  flex: 1;
  height: var(--h-btn);
  border-radius: var(--r-2);
  border: 1rpx solid var(--bd-1);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
}

.btn--primary {
  border-color: var(--c-brand);
  background: var(--c-brand);
}

.btn__txt {
  font-size: var(--fs-14);
  font-weight: 500;
  color: var(--c-brand);
}

.btn__txt--primary {
  color: #fff;
}
</style>
