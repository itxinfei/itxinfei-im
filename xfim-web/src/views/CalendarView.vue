<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import DModal from '@/components/base/DModal.vue'
import { EVENTS, WEEK, WEEK_TITLE, eventsOn, fmtHour, type CalEvent } from '@/mock/calendar'
import { USE_MOCK, calendarApi } from '@/api'

/** 每小时像素高度，24 小时共 1056px，由容器滚动 */
const HOUR_H = 44
const HOURS = Array.from({ length: 24 }, (_, i) => i)

const view = ref<'week' | 'day'>('week')
/** 事件块：mock 用常量，真实模式按本周区间从后端拉 */
const events = ref<CalEvent[]>(USE_MOCK ? [...EVENTS] : [])
const activeDay = ref(WEEK.findIndex((d) => d.isToday) >= 0 ? WEEK.findIndex((d) => d.isToday) : 0)

const days = computed(() => (view.value === 'week' ? WEEK.map((_, i) => i) : [activeDay.value]))

const scroller = ref<HTMLElement | null>(null)
/** 与 .grid-scroll 的 padding-top 保持一致，用于把滚动位置对齐到整点线 */
const GRID_PAD_TOP = 16

function scrollToWorkHours() {
  nextTick(() => {
    const el = scroller.value
    if (!el) return
    const max = el.scrollHeight - el.clientHeight
    const want = Math.min(8 * HOUR_H, max)
    // 对齐到整点线，否则首行刻度会被容器边缘裁掉一半
    const aligned = Math.floor(Math.max(0, want - GRID_PAD_TOP) / HOUR_H) * HOUR_H + GRID_PAD_TOP
    el.scrollTop = Math.max(0, aligned)
  })
}

/** 真实模式：拉本周日程块 */
async function loadEvents() {
  try {
    events.value = await calendarApi.page()
  } catch {
    events.value = []
  }
}

onMounted(() => {
  scrollToWorkHours()
  if (!USE_MOCK) void loadEvents()
})

function selectDay(i: number) {
  activeDay.value = i
  if (view.value === 'day') scrollToWorkHours()
  // 窄窗（<=1200）右侧当日面板隐藏，点日期头直接弹当日列表
  if (window.innerWidth <= 1200) dayPanelOpen.value = true
}

function selectingView(v: 'week' | 'day') {
  view.value = v
  scrollToWorkHours()
}

const activeEvents = computed(() => eventsOn(events.value, activeDay.value))
const activeDayInfo = computed(() => WEEK[activeDay.value])

/** 本周概览：右下角常驻，避免面板下半截空着 */
const weekStats = computed(() =>
  WEEK.map((d, i) => ({ ...d, index: i, count: eventsOn(events.value, i).length })),
)
/** 进度条按当周峰值归一，避免分母写死导致每天都是短条 */
const weekPeak = computed(() => Math.max(1, ...weekStats.value.map((d) => d.count)))

/* ---------- 事件块定位 ---------- */
function topOf(e: CalEvent) {
  return `${e.start * HOUR_H + 1}px`
}

function heightOf(e: CalEvent) {
  const raw = (e.end - e.start) * HOUR_H
  return `${Math.max(raw - 3, 20)}px`
}

/** 半小时以内的日程块高度放不下两行，改成「时间 + 标题」横排 */
function isCompact(e: CalEvent) {
  return e.end - e.start <= 0.5
}

/* ---------- 新建日程 ---------- */
const createOpen = ref(false)
const creating = ref(false)
const form = ref({ title: '', day: activeDay.value, start: '09:00', end: '10:00', place: '' })
let seq = 20

function openCreate(day = activeDay.value) {
  form.value = { title: '', day, start: '09:00', end: '10:00', place: '' }
  dayPanelOpen.value = false
  createOpen.value = true
}

function toHour(t: string): number {
  const [h, m] = t.split(':').map(Number)
  return (h || 0) + (m || 0) / 60
}

async function saveEvent() {
  const title = form.value.title.trim()
  if (!title || creating.value) return
  const start = toHour(form.value.start)
  const end = Math.max(toHour(form.value.end), start + 0.5)
  activeDay.value = form.value.day

  if (!USE_MOCK) {
    const iso = WEEK[form.value.day]?.iso
    if (!iso) return
    creating.value = true
    try {
      await calendarApi.create({
        title,
        location: form.value.place.trim() || undefined,
        // LocalDateTime 走 ISO：yyyy-MM-ddTHH:mm:ss
        startTime: `${iso}T${fmtHour(start)}:00`,
        endTime: `${iso}T${fmtHour(end)}:00`,
        isAllDay: false,
        recurrenceType: 'NONE',
        color: '#1b7dff',
        visibility: 'PUBLIC',
        reminderMinutes: 10,
      })
      createOpen.value = false
      await loadEvents()
    } catch {
      /* 失败保留弹窗，用户可重试 */
    } finally {
      creating.value = false
    }
    return
  }

  events.value.push({
    id: `local-${seq++}`,
    day: form.value.day,
    start,
    end,
    title,
    tone: 'brand',
    place: form.value.place.trim() || undefined,
    owner: '我',
  })
  createOpen.value = false
}

/* ---------- 事件详情 ---------- */
const detail = ref<CalEvent | null>(null)

/* ---------- 窄窗当日日程弹层 ---------- */
const dayPanelOpen = ref(false)
const dayPanelTitle = computed(() => {
  const d = activeDayInfo.value
  return `${d.label} ${d.weekday}${d.isToday ? ' · 今天' : ''}`
})
</script>

<template>
  <div class="calendar">
    <header class="view-head">
      <div class="head-main">
        <h1>日历</h1>
        <div class="nav-group">
          <button class="icon-btn" type="button" aria-label="前一天" @click="activeDay = (activeDay + 6) % 7">
            <DIcon name="chevronLeft" :size="16" />
          </button>
          <button class="today-btn" type="button" @click="selectDay(WEEK.findIndex((d) => d.isToday))">今天</button>
          <button class="icon-btn" type="button" aria-label="后一天" @click="activeDay = (activeDay + 1) % 7">
            <DIcon name="chevronRight" :size="16" />
          </button>
        </div>
        <span class="head-sub">{{ WEEK_TITLE }}</span>
      </div>

      <div class="head-actions">
        <div class="seg" role="tablist" aria-label="日历视图">
          <button
            class="seg-btn"
            :class="{ active: view === 'week' }"
            type="button"
            role="tab"
            :aria-selected="view === 'week'"
            @click="selectingView('week')"
          >
            周
          </button>
          <button
            class="seg-btn"
            :class="{ active: view === 'day' }"
            type="button"
            role="tab"
            :aria-selected="view === 'day'"
            @click="selectingView('day')"
          >
            日
          </button>
        </div>
        <DButton variant="primary" size="sm" @click="openCreate()">
          <DIcon name="plus" :size="14" />
          新建日程
        </DButton>
      </div>
    </header>

    <div class="cal-body">
      <div class="cal-main">
        <!-- 列头 -->
        <div class="col-head">
          <div class="gutter" />
          <div class="head-days">
            <button
              v-for="i in days"
              :key="i"
              class="day-head"
              :class="{ today: WEEK[i].isToday, active: activeDay === i }"
              type="button"
              @click="selectDay(i)"
            >
              <span class="dh-week">{{ WEEK[i].weekday }}</span>
              <span class="dh-date">{{ WEEK[i].label }}</span>
              <span v-if="eventsOn(events, i).length" class="dh-count">
                {{ eventsOn(events, i).length }}
              </span>
            </button>
          </div>
        </div>

        <!-- 时间网格 -->
        <div ref="scroller" class="grid-scroll">
          <div class="grid">
            <div class="axis">
              <div v-for="h in HOURS" :key="h" class="axis-row" :style="{ height: HOUR_H + 'px' }">
                <span>{{ String(h).padStart(2, '0') }}:00</span>
              </div>
            </div>
            <div
              class="cols"
              :style="{ gridTemplateColumns: `repeat(${days.length}, minmax(0, 1fr))` }"
            >
              <div v-for="i in days" :key="i" class="col" :class="{ today: WEEK[i].isToday }">
                <button
                  v-for="e in eventsOn(events, i)"
                  :key="e.id"
                  class="event"
                  :class="[`ev-${e.tone}`, { compact: isCompact(e) }]"
                  type="button"
                  :style="{ top: topOf(e), height: heightOf(e) }"
                  @click="detail = e"
                >
                  <template v-if="isCompact(e)">
                    <span class="ev-time">{{ fmtHour(e.start) }}</span>
                    <span class="ev-title ellipsis">{{ e.title }}</span>
                  </template>
                  <template v-else>
                    <span class="ev-title ellipsis">{{ e.title }}</span>
                    <span class="ev-time">{{ fmtHour(e.start) }}</span>
                  </template>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 当日日程 -->
      <aside class="day-panel">
        <div class="day-title">
          <div>
            <span class="day-num">{{ activeDayInfo.label }}</span>
            <span class="day-week">{{ activeDayInfo.weekday }}</span>
            <span v-if="activeDayInfo.isToday" class="today-tag">今天</span>
          </div>
          <span class="day-count">{{ activeEvents.length }} 个日程</span>
        </div>

        <div class="day-list">
          <button v-for="e in activeEvents" :key="e.id" class="day-item" type="button" @click="detail = e">
            <span class="day-bar" :class="`bar-${e.tone}`" />
            <span class="day-main">
              <span class="day-name">{{ e.title }}</span>
              <span class="day-meta">{{ fmtHour(e.start) }} - {{ fmtHour(e.end) }} · {{ e.place || '未设置地点' }}</span>
            </span>
          </button>
          <div v-if="!activeEvents.length" class="day-empty">今天没有日程，享受空白</div>
        </div>

        <section class="next-day">
          <div class="nd-title">本周概览 · {{ events.length }} 个日程</div>
          <div class="nd-list">
            <button
              v-for="d in weekStats"
              :key="d.iso"
              class="week-row"
              :class="{ active: activeDay === d.index, today: d.isToday }"
              type="button"
              @click="selectDay(d.index)"
            >
              <span class="wr-date">{{ d.weekday }} {{ d.label }}</span>
              <span class="wr-bar"><span class="wr-fill" :style="{ width: (d.count / weekPeak) * 100 + '%' }" /></span>
              <span class="wr-count">{{ d.count }}</span>
            </button>
          </div>
        </section>

        <div class="day-foot">
          <DButton variant="secondary" block size="sm" @click="openCreate()">
            <DIcon name="plus" :size="14" />
            新建日程
          </DButton>
        </div>
      </aside>
    </div>

    <!-- 窄窗当日日程：右栏隐藏后点日期头弹出，复用同一套 day-item 结构 -->
    <DModal v-model="dayPanelOpen" :title="dayPanelTitle" :width="440">
      <div class="day-list modal-day-list">
        <button v-for="e in activeEvents" :key="e.id" class="day-item" type="button" @click="detail = e">
          <span class="day-bar" :class="`bar-${e.tone}`" />
          <span class="day-main">
            <span class="day-name">{{ e.title }}</span>
            <span class="day-meta">{{ fmtHour(e.start) }} - {{ fmtHour(e.end) }} · {{ e.place || '未设置地点' }}</span>
          </span>
        </button>
        <div v-if="!activeEvents.length" class="day-empty">这一天没有日程，享受空白</div>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="dayPanelOpen = false">关闭</DButton>
        <DButton variant="primary" @click="openCreate()">新建日程</DButton>
      </template>
    </DModal>

    <!-- 新建日程 -->
    <DModal v-model="createOpen" title="新建日程" :width="480">
      <div class="form">
        <label class="field">
          <span class="label">日程主题</span>
          <input v-model="form.title" class="input" type="text" placeholder="例如：产品需求评审" />
        </label>
        <div class="row-2">
          <label class="field">
            <span class="label">日期</span>
            <select v-model.number="form.day" class="input">
              <option v-for="(d, i) in WEEK" :key="d.iso" :value="i">{{ d.label }} {{ d.weekday }}</option>
            </select>
          </label>
          <label class="field">
            <span class="label">地点</span>
            <input v-model="form.place" class="input" type="text" placeholder="会议室 / 线上" />
          </label>
        </div>
        <div class="row-2">
          <label class="field">
            <span class="label">开始</span>
            <input v-model="form.start" class="input" type="time" />
          </label>
          <label class="field">
            <span class="label">结束</span>
            <input v-model="form.end" class="input" type="time" />
          </label>
        </div>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="createOpen = false">取消</DButton>
        <DButton variant="primary" :disabled="!form.title.trim()" @click="saveEvent">创建日程</DButton>
      </template>
    </DModal>

    <!-- 日程详情 -->
    <DModal :model-value="!!detail" title="日程详情" :width="440" @update:model-value="detail = null">
      <div v-if="detail" class="detail">
        <h3>{{ detail.title }}</h3>
        <div class="detail-row"><DIcon name="clock" :size="15" />{{ WEEK[detail.day].weekday }} {{ WEEK[detail.day].label }} · {{ fmtHour(detail.start) }} - {{ fmtHour(detail.end) }}</div>
        <div class="detail-row"><DIcon name="building" :size="15" />{{ detail.place || '未设置地点' }}</div>
        <div class="detail-row"><DIcon name="users" :size="15" />{{ detail.owner || '我' }}</div>
      </div>
      <template #footer>
        <DButton variant="secondary" @click="detail = null">关闭</DButton>
      </template>
    </DModal>
  </div>
</template>

<style scoped>
.calendar {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background: var(--dt-bg-card);
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
  padding: 0 var(--dt-space-5);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-main {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.nav-group {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 2px;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.icon-btn {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-sm);
  color: var(--dt-text-secondary);
}

.icon-btn:hover {
  background: var(--dt-bg-card);
  color: var(--dt-text-primary);
}

.today-btn {
  height: 28px;
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-sm);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

.today-btn:hover {
  background: var(--dt-bg-card);
/* 分隔线右移，避免与日历网格混在一起 */
}

.head-sub {
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-actions {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
}

.seg {
  display: flex;
  padding: 2px;
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
}

.seg-btn {
  width: 36px;
  height: 26px;
  border-radius: var(--dt-radius-sm);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

.seg-btn.active {
  background: var(--dt-bg-card);
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
  box-shadow: var(--dt-shadow-1);
}
/* ---------- 主体 ---------- */
.cal-body {
  flex: 1;
  min-height: 0;
  display: flex;
}

.cal-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.col-head {
  display: flex;
  flex-shrink: 0;
  height: 56px;
  border-bottom: 1px solid var(--dt-border-light);
}

.gutter {
  width: 56px;
  flex-shrink: 0;
}

.head-days {
  flex: 1;
  display: grid;
  grid-auto-columns: minmax(0, 1fr);
  grid-auto-flow: column;
}

.day-head {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  border-left: 1px solid var(--dt-border-light);
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

/* 日程数量角标：只在窄窗显示（媒体查询里放开） */
.dh-count {
  display: none;
}

.day-head:hover {
  background: var(--dt-bg-panel);
}

.day-head.active {
  background: var(--dt-bg-active);
}

.day-head .dh-date {
  font-size: var(--dt-fs-base);
  color: var(--dt-text-primary);
  font-variant-numeric: tabular-nums;
}

.day-head.today .dh-date {
  display: inline-grid;
  place-items: center;
  min-width: 28px;
  height: 28px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
  color: var(--dt-text-inverse);
  font-weight: var(--dt-fw-medium);
}

.day-head.today .dh-week {
  color: var(--dt-brand);
}

.grid-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  /* 时间标签用 translateY(-6px) 骑在整点线上，容器留白避免首行刻度被裁 */
  padding-top: var(--dt-space-4);
}

.grid {
  display: flex;
}

.axis {
  width: 56px;
  flex-shrink: 0;
  padding-top: 0;
}

.axis-row {
  position: relative;
  display: flex;
  justify-content: flex-end;
  padding-right: var(--dt-space-2);
}

.axis-row span {
  transform: translateY(-6px);
  font-size: 11px;
  color: var(--dt-text-tertiary);
  font-variant-numeric: tabular-nums;
}

.cols {
  flex: 1;
  display: grid;
  min-width: 0;
}

.col {
  position: relative;
  border-left: 1px solid var(--dt-border-light);
  background-image: repeating-linear-gradient(
    to bottom,
    transparent 0,
    transparent 43px,
    var(--dt-border-light) 43px,
    var(--dt-border-light) 44px
  );
  min-height: 1056px;
}

.col.today {
  background-color: var(--dt-bg-panel);
}

.event {
  position: absolute;
  left: 4px;
  right: 4px;
  display: flex;
  flex-direction: column;
  gap: 1px;
  padding: 2px 6px;
  border-radius: var(--dt-radius-sm);
  border-left: 2px solid currentColor;
  text-align: left;
  overflow: hidden;
}

.event:hover {
  filter: brightness(0.96);
}

.ev-title {
  font-size: 11px;
  font-weight: var(--dt-fw-medium);
  color: var(--dt-text-primary);
  line-height: 1.3;
}

.ev-time {
  font-size: 10px;
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.ev-brand {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}
.ev-success {
  background: var(--dt-success-light);
  color: var(--dt-success);
}
.ev-warning {
  background: var(--dt-warning-light);
  color: var(--dt-warning);
}
.ev-purple {
  background: var(--dt-purple-light);
  color: var(--dt-purple);
}
.ev-pink {
  background: var(--dt-pink-light);
  color: var(--dt-pink);
}

/* ---------- 右侧当日 ---------- */
.day-panel {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  border-left: 1px solid var(--dt-border-light);
  background: var(--dt-bg-card);
}

.day-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-2);
  padding: var(--dt-space-4) var(--dt-space-5) var(--dt-space-3);
  border-bottom: 1px solid var(--dt-border-light);
}

.day-num {
  font-size: var(--dt-fs-lg);
  font-weight: var(--dt-fw-semibold);
  font-variant-numeric: tabular-nums;
}

.day-week {
  margin-left: 6px;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.today-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand-light);
  color: var(--dt-brand);
  font-size: 10px;
}

.day-count {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.day-list {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-2) var(--dt-space-3);
}

.day-item {
  display: flex;
  gap: var(--dt-space-2);
  width: 100%;
  padding: var(--dt-space-2);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.day-item:hover {
  background: var(--dt-bg-hover);
}

.day-bar {
  width: 3px;
  border-radius: var(--dt-radius-full);
  flex-shrink: 0;
}

.bar-brand {
  background: var(--dt-brand);
}
.bar-success {
  background: var(--dt-success);
}
.bar-warning {
  background: var(--dt-warning);
}
.bar-purple {
  background: var(--dt-purple);
}
.bar-pink {
  background: var(--dt-pink);
}

.day-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.day-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  font-weight: var(--dt-fw-medium);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.day-meta {
  font-size: 11px;
  color: var(--dt-text-secondary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.day-empty {
  padding: var(--dt-space-8) var(--dt-space-4);
  text-align: center;
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-tertiary);
}

.day-foot {
  padding: var(--dt-space-3) var(--dt-space-4);
  border-top: 1px solid var(--dt-border-light);
}

.event.compact {
  flex-direction: row;
  align-items: center;
  gap: 6px;
}

/* 弹层里的当日列表：去掉面板里的 flex:1，限制高度走内部滚动 */
.modal-day-list {
  flex: none;
  max-height: 52vh;
}

/* 窄窗（<=1200）：右栏让位给时间网格，当日日程改弹层（点日期头触发） */
@media (max-width: 1200px) {
  .day-panel {
    display: none;
  }

  .dh-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    position: absolute;
    top: 4px;
    right: 6px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    border-radius: var(--dt-radius-full);
    background: var(--dt-unread);
    color: var(--dt-text-inverse);
    font-size: 10px;
    line-height: 16px;
  }
}

.event.compact .ev-title {
  flex: 1;
  min-width: 0;
  color: var(--dt-text-primary);
}

.event.compact .ev-time {
  flex-shrink: 0;
}

/* 右侧「明日」分组，避免面板下半截大片空白 */
.next-day {
  flex-shrink: 0;
  max-height: 40%;
  overflow-y: auto;
  padding: var(--dt-space-3) var(--dt-space-5);
  border-top: 1px solid var(--dt-border-light);
  background: var(--dt-bg-panel);
}

.nd-title {
  font-size: 11px;
  color: var(--dt-text-secondary);
  margin-bottom: var(--dt-space-2);
}

.nd-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nd-item {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  padding: var(--dt-space-1) var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-sm);
  text-align: left;
}

.nd-item:hover {
  background: var(--dt-bg-hover);
}

.week-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 100%;
  padding: var(--dt-space-1) var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-sm);
  text-align: left;
}

.week-row:hover {
  background: var(--dt-bg-card);
}

.week-row.active {
  background: var(--dt-bg-active);
}

.wr-date {
  width: 78px;
  flex-shrink: 0;
  font-size: 11px;
  color: var(--dt-text-regular);
  font-variant-numeric: tabular-nums;
}

.week-row.today .wr-date {
  color: var(--dt-brand);
  font-weight: var(--dt-fw-medium);
}

.wr-bar {
  flex: 1;
  height: 4px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-border-light);
  overflow: hidden;
}

.wr-fill {
  display: block;
  height: 100%;
  border-radius: var(--dt-radius-full);
  background: var(--dt-brand);
}

.week-row.today .wr-fill {
  background: var(--dt-brand);
}

.wr-count {
  width: 16px;
  flex-shrink: 0;
  text-align: right;
  font-size: 11px;
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.nd-time {
  flex-shrink: 0;
  font-size: 11px;
  color: var(--dt-text-secondary);
  font-variant-numeric: tabular-nums;
}

.nd-name {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-primary);
}

.nd-empty {
  font-size: 11px;
  color: var(--dt-text-tertiary);
}

/* ---------- 表单 ---------- */
.form {
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.label {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.input {
  height: var(--dt-control-h);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  border: 1px solid var(--dt-border);
  background: var(--dt-bg-card);
  font-size: var(--dt-fs-base);
  outline: none;
}

.input:focus {
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.row-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-3);
}

/* ---------- 详情 ---------- */
.detail h3 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
  margin-bottom: var(--dt-space-3);
}

.detail-row {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  padding: var(--dt-space-1) 0;
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-regular);
}

.detail-row svg {
  color: var(--dt-text-secondary);
}
</style>
