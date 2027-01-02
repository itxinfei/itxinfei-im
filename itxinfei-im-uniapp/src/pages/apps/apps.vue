<template>
  <view class="xf-app" :class="{ 'xf-app--dark': isDark }">
    <XFeedback />
    <view class="status" />
    <!-- 演示数据标识：仅 USE_MOCK 时出现 -->
    <DemoBanner />
    <XNav title="应用中心" />

    <scroll-view scroll-y class="body" :show-scrollbar="false">
      <view class="sb">
        <XIcon name="search" :size="16" color="var(--t-3)" />
        <input
          v-model="kw"
          class="sb__input"
          type="text"
          placeholder="搜索应用名称或用途"
          placeholder-class="sb__ph"
        />
        <view v-if="kw" class="sb__clear" @tap="kw = ''">
          <XIcon name="close" :size="14" color="#ffffff" />
        </view>
      </view>

      <!-- 搜索态走列表：一行一个应用，能看清用途，比宫格空荡好看 -->
      <view v-if="kw" class="res">
        <view v-for="a in hits" :key="a.label" class="rrow" @tap="openApp(a)">
          <view class="rrow__ico" :style="{ background: a.bg }">
            <XIcon :name="a.icon" :size="22" :color="a.color" />
          </view>
          <view class="rrow__mid">
            <text class="rrow__name">{{ a.label }}</text>
            <text class="rrow__desc">{{ a.desc }}</text>
          </view>
          <XIcon name="chevronRight" :size="14" color="var(--t-4)" />
        </view>
      </view>

      <view v-for="g in groups" v-else :key="g.name" class="grp">
        <text class="grp__h">{{ g.name }}</text>
        <view class="cell">
          <view v-for="a in g.items" :key="a.label" class="app" @tap="openApp(a)">
            <view class="app__ico" :style="{ background: a.bg }">
              <XIcon :name="a.icon" :size="26" :color="a.color" />
              <view v-if="a.badge" class="app__badge">
                <text class="app__badge-txt">{{ a.badge }}</text>
              </view>
            </view>
            <text class="app__name">{{ a.label }}</text>
          </view>
        </view>
      </view>

      <view v-if="kw && !hits.length" class="empty">
        <XIcon name="search" :size="40" color="var(--t-4)" />
        <text class="empty__txt">没有找到「{{ kw }}」</text>
      </view>

      <view class="body__foot" />
    </scroll-view>

    <XSheet :visible="!!active" @close="active = null">
      <view class="det">
        <view class="det__ico" :style="{ background: active?.bg }">
          <XIcon :name="active?.icon ?? 'grid'" :size="34" :color="active?.color" />
        </view>
        <text class="det__name">{{ active?.label }}</text>
        <text class="det__desc">{{ active?.desc }}</text>
      </view>
      <view class="det__act" @tap="launch">
        <text class="det__act-txt">打开应用</text>
      </view>
    </XSheet>
  </view>
</template>

<script setup lang="ts">
import XFeedback from '@/components/XFeedback.vue'
import { showToast } from '@/ui/feedback'
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { isDark } from '@/store/theme'
import XNav from '@/components/XNav.vue'
import XIcon from '@/components/XIcon.vue'
import XSheet from '@/components/XSheet.vue'
import { pendingApp } from '@/store/apps'

type AppItem = {
  label: string
  icon: string
  color: string
  bg: string
  desc: string
  badge?: string
}

type Group = { name: string; items: AppItem[] }

const ALL: Group[] = [
  {
    name: '协同办公',
    items: [
      {
        label: '审批',
        icon: 'edit',
        color: 'var(--c-brand)',
        bg: 'var(--bg-chip)',
        desc: '请假、报销、采购、用印等流程统一发起，支持加签与转交',
        badge: '3',
      },
      {
        label: '考勤',
        icon: 'clock',
        color: 'var(--c-success)',
        bg: 'var(--bg-chip)',
        desc: '上下班打卡、补卡申请与月度考勤统计',
      },
      {
        label: '日历',
        icon: 'calendar',
        color: 'var(--c-purple)',
        bg: 'var(--bg-chip)',
        desc: '创建会议与提醒，可邀请同事并共享忙碌状态',
      },
      {
        label: '视频会议',
        icon: 'video',
        color: 'var(--c-cyan)',
        bg: 'var(--bg-chip)',
        desc: '发起音视频会议，支持屏幕共享与会议纪要',
      },
      {
        label: '云盘',
        icon: 'folder',
        color: 'var(--c-brand)',
        bg: 'var(--bg-chip)',
        desc: '团队文件存储与共享，支持在线预览与权限设置',
      },
      {
        label: '文档',
        icon: 'docs',
        color: 'var(--c-gold)',
        bg: 'var(--bg-chip)',
        desc: '在线文档与表格协作编辑，改动实时同步',
      },
      {
        label: '公告',
        icon: 'megaphone',
        color: 'var(--c-warning)',
        bg: 'var(--bg-chip)',
        desc: '发布全员公告，支持已读统计与置顶',
      },
      {
        label: '邮箱',
        icon: 'mail',
        color: 'var(--c-danger)',
        bg: 'var(--bg-chip)',
        desc: '企业邮箱收发与订阅，可一键转成待办',
        badge: '2',
      },
    ],
  },
  {
    name: '人事行政',
    items: [
      {
        label: '通讯录',
        icon: 'users',
        color: 'var(--c-brand)',
        bg: 'var(--bg-chip)',
        desc: '按部门查看组织架构与同事联系方式',
      },
      {
        label: '招聘',
        icon: 'user',
        color: 'var(--c-purple)',
        bg: 'var(--bg-chip)',
        desc: '简历流转、面试安排与录用审批',
      },
      {
        label: '培训',
        icon: 'briefcase',
        color: 'var(--c-cyan)',
        bg: 'var(--bg-chip)',
        desc: '内部课程报名、学习进度与考试',
      },
      {
        label: '工资条',
        icon: 'award',
        color: 'var(--c-gold)',
        bg: 'var(--bg-chip)',
        desc: '工资条查看与个税明细，仅本人可见',
      },
      {
        label: '绩效',
        icon: 'star',
        color: 'var(--c-pink)',
        bg: 'var(--bg-chip)',
        desc: '季度目标对齐、自评与上级评估',
      },
      {
        label: '合同',
        icon: 'docs',
        color: 'var(--c-warning)',
        bg: 'var(--bg-chip)',
        desc: '合同模板、签署与到期提醒',
      },
      {
        label: '入职',
        icon: 'user',
        color: 'var(--c-success)',
        bg: 'var(--bg-chip)',
        desc: '新同事资料收集、账号开通与工位安排',
      },
      {
        label: '离职',
        icon: 'forward',
        color: 'var(--c-danger)',
        bg: 'var(--bg-chip)',
        desc: '交接清单、权限回收与离职证明开具',
      },
    ],
  },
  {
    name: '效率工具',
    items: [
      {
        label: '待办',
        icon: 'checkCircle',
        color: 'var(--c-success)',
        bg: 'var(--bg-chip)',
        desc: '把消息转成待办，设置截止时间与协作人',
      },
      {
        label: '报表',
        icon: 'grid',
        color: 'var(--c-brand)',
        bg: 'var(--bg-chip)',
        desc: '项目进度与团队人效看板，按周自动更新',
      },
      {
        label: '知识库',
        icon: 'file',
        color: 'var(--c-pink)',
        bg: 'var(--bg-chip)',
        desc: '沉淀规范与复盘，支持全文检索',
      },
      {
        label: '日志',
        icon: 'list',
        color: 'var(--c-brand)',
        bg: 'var(--bg-chip)',
        desc: '提交日报周报，自动汇总到团队看板',
      },
    ],
  },
]

const kw = ref('')
const active = ref<AppItem | null>(null)

const ALL_FLAT = ALL.flatMap((g) => g.items)

const groups = computed<Group[]>(() => ALL)

const hits = computed<AppItem[]>(() => {
  const k = kw.value.trim()
  if (!k) return []
  return ALL_FLAT.filter((a) => a.label.includes(k) || a.desc.includes(k))
})

function openApp(a: AppItem) {
  active.value = a
}

function launch() {
  const name = active.value?.label ?? ''
  active.value = null
  showToast({ title: `正在打开「${name}」`, icon: 'none' })
}

function locate(name: string) {
  if (!name) return
  for (const g of ALL) {
    const hit = g.items.find((a) => a.label === name)
    if (hit) {
      active.value = hit
      return
    }
  }
}

/* 从工作台点具体应用进来时，每次显示都消费一次意图 */
onShow(() => {
  if (pendingApp.value) {
    locate(pendingApp.value)
    pendingApp.value = ''
  }
})

onLoad((q) => {
  if (q?.open) locate(String(q.open))
})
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

/* 搜索条：与全局搜索页同款，避免两处风格不一致 */
.sb {
  height: 72rpx;
  padding: 0 var(--sp-2);
  border-radius: var(--r-full);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  gap: var(--sp-1);
}

.sb__input {
  flex: 1;
  min-width: 0;
  height: 72rpx;
  font-size: var(--fs-13);
  color: var(--t-1);
}

.sb__ph {
  color: var(--t-3);
}

.sb__clear {
  flex: none;
  width: 36rpx;
  height: 36rpx;
  border-radius: 50%;
  background: var(--t-4);
  display: flex;
  align-items: center;
  justify-content: center;
}

.grp {
  margin-top: var(--sp-4);
}

.grp__h {
  display: block;
  padding-left: 4rpx;
  font-size: var(--fs-13);
  font-weight: 600;
  color: var(--t-1);
}

.cell {
  margin-top: var(--sp-2);
  padding: var(--sp-3) 0 var(--sp-1);
  background: var(--bg-card);
  border-radius: var(--r-3);
  display: flex;
  flex-wrap: wrap;
}

.app {
  width: 25%;
  padding: 0 0 var(--sp-3);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.app:active {
  opacity: 0.72;
}

.app__ico {
  position: relative;
  width: 92rpx;
  height: 92rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.app__badge {
  position: absolute;
  top: -10rpx;
  right: -10rpx;
  min-width: 28rpx;
  height: 28rpx;
  padding: 0 6rpx;
  border-radius: var(--r-full);
  background: var(--c-badge);
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
}

.app__badge-txt {
  font-size: 18rpx;
  font-weight: 600;
  color: var(--c-badge-txt);
  line-height: 1;
}

.app__name {
  font-size: var(--fs-12);
  color: var(--t-2);
}

.empty {
  padding-top: 160rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--sp-2);
}

.empty__txt {
  font-size: var(--fs-13);
  color: var(--t-3);
}

/* 搜索结果列表 */
.res {
  margin-top: var(--sp-3);
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
}

.rrow {
  position: relative;
  min-height: 128rpx;
  padding: var(--sp-2) var(--sp-4);
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.rrow:active {
  background: var(--bg-soft);
}

.rrow::after {
  content: '';
  position: absolute;
  left: 96rpx;
  right: 0;
  bottom: 0;
  height: 1rpx;
  background: var(--bd-2);
}

.rrow:last-child::after {
  display: none;
}

.rrow__ico {
  flex: none;
  width: 68rpx;
  height: 68rpx;
  border-radius: var(--r-2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.rrow__mid {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.rrow__name {
  font-size: var(--fs-14);
  color: var(--t-1);
}

.rrow__desc {
  font-size: var(--fs-11);
  color: var(--t-3);
  line-height: 1.4;
}

/* 应用详情面板 */
.det {
  padding: var(--sp-2) var(--sp-4) var(--sp-3);
  display: flex;
  flex-direction: column;
  align-items: center;
}

.det__ico {
  width: 128rpx;
  height: 128rpx;
  border-radius: var(--r-3);
  display: flex;
  align-items: center;
  justify-content: center;
}

.det__name {
  margin-top: var(--sp-2);
  font-size: var(--fs-16);
  font-weight: 600;
  color: var(--t-1);
}

.det__desc {
  margin-top: 8rpx;
  padding: 0 var(--sp-3);
  font-size: var(--fs-12);
  color: var(--t-3);
  line-height: 36rpx;
  text-align: center;
  text-wrap: balance;
}

.det__act {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-top: 1rpx solid var(--bd-2);
}

.det__act:active {
  background: var(--bg-soft);
}

.det__act-txt {
  font-size: var(--fs-16);
  font-weight: 500;
  color: var(--c-brand);
}

.body__foot {
  height: var(--sp-4);
}
</style>
