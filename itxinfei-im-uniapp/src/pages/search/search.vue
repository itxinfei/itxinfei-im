<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <view class="sb">
      <view class="sb__back" @tap="back">
        <XIcon name="chevronLeft" :size="20" color="var(--t-1)" :stroke-width="2.2" />
      </view>
      <view class="sb__field">
        <XIcon name="search" :size="16" color="var(--t-3)" />
        <input
          v-model="kw"
          class="sb__input"
          type="text"
          :focus="true"
          confirm-type="search"
          placeholder="搜索联系人、群组、聊天记录"
          placeholder-class="sb__ph"
        />
        <view v-if="kw" class="sb__clear" @tap="kw = ''">
          <XIcon name="close" :size="14" color="#ffffff" />
        </view>
      </view>
      <text class="sb__cancel" @tap="back">取消</text>
    </view>

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <!-- 空输入：历史 + 常用 -->
      <view v-if="!kw">
        <view v-if="history.length" class="sechead">
          <text class="sechead__txt">搜索历史</text>
          <text class="sechead__more" @tap="history = []">清除</text>
        </view>
        <view v-if="history.length" class="hist">
          <view v-for="h in history" :key="h" class="hist__chip" @tap="kw = h">
            <text class="hist__txt">{{ h }}</text>
          </view>
        </view>

        <view class="sechead">
          <text class="sechead__txt">最近会话</text>
        </view>
        <view class="card">
          <view v-for="s in recent" :key="s.id" class="row" @tap="openSession(s.id)">
            <XAvatar :name="s.avatar" :size="36" :group="s.group" />
            <view class="row__mid">
              <text class="row__name">{{ s.name }}</text>
              <text class="row__desc">{{ s.summary }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 有输入：结果 -->
      <view v-else>
        <view v-if="hitPeople.length" class="sechead">
          <text class="sechead__txt">联系人 · {{ hitPeople.length }}</text>
        </view>
        <view v-if="hitPeople.length" class="card">
          <view v-for="p in hitPeople" :key="p.name" class="row" @tap="openProfile(p.name)">
            <XAvatar :name="p.name" :src="p.avatar" :size="36" />
            <view class="row__mid">
              <text class="row__name">{{ p.name }}</text>
              <text class="row__desc">{{ p.title }} · {{ p.dept }}</text>
            </view>
            <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
          </view>
        </view>

        <view v-if="hitGroups.length" class="sechead">
          <text class="sechead__txt">群组 · {{ hitGroups.length }}</text>
        </view>
        <view v-if="hitGroups.length" class="card">
          <view v-for="g in hitGroups" :key="g.id" class="row" @tap="openSession(g.id)">
            <XAvatar :name="g.avatar" :size="36" group />
            <view class="row__mid">
              <text class="row__name">{{ g.name }}</text>
              <text class="row__desc">{{ g.summary }}</text>
            </view>
            <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
          </view>
        </view>

        <view v-if="hitMsgs.length" class="sechead">
          <text class="sechead__txt">聊天记录 · {{ hitMsgs.length }}</text>
        </view>
        <view v-if="hitMsgs.length" class="card">
          <view v-for="(m, i) in hitMsgs" :key="i" class="row row--msg" @tap="openSession(m.sid, m.id)">
            <XAvatar :name="m.convAvatar" :size="36" group />
            <view class="row__mid">
              <view class="row__top">
                <text class="row__name">{{ m.conv }}</text>
                <text v-if="m.time" class="row__time">{{ m.time }}</text>
              </view>
              <text class="row__desc">{{ m.name ? m.name + '：' : '' }}{{ m.desc }}</text>
            </view>
            <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
          </view>
        </view>

        <view v-if="!hitPeople.length && !hitGroups.length && !hitMsgs.length" class="empty">
          <XIcon name="search" :size="40" color="var(--t-4)" />
          <text class="empty__txt">没有找到「{{ kw }}」</text>
        </view>
      </view>

      <view class="body__foot" />
    </scroll-view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { isDark } from '@/store/theme'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import { depts } from '@/store/org'
import { me } from '@/store/me'
import { sessions } from '@/store/im'
import { messageApi, USE_MOCK, type SearchHit } from '@/api'

const kw = ref('')
/* 搜索历史是本地演示种子：真实模式从零开始，不预置别人的关键词 */
const history = ref<string[]>(USE_MOCK ? ['需求评审', '王五', '部署架构图'] : [])

/* 从聊天设置「查找聊天记录」进来时带 q，进来就直接是结果页 */
onLoad((q) => {
  if (q?.q) {
    kw.value = String(q.q)
    void runSearch()
  }
})

/* 跨会话检索：与桌面端同一个 /message/search，conversationId 留空即全局；防抖 250ms */
const searchHits = ref<SearchHit[]>([])
let searchSeq = 0
let searchTimer: ReturnType<typeof setTimeout> | null = null

async function runSearch() {
  const k = kw.value.trim()
  if (!k) {
    searchHits.value = []
    return
  }
  const seq = ++searchSeq
  try {
    const hits = await messageApi.searchGlobal(k)
    if (seq === searchSeq) searchHits.value = hits
  } catch {
    if (seq === searchSeq) searchHits.value = []
  }
}

watch(kw, () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => void runSearch(), 250)
})

const allPeople = computed(() => [
  { name: me.name, title: me.title, dept: me.dept },
  ...depts.flatMap((d) => d.members),
])
const recent = computed(() => sessions.slice(0, 3))

const hitPeople = computed(() => {
  const k = kw.value.trim()
  if (!k) return []
  return allPeople.value.filter((p) => p.name.includes(k) || p.title.includes(k) || p.dept.includes(k))
})

const hitGroups = computed(() => {
  const k = kw.value.trim()
  if (!k) return []
  return sessions.filter((s) => s.group && s.name.includes(k))
})

/* 后端 sendTime 是 yyyy-MM-dd HH:mm:ss，和桌面端统一收成 MM-DD HH:mm，避免时间占满行内空间 */
function shortTime(raw: string): string {
  const m = /(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})/.exec(raw ?? '')
  if (!m) return raw ?? ''
  return `${m[2]}-${m[3]} ${m[4]}:${m[5]}`
}

/* 跨会话命中项以会话身份出现；同一会话已由接口按相关度返回，列表直接展示，不再只取第一条 */
const hitMsgs = computed(() => {
  const k = kw.value.trim()
  if (!k) return []
  return searchHits.value.map((h) => {
    const conv = sessions.find((s) => s.id === h.conversationId)
    return {
      id: h.id,
      sid: h.conversationId,
      conv: conv?.name || h.conversationName,
      convAvatar: conv?.avatar || h.conversationName,
      name: h.senderName,
      desc: h.snippet,
      time: shortTime(h.sendTime),
    }
  })
})

function remember() {
  const k = kw.value.trim()
  if (k && !history.value.includes(k)) history.value.unshift(k)
}

function openSession(id: number, mid?: string) {
  remember()
  const q = mid ? `&mid=${encodeURIComponent(mid)}` : ''
  uni.navigateTo({ url: `/pages/chat/chat?id=${id}${q}` })
}

function openProfile(n: string) {
  remember()
  uni.navigateTo({ url: `/pages/profile/profile?name=${n}` })
}

function back() {
  uni.navigateBack()
}
</script>

<style scoped>
.status {
  flex: none;
  height: var(--h-status);
  background: var(--bg-card);
}

.sb {
  flex: none;
  height: var(--h-nav);
  padding: 0 var(--sp-1) 0 var(--sp-1);
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  background: var(--bg-card);
  border-bottom: 1rpx solid var(--bd-2);
}

.sb__back {
  width: 60rpx;
  height: 68rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.sb__field {
  flex: 1;
  min-width: 0;
  height: 68rpx;
  padding: 0 var(--sp-2);
  border-radius: var(--r-full);
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.sb__input {
  flex: 1;
  min-width: 0;
  height: 60rpx;
  font-size: var(--fs-13);
  color: var(--t-1);
  background: transparent;
}

.sb__ph {
  color: var(--t-4);
  font-size: var(--fs-12);
}

.sb__clear {
  flex: none;
  width: 34rpx;
  height: 34rpx;
  border-radius: 50%;
  background: var(--t-4);
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 「取消」是这一步的主操作，用主色而不是正文灰，不然分不清能不能点 */
.sb__cancel {
  flex: none;
  padding: 0 var(--sp-2);
  font-size: var(--fs-13);
  color: var(--c-brand);
  line-height: 68rpx;
}

.body {
  flex: 1;
  min-height: 0;
  padding: 0 var(--sp-4);
}

.sechead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-3) 4rpx var(--sp-2);
}

.sechead__txt {
  font-size: var(--fs-12);
  font-weight: 600;
  color: var(--t-3);
}

.sechead__more {
  font-size: var(--fs-12);
  color: var(--c-brand);
}

.hist {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2);
}

.hist__chip {
  height: 60rpx;
  padding: 0 var(--sp-3);
  border-radius: var(--r-full);
  background: var(--bg-card);
  display: flex;
  align-items: center;
}

.hist__txt {
  font-size: var(--fs-12);
  color: var(--t-2);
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
  padding: var(--sp-2) var(--sp-3);
  min-height: 96rpx;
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

.row__mid {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.row__name {
  font-size: var(--fs-13);
  color: var(--t-1);
  font-weight: 500;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

/* 命中结果给会话名 + 时间同排，和桌面搜索一样能先看时间再决定点不点 */
.row__top {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  min-width: 0;
}

.row__top .row__name {
  flex: 1;
  min-width: 0;
}

.row__time {
  flex: none;
  font-size: var(--fs-11);
  color: var(--t-4);
}

.row__desc {
  font-size: var(--fs-11);
  color: var(--t-3);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.row--msg .row__desc {
  color: var(--t-2);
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

.body__foot {
  height: var(--sp-5);
}
</style>
