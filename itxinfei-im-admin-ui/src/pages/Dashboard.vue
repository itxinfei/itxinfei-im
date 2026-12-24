<template>
  <div class="wrap">
    <header class="pg-head">
      <div class="pg-head__txt">
        <h1>工作台概览</h1>
      </div>
      <div class="pg-head__act">
        <div class="seg">
          <button v-for="r in ranges" :key="r" :class="{ 'is-on': range === r }" @click="range = r">{{ r }}</button>
        </div>
        <el-button plain @click="exportDaily"><XIcon name="download" :size="15" /> 导出日报</el-button>
        <el-button type="primary" @click="refresh"><XIcon name="refresh" :size="15" color="var(--xf-text-inverse)" /> 刷新数据</el-button>
      </div>
    </header>

    <div v-if="overviewFailed" class="alert" role="alert">
      <XIcon name="alert" :size="16" color="var(--c-danger)" />
      <p>概览接口没取到数据，下面显示的是本地示例数值，不是实时统计。</p>
      <el-button plain size="small" @click="load">重试</el-button>
    </div>

    <section class="kpis">
      <StatCard
        v-for="k in overview.kpis"
        :key="k.title"
        :title="k.title"
        :value="k.value"
        :delta="k.delta"
        :note="k.note"
        :icon="k.icon"
        :tone="(k.tone as any)"
        :trend="(k.trend as any) || 'up'"
      />
    </section>

    <section class="grid grid--a">
      <div class="card card--pad">
        <div class="card__head">
          <div class="card__title">
            <h2>消息与活跃趋势</h2>
            <span class="card__sub">消息量走左轴、活跃用户走右轴</span>
          </div>
          <ul class="legend">
            <li v-for="s in trend.series" :key="s.name">
              <span class="dot" :style="{ background: s.color }" />{{ s.name }}
            </li>
          </ul>
        </div>
        <LineChart :labels="trend.labels" :series="trend.series" :height="252" />
      </div>

      <div class="card card--pad">
        <div class="card__head">
          <div class="card__title">
            <h2>会话构成</h2>
            <span class="card__sub">当前活跃会话分布</span>
          </div>
        </div>
        <DonutChart :segments="overview.convTypes" />
        <div class="hint">
          <XIcon name="sparkle" :size="15" color="var(--c-brand)" />
          <span>外部群 138 个，占总会话的 7%；机器人会话 79 个，占 4%。</span>
        </div>
      </div>
    </section>

    <section class="grid grid--b">
      <div class="card">
        <div class="card__head card__head--pad">
          <div class="card__title">
            <h2>DING 待办与超时</h2>
            <span class="card__sub">超时项需人工介入，其余按升级策略自动催办</span>
          </div>
          <router-link to="/ding" class="link">全部 DING <XIcon name="chevronRight" :size="13" color="var(--c-brand)" /></router-link>
        </div>
        <span id="dash-tbl-cap" class="sr-only">DING 概览</span>
        <div class="table-wrap" role="region" tabindex="0" aria-labelledby="dash-tbl-cap">
          <XTable :data="overview.dings" row-key="id">
            <el-table-column label="编号" width="96">
              <template #default="{ row }"><span class="mono muted">{{ row.id }}</span></template>
            </el-table-column>
            <el-table-column label="事项" min-width="200">
              <template #default="{ row }"><span class="strong clip" :title="row.title">{{ row.title }}</span></template>
            </el-table-column>
            <el-table-column label="发起方" width="110">
              <template #default="{ row }">{{ row.from }}</template>
            </el-table-column>
            <el-table-column label="接收方" width="110">
              <template #default="{ row }"><span class="muted">{{ row.to }}</span></template>
            </el-table-column>
            <el-table-column label="级别" width="72">
              <template #default="{ row }"><span class="tag" :class="`tag--${row.level === 'P0' ? 'danger' : row.level === 'P1' ? 'warn' : 'neutral'}`">{{ row.level }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="96">
              <template #default="{ row }"><span class="tag" :class="`tag--${statusTone(row.status)}`">{{ statusText(row.status) }}</span></template>
            </el-table-column>
            <el-table-column label="时间" width="116">
              <template #default="{ row }"><span class="muted mono">{{ row.time }}</span></template>
            </el-table-column>

            <template #empty>
              <div class="empty">
                <XIcon name="list" :size="30" color="var(--t-4)" />
                <p>没有待办的 DING 事项</p>
              </div>
            </template>
          </XTable>
        </div>
      </div>

      <div class="col">
        <div class="card card--pad">
          <div class="card__head">
            <div class="card__title">
              <h2>服务健康度</h2>
              <span class="card__sub">近 1 小时采样</span>
            </div>
          </div>
          <ul class="health">
            <li v-for="h in overview.health" :key="h.label">
              <div class="health__row">
                <span class="health__label">{{ h.label }}</span>
                <span class="health__val" :class="`is-${h.tone}`">{{ h.text }}</span>
              </div>
              <div class="bar"><i :style="{ width: `${h.value}%`, background: toneColor(h.tone) }" /></div>
            </li>
          </ul>
        </div>

        <div class="card card--pad">
          <div class="card__head">
            <div class="card__title">
              <h2>最近活跃用户</h2>
              <span class="card__sub">在线时长 Top 4</span>
            </div>
            <router-link to="/online" class="link">在线列表</router-link>
          </div>
          <ul class="peers">
            <li v-for="p in overview.online" :key="p.name">
              <XAvatar :name="p.name" :size="34" />
              <div class="peers__meta">
                <span class="peers__name">{{ p.name }}</span>
                <span class="peers__dept">{{ p.dept }}</span>
              </div>
              <div class="peers__side">
                <span class="peers__client">{{ p.client }}</span>
                <span class="peers__time mono">{{ p.at }}</span>
              </div>
            </li>
          </ul>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import XTable from '@/components/XTable.vue'
import { useFilterQuery } from '@/composables/useFilterQuery'
import { computed, onMounted, ref } from 'vue'
import XIcon from '@/components/XIcon.vue'
import XAvatar from '@/components/XAvatar.vue'
import StatCard from '@/components/StatCard.vue'
import LineChart from '@/components/LineChart.vue'
import DonutChart from '@/components/DonutChart.vue'
import { overview as overviewSeed } from '@/mock'
import { dashboardApi } from '@/api'
import { toast } from '@/components/toast'
import { exportCsv } from '@/components/download'

/** 先用本地数据渲染，接口回来再覆盖，避免首屏空白；取不到时明确告诉用户这是示例值 */
const overview = ref(overviewSeed)
const overviewFailed = ref(false)

async function load() {
  try {
    const raw = (await dashboardApi.overview()) as typeof overviewSeed & Record<string, unknown>
    /* mock 与真实两种返回形状：mock 带 kpis/trend；真实只有 5 个数字，按名字覆盖 KPI 值 */
    if (raw && Array.isArray((raw as { kpis?: unknown[] }).kpis)) {
      overview.value = raw
    } else if (raw) {
      overview.value = {
        ...overviewSeed,
        kpis: [
          { ...overviewSeed.kpis[0], value: Number(raw.totalUsers ?? 0).toLocaleString() },
          { ...overviewSeed.kpis[1], value: Number(raw.todayMessages ?? 0).toLocaleString() },
          { ...overviewSeed.kpis[2] },
          { ...overviewSeed.kpis[3], value: Number(raw.totalGroups ?? 0).toLocaleString() },
        ],
      }
    }
    overviewFailed.value = false
  } catch {
    /* 取不到就置错误态：本地示例只是占位，不能让人误以为是真的 */
    overviewFailed.value = true
  }
}

onMounted(load)

const ranges = ['近 7 天', '近 30 天', '本季度']
const range = ref('近 7 天')

useFilterQuery({ range }, { defaults: { range: '近 7 天' } })

/** 切范围就换一组数据，不是只换按钮高亮 */
const trend = computed(() => {
  /* 真实后端只返回总量指标，没有 trendByRange，这里必须兜底，否则整页崩 */
  const map = (overview.value.trendByRange ?? {}) as Record<string, typeof overviewSeed.trend>
  return map[range.value] ?? overview.value.trend ?? overviewSeed.trend
})

/** 导出当前时间范围的关键指标，给周会用 */
function exportDaily() {
  exportCsv(
    `工作台日报-${range.value}.csv`,
    ['指标', '数值', '环比', '说明'],
    overview.value.kpis.map((k) => [k.title, k.value, k.delta, k.note]),
  )
  toast(`${range.value}的日报已导出`, 'success')
}

async function refresh() {
  await load()
  const at = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  toast(overviewFailed.value ? '刷新失败，仍显示上一次的数据' : `数据已刷新 · ${at}`, overviewFailed.value ? 'warn' : 'success')
}

function statusText(s: string) {
  return s === 'timeout' ? '已超时' : s === 'pending' ? '待确认' : '已确认'
}
function statusTone(s: string) {
  return s === 'timeout' ? 'danger' : s === 'pending' ? 'warn' : 'success'
}
function toneColor(t: string) {
  return t === 'danger' ? 'var(--xf-danger)' : t === 'warn' ? 'var(--xf-av-4)' : 'var(--xf-av-3)'
}
</script>

<style scoped>
.wrap {
  padding: var(--sp-4) var(--sp-4) var(--sp-6);
  max-width: var(--w-page);
  width: 100%;
  margin: 0 auto;
}

.pg-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: var(--sp-2) 0 var(--sp-3);
}

.pg-head__txt h1 {
  font-size: var(--fs-6);
  font-weight: 650;
  letter-spacing: -0.4px;
  color: var(--t-1);
}

.pg-head__act {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

.seg {
  display: inline-flex;
  padding: 3px;
  border-radius: 10px;
  background: var(--bg-soft);
  border: 1px solid var(--bd-2);
}

.seg button {
  height: 28px;
  padding: 0 12px;
  border-radius: 8px;
  font-size: var(--fs-2);
  color: var(--t-3);
  cursor: pointer;
  transition: color 0.18s, background 0.18s, box-shadow 0.18s;
}

.seg button:hover {
  color: var(--t-1);
}

.seg button.is-on {
  background: var(--xf-bg-card);
  color: var(--t-1);
  font-weight: 600;
  box-shadow: var(--sd-1);
}

.kpis {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--sp-3);
}

.grid {
  display: grid;
  gap: var(--sp-3);
  margin-top: var(--sp-3);
  align-items: start;
}

.grid--a {
  grid-template-columns: minmax(0, 1.62fr) minmax(340px, 1fr);
}

.grid--b {
  grid-template-columns: minmax(0, 1.62fr) minmax(340px, 1fr);
}

.col {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  min-width: 0;
}

.card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  margin-bottom: var(--sp-3);
}

.card__head--pad {
  padding: var(--sp-4) var(--sp-4) 0;
  margin-bottom: 0;
}

.card__title h2 {
  font-size: var(--fs-4);
  font-weight: 600;
  color: var(--t-1);
  letter-spacing: -0.2px;
}

.card__sub {
  display: block;
  margin-top: 4px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.legend {
  display: flex;
  align-items: center;
  gap: 14px;
  flex: none;
  padding-top: 2px;
}

.legend li {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-2);
  color: var(--t-2);
}

.ibtn {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--t-3);
}

.ibtn:hover {
  background: var(--bg-soft);
}

.hint {
  margin-top: var(--sp-3);
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  border-radius: var(--r-2);
  background: var(--c-brand-50);
  font-size: var(--fs-2);
  line-height: 1.6;
  color: var(--text-brand-strong);
}

.link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: var(--fs-2);
  color: var(--c-brand);
  text-decoration: none;
  white-space: nowrap;
}

.link:hover {
  color: var(--c-brand-600);
}

.mono {
  font-variant-numeric: tabular-nums;
  font-feature-settings: 'tnum';
}

.table th,
.table td {
  white-space: nowrap;
}

/* 概览里这张表只有半幅宽度（696px），默认 18px 内边距会把 7 列挤出去 41px，
   收窄内边距再让「事项」列可截断，列就全在卡片里了 */
.grid--b .table th,
.grid--b .table td {
  padding: 0 10px;
}

.grid--b .table td:nth-child(2) {
  max-width: 168px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.muted {
  color: var(--t-3);
}

.strong {
  color: var(--t-1);
  font-weight: 550;
}

.health {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.health__row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 6px;
}

.health__label {
  font-size: var(--fs-2);
  color: var(--t-2);
}

.health__val {
  font-size: var(--fs-2);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.health__val.is-success { color: var(--c-success); }
.health__val.is-warn { color: var(--c-warn); }
.health__val.is-danger { color: var(--c-danger); }

.bar {
  height: 8px;
  border-radius: 999px;
  background: var(--bg-soft);
  overflow: hidden;
}

.bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  transition: width 0.6s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.peers {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.peers li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 6px;
  border-radius: 10px;
  transition: background 0.18s;
}

.peers li:hover {
  background: var(--bg-soft);
}

.peers__meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.peers__name {
  font-size: var(--fs-2);
  font-weight: 600;
  color: var(--t-1);
}

.peers__dept {
  font-size: 11px;
  color: var(--t-4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.peers__side {
  text-align: right;
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.peers__client {
  font-size: 11px;
  color: var(--t-3);
}

.peers__time {
  font-size: 11px;
  color: var(--t-4);
}

@media (max-width: 1180px) {
  .grid--a,
  .grid--b {
    grid-template-columns: minmax(0, 1fr);
  }
  .kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
