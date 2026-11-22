<script setup lang="ts">
import { computed, ref } from 'vue'
import DButton from '@/components/base/DButton.vue'
import DIcon from '@/components/base/DIcon.vue'
import { APPS, APPROVALS, ATTENDANCE, RECENTS, SHORTCUTS, TODOS } from '@/mock/workbench'

const checkedOut = ref(false)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '凌晨好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const now = new Date()
const clock = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`

const toneClass = (tone: string) => `tone-${tone}`
</script>

<template>
  <div class="workbench">
    <header class="view-head">
      <div class="head-main">
        <h1>工作台</h1>
        <span class="head-sub">心飞科技 · 产品设计部</span>
      </div>
      <div class="head-actions">
        <div class="search">
          <DIcon name="search" :size="14" />
          <input type="text" placeholder="搜索应用、文档、审批" aria-label="搜索工作台" />
        </div>
        <DButton size="sm" variant="secondary">
          <DIcon name="settings" :size="14" />
          自定义
        </DButton>
      </div>
    </header>

    <div class="wb-body">
      <div class="wb-inner">
        <!-- 考勤卡 -->
        <section class="att-card" aria-label="考勤打卡">
          <div class="att-left">
            <div class="att-greet">{{ greeting }}，心飞</div>
            <div class="att-time">
              {{ checkedOut ? '18:06' : ATTENDANCE.checkIn }}
              <span class="att-unit">{{ checkedOut ? '已下班打卡' : '已上班打卡' }}</span>
            </div>
            <div class="att-meta">
              <DIcon name="pin" :size="13" />
              {{ ATTENDANCE.location }}
              <span class="att-sep">·</span>
              {{ ATTENDANCE.date }} {{ ATTENDANCE.weekday }}
            </div>
          </div>

          <div class="att-action">
            <button class="punch-btn" type="button" @click="checkedOut = !checkedOut">
              {{ checkedOut ? '上班打卡' : '下班打卡' }}
            </button>
            <span class="att-hint">当前 {{ clock }} · 标准工时 09:00–18:00</span>
          </div>

          <dl class="att-stats">
            <div class="stat"><dd>{{ ATTENDANCE.late }}</dd><dt>迟到次数</dt></div>
            <div class="stat"><dd>{{ ATTENDANCE.early }}</dd><dt>早退次数</dt></div>
            <div class="stat"><dd>{{ ATTENDANCE.leaveDays }}</dd><dt>请假天数</dt></div>
          </dl>
        </section>

        <!-- 快捷操作 -->
        <section class="card">
          <div class="card-head">
            <h2>快捷操作</h2>
            <button class="head-link" type="button">编辑</button>
          </div>
          <div class="quick-grid">
            <button v-for="s in SHORTCUTS" :key="s.key" class="quick-item" type="button">
              <span class="quick-icon" :class="toneClass(s.tone)">
                <DIcon :name="s.icon" :size="20" />
                <span v-if="s.badge" class="quick-badge">{{ s.badge }}</span>
              </span>
              <span class="quick-label">{{ s.label }}</span>
            </button>
          </div>
        </section>

        <!-- 待办 + 审批 -->
        <div class="two-col">
          <section class="card">
            <div class="card-head">
              <h2>
                <DIcon name="check" :size="15" />
                待办事项
              </h2>
              <button class="head-link" type="button">全部 {{ TODOS.length }}</button>
            </div>
            <div class="list">
              <button v-for="t in TODOS" :key="t.id" class="list-item" type="button">
                <span class="dot" :class="`dot-${t.tone}`" />
                <span class="item-main">
                  <span class="item-name">{{ t.title }}</span>
                  <span class="item-sub">{{ t.due }}</span>
                </span>
                <span class="item-time">{{ t.dueShort }}</span>
              </button>
            </div>
          </section>

          <section class="card">
            <div class="card-head">
              <h2>
                <DIcon name="checkCircle" :size="15" />
                待我审批
              </h2>
              <button class="head-link" type="button">全部 {{ APPROVALS.length }}</button>
            </div>
            <div class="list">
              <button v-for="a in APPROVALS" :key="a.id" class="list-item" type="button">
                <span class="dot" :class="a.status === 'done' ? 'dot-success' : 'dot-warning'" />
                <span class="item-main">
                  <span class="item-name">{{ a.title }}</span>
                  <span class="item-sub">{{ a.from }}</span>
                </span>
                <span class="item-time" :class="{ done: a.status === 'done' }">{{ a.agoShort }}</span>
              </button>
            </div>
          </section>
        </div>

        <!-- 最近使用 -->
        <section class="card">
          <div class="card-head">
            <h2>最近使用</h2>
            <button class="head-link" type="button">更多</button>
          </div>
          <div class="recent-grid">
            <button v-for="r in RECENTS" :key="r.id" class="recent-item" type="button">
              <span class="recent-icon" :class="toneClass(r.tone)">
                <DIcon :name="r.icon" :size="16" />
              </span>
              <span class="recent-main">
                <span class="recent-name ellipsis">{{ r.name }}</span>
                <span class="recent-time">{{ r.time }}</span>
              </span>
            </button>
          </div>
        </section>

        <!-- 常用应用 -->
        <section class="card">
          <div class="card-head">
            <h2>常用应用</h2>
            <span class="head-tools">
              <button class="head-link" type="button">编辑</button>
              <button class="head-link" type="button">管理</button>
            </span>
          </div>
          <div class="app-grid">
            <button v-for="a in APPS" :key="a.key" class="app-item" type="button">
              <span class="app-icon" :class="toneClass(a.tone)">
                <DIcon :name="a.icon" :size="18" />
              </span>
              <span class="app-name">{{ a.name }}</span>
            </button>
            <button class="app-item" type="button">
              <span class="app-icon tone-dashed">
                <DIcon name="plus" :size="18" />
              </span>
              <span class="app-name">添加应用</span>
            </button>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.workbench {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--dt-bg-body);
  overflow: hidden;
}

.view-head {
  height: var(--dt-header-h);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--dt-space-4);
  padding: 0 var(--dt-space-5);
  background: var(--dt-bg-card);
  border-bottom: 1px solid var(--dt-border-light);
}

.head-main {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  min-width: 0;
}

.head-main h1 {
  font-size: var(--dt-fs-md);
  font-weight: var(--dt-fw-semibold);
}

.head-sub {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-actions {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
}

.search {
  display: flex;
  align-items: center;
  gap: var(--dt-space-2);
  width: 240px;
  height: var(--dt-control-h-sm);
  padding: 0 var(--dt-space-3);
  border-radius: var(--dt-radius-md);
  background: var(--dt-bg-panel);
  border: 1px solid var(--dt-border);
  color: var(--dt-text-secondary);
}

.search:focus-within {
  background: var(--dt-bg-card);
  border-color: var(--dt-brand);
  box-shadow: 0 0 0 2px var(--dt-brand-glow);
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: var(--dt-fs-xs);
}

.head-actions :deep(.d-button) {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.wb-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--dt-space-4) var(--dt-space-5) var(--dt-space-6);
}

/* 内容按 1120 上限居中，宽屏不留过大空白 */
.wb-inner {
  width: 100%;
  max-width: 1120px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: var(--dt-space-4);
}

/* ---------- 考勤卡 ---------- */
.att-card {
  display: flex;
  align-items: center;
  gap: var(--dt-space-5);
  padding: var(--dt-space-5) var(--dt-space-6);
  border-radius: var(--dt-radius-xl);
  background: linear-gradient(120deg, #1b7dff 0%, #4a95ff 55%, #6aa8ff 100%);
  color: #fff;
  box-shadow: 0 8px 24px rgba(27, 125, 255, 0.24);
}

.att-left {
  flex: 1;
  min-width: 0;
}

.att-greet {
  font-size: var(--dt-fs-xs);
  opacity: 0.9;
}

.att-time {
  display: flex;
  align-items: baseline;
  gap: var(--dt-space-2);
  margin-top: var(--dt-space-1);
  font-size: 30px;
  font-weight: var(--dt-fw-semibold);
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.5px;
  line-height: var(--dt-lh-tight);
}

.att-unit {
  font-size: var(--dt-fs-xs);
  font-weight: var(--dt-fw-regular);
  opacity: 0.9;
}

.att-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: var(--dt-space-2);
  font-size: var(--dt-fs-xs);
  opacity: 0.88;
}

.att-sep {
  opacity: 0.6;
}

.att-action {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.punch-btn {
  height: 46px;
  padding: 0 var(--dt-space-6);
  border-radius: var(--dt-radius-full);
  background: #fff;
  color: var(--dt-brand);
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transition: transform var(--dt-duration-fast) var(--dt-ease);
}

.punch-btn:hover {
  transform: translateY(-1px);
}

.punch-btn:active {
  transform: translateY(0);
}

.att-hint {
  font-size: 11px;
  opacity: 0.8;
  font-variant-numeric: tabular-nums;
}

.att-stats {
  display: flex;
  flex-shrink: 0;
  padding-left: var(--dt-space-5);
  border-left: 1px solid rgba(255, 255, 255, 0.24);
}

.stat {
  width: 76px;
  text-align: center;
}

.stat dd {
  font-size: var(--dt-fs-xl);
  font-weight: var(--dt-fw-semibold);
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
}

.stat dt {
  font-size: 11px;
  opacity: 0.82;
}

/* ---------- 通用卡片 ---------- */
.card {
  padding: var(--dt-space-4) var(--dt-space-5);
  border-radius: var(--dt-radius-xl);
  background: var(--dt-bg-card);
  border: 1px solid var(--dt-border-light);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--dt-space-3);
}

.card-head h2 {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--dt-fs-base);
  font-weight: var(--dt-fw-semibold);
  color: var(--dt-text-primary);
}

.card-head h2 svg {
  color: var(--dt-text-secondary);
}

.head-link {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
}

.head-link:hover {
  color: var(--dt-brand);
}

.head-tools {
  display: inline-flex;
  gap: var(--dt-space-3);
}

/* ---------- 快捷操作 ---------- */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: var(--dt-space-2);
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--dt-space-2) 0;
  border-radius: var(--dt-radius-lg);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.quick-item:hover {
  background: var(--dt-bg-hover);
}

.quick-icon {
  position: relative;
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: var(--dt-radius-xl);
}

.quick-badge {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: var(--dt-radius-full);
  background: var(--dt-danger);
  color: #fff;
  font-size: 10px;
  line-height: 16px;
  text-align: center;
  border: 1px solid var(--dt-bg-card);
}

.quick-label {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

/* ---------- 双列 ---------- */
.two-col {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-4);
  align-items: start;
}

.list {
  display: flex;
  flex-direction: column;
}

.list-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  width: 100%;
  padding: 10px var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-md);
  text-align: left;
  border-bottom: 1px solid var(--dt-border-light);
}

.list-item:last-child {
  border-bottom: none;
}

.list-item:hover {
  background: var(--dt-bg-hover);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: var(--dt-radius-full);
  flex-shrink: 0;
}

.item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.item-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.item-sub {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

.item-time {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-secondary);
  flex-shrink: 0;
}

.item-time.done {
  color: var(--dt-success);
}

/* ---------- 最近使用 ---------- */
.recent-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--dt-space-2) var(--dt-space-4);
}

.recent-item {
  display: flex;
  align-items: center;
  gap: var(--dt-space-3);
  padding: var(--dt-space-2);
  margin: 0 calc(var(--dt-space-2) * -1);
  border-radius: var(--dt-radius-md);
  text-align: left;
}

.recent-item:hover {
  background: var(--dt-bg-hover);
}

.recent-icon {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: var(--dt-radius-lg);
  flex-shrink: 0;
}

.recent-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.recent-name {
  font-size: var(--dt-fs-sm);
  color: var(--dt-text-primary);
}

.recent-time {
  font-size: 11px;
  color: var(--dt-text-secondary);
}

/* ---------- 应用 ---------- */
.app-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--dt-space-2);
}

.app-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--dt-space-3) 0 var(--dt-space-2);
  border-radius: var(--dt-radius-lg);
  transition: background var(--dt-duration-fast) var(--dt-ease);
}

.app-item:hover {
  background: var(--dt-bg-hover);
}

.app-icon {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: var(--dt-radius-xl);
}

.app-icon.tone-dashed {
  border: 1px dashed var(--dt-border);
  color: var(--dt-text-secondary);
}

.app-name {
  font-size: var(--dt-fs-xs);
  color: var(--dt-text-regular);
}

/* ---------- 色调 ---------- */
.tone-brand {
  background: var(--dt-brand-light);
  color: var(--dt-brand);
}
.tone-warning {
  background: var(--dt-warning-light);
  color: var(--dt-warning);
}
.tone-success {
  background: var(--dt-success-light);
  color: var(--dt-success);
}
.tone-purple {
  background: var(--dt-purple-light);
  color: var(--dt-purple);
}
.tone-brown {
  background: var(--dt-brown-light);
  color: var(--dt-brown);
}
.tone-pink {
  background: var(--dt-pink-light);
  color: var(--dt-pink);
}

/* 列表圆点用实色，不带浅底色 */
.dot-brand {
  background: var(--dt-brand);
}
.dot-warning {
  background: var(--dt-warning);
}
.dot-success {
  background: var(--dt-success);
}
.dot-danger {
  background: var(--dt-danger);
}
</style>
