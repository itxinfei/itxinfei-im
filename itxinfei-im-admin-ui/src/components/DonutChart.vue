<template>
  <div class="donut">
    <div class="donut__ring">
      <svg viewBox="0 0 120 120" class="donut__svg">
        <circle cx="60" cy="60" r="46" fill="none" :style="{ stroke: 'var(--bg-soft)' }" stroke-width="14" />
        <circle
          v-for="(seg, i) in arcs"
          :key="i"
          cx="60"
          cy="60"
          r="46"
          fill="none"
          :stroke="seg.color"
          stroke-width="14"
          :stroke-dasharray="`${seg.len} ${circ}`"
          :stroke-dashoffset="`${seg.offset}`"
          stroke-linecap="butt"
        />
      </svg>
      <div class="donut__center">
        <span class="donut__total">{{ totalText }}</span>
        <span class="donut__cap">总数</span>
      </div>
    </div>
    <ul class="donut__legend">
      <li v-for="s in segments" :key="s.label">
        <span class="dot" :style="{ background: s.color }" />
        <span class="donut__label">{{ s.label }}</span>
        <span class="donut__num">{{ s.value }}</span>
        <span class="donut__pct">{{ pct(s.value) }}</span>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

type Seg = { label: string; value: number; color: string }

const props = withDefaults(defineProps<{ segments: Seg[]; unit?: string }>(), { unit: '' })

const circ = 2 * Math.PI * 46

const total = computed(() => props.segments.reduce((a, b) => a + b.value, 0) || 1)

const totalText = computed(() => `${total.value}${props.unit}`)

const arcs = computed(() => {
  let acc = 0
  return props.segments.map((s) => {
    const len = (s.value / total.value) * circ
    const offset = -acc
    acc += len
    return { len, offset, color: s.color }
  })
})

function pct(v: number) {
  return `${Math.round((v / total.value) * 100)}%`
}
</script>

<style scoped>
.donut {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
}

.donut__ring {
  position: relative;
  width: 152px;
  height: 152px;
  flex: none;
}

.donut__svg {
  width: 100%;
  height: 100%;
}

.donut__center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.donut__total {
  font-size: var(--fs-5);
  font-weight: 650;
  color: var(--t-1);
  font-variant-numeric: tabular-nums;
}

.donut__cap {
  font-size: var(--fs-1);
  color: var(--t-4);
}

.donut__legend {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.donut__legend li {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--fs-2);
}

.donut__label {
  color: var(--t-2);
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.donut__num {
  color: var(--t-1);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.donut__pct {
  width: 38px;
  text-align: right;
  color: var(--t-4);
  font-variant-numeric: tabular-nums;
}
</style>
