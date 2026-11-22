<template>
  <div class="chart" :style="{ height: `${height}px` }">
    <div class="plot">
      <div class="plot__grid" />
      <svg class="plot__svg" viewBox="0 0 100 100" preserveAspectRatio="none">
        <defs>
          <linearGradient v-for="(s, si) in series" :key="`g${si}`" :id="`grad-${uid}-${si}`" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" :stop-color="s.color" stop-opacity="0.2" />
            <stop offset="100%" :stop-color="s.color" stop-opacity="0" />
          </linearGradient>
        </defs>

        <template v-for="(s, si) in series" :key="si">
          <path v-if="si === 0 && fill" :d="areaPath(si)" :fill="`url(#grad-${uid}-${si})`" />
          <path
            :d="linePath(si)"
            :stroke="s.color"
            stroke-width="2"
            fill="none"
            vector-effect="non-scaling-stroke"
            stroke-linecap="round"
            stroke-linejoin="round"
            :stroke-dasharray="si === 0 ? undefined : '7 4'"
            :stroke-opacity="si === 0 ? 1 : 0.9"
          />
        </template>
      </svg>

      <div class="axis axis--l">
        <span v-for="t in ticks(0)" :key="t">{{ t }}</span>
      </div>
      <div v-if="series.length > 1" class="axis axis--r">
        <span v-for="t in ticks(1)" :key="t">{{ t }}</span>
      </div>
    </div>

    <div class="labels">
      <span v-for="l in labels" :key="l">{{ l }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

type Series = { name: string; color: string; values: number[] }

const props = withDefaults(
  defineProps<{ labels: string[]; series: Series[]; height?: number; fill?: boolean }>(),
  { height: 240, fill: true },
)

const uid = Math.random().toString(36).slice(2, 6)

/** 多序列时各自独立归一化（左右双轴），避免量级差把短线压平 */
const maxes = computed(() => props.series.map((s) => Math.max(...s.values, 1) * 1.16))

const xLimit = computed(() => (props.series.length > 1 ? 92 : 100))
const TOP = 6
const BASE = 100
const PLOT = BASE - TOP

function fmt(v: number) {
  if (v >= 10000) return `${Math.round(v / 1000)}k`
  if (v >= 1000) return `${(v / 1000).toFixed(1)}k`
  return String(Math.round(v))
}

function ticks(i: number) {
  const m = maxes.value[i] ?? 1
  return [m, m * 0.66, m * 0.33, 0].map(fmt)
}

function point(i: number, v: number, n: number, si: number) {
  const x = n === 1 ? xLimit.value / 2 : (i / (n - 1)) * xLimit.value
  const y = BASE - (v / (maxes.value[si] ?? 1)) * PLOT
  return [x, y] as const
}

function linePath(si: number) {
  const vals = props.series[si].values
  const n = vals.length
  return vals
    .map((v, i) => {
      const [x, y] = point(i, v, n, si)
      return `${i === 0 ? 'M' : 'L'}${x.toFixed(2)} ${y.toFixed(2)}`
    })
    .join(' ')
}

function areaPath(si: number) {
  const vals = props.series[si].values
  const n = vals.length
  const pts = vals
    .map((v, i) => {
      const [x, y] = point(i, v, n, si)
      return `${x.toFixed(2)} ${y.toFixed(2)}`
    })
    .join(' L')
  return `M${pts} L${xLimit.value} ${BASE} L0 ${BASE} Z`
}
</script>

<style scoped>
.chart {
  display: flex;
  flex-direction: column;
}

.plot {
  position: relative;
  flex: 1;
  min-height: 0;
  padding-left: 42px;
}

.plot__grid {
  position: absolute;
  left: 42px;
  right: 0;
  top: 0;
  bottom: 0;
  background-image: repeating-linear-gradient(to bottom, var(--bd-2) 0 1px, transparent 1px 33.33%);
  opacity: 0.95;
}

.plot__svg {
  position: relative;
  width: 100%;
  height: 100%;
}

.axis {
  position: absolute;
  top: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: var(--fs-1);
  color: var(--t-4);
  font-variant-numeric: tabular-nums;
  pointer-events: none;
}

.axis span {
  line-height: 1;
}

.axis--l {
  left: 0;
  width: 36px;
}

.axis--l span {
  text-align: right;
}

.axis--r {
  right: 0;
  width: 40px;
}

.axis--r span {
  text-align: right;
  color: var(--t-4);
  opacity: 0.85;
}

.labels {
  flex: none;
  height: 24px;
  margin-top: 8px;
  padding-left: 42px;
  display: flex;
  justify-content: space-between;
  font-size: var(--fs-1);
  color: var(--t-4);
}
</style>
