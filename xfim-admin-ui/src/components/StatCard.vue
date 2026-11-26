<template>
  <div class="stat" :class="`stat--${tone}`">
    <div class="stat__top">
      <span class="stat__icon"><XIcon :name="icon" :size="20" color="var(--xf-text-inverse)" /></span>
      <span class="stat__title">{{ title }}</span>
    </div>
    <div class="stat__value">{{ value }}</div>
    <div class="stat__foot">
      <span class="stat__delta" :class="trend === 'down' ? 'is-down' : 'is-up'">
        {{ trend === 'down' ? '↓' : '↑' }} {{ delta }}
      </span>
      <span class="stat__note">{{ note }}</span>
    </div>
    <span class="stat__glow" />
  </div>
</template>

<script setup lang="ts">
import XIcon from './XIcon.vue'

withDefaults(
  defineProps<{
    title: string
    value: string
    delta: string
    note?: string
    icon: string
    trend?: 'up' | 'down'
    tone?: 'brand' | 'violet' | 'success' | 'warn'
  }>(),
  { note: '较昨日', trend: 'up', tone: 'brand' },
)
</script>

<style scoped>
.stat {
  position: relative;
  overflow: hidden;
  padding: var(--sp-4);
  border-radius: var(--r-3);
  background: var(--bg-card);
  border: 1px solid var(--bd-2);
  box-shadow: var(--sd-1);
  transition: box-shadow 0.24s, transform 0.24s, border-color 0.24s;
}

.stat:hover {
  box-shadow: var(--sd-2);
  transform: translateY(-2px);
  border-color: var(--line-brand);
}

.stat__top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.stat__icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.stat__title {
  font-size: var(--fs-2);
  color: var(--t-3);
}

.stat__value {
  margin-top: var(--sp-3);
  font-size: var(--fs-7);
  font-weight: 650;
  letter-spacing: -0.8px;
  color: var(--t-1);
  font-variant-numeric: tabular-nums;
  line-height: 1.1;
}

.stat__foot {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--fs-1);
}

.stat__delta {
  font-weight: 600;
  color: var(--c-success);
}

.stat__delta.is-down {
  color: var(--c-danger);
}

.stat__note {
  color: var(--t-4);
}

.stat__glow {
  position: absolute;
  right: -46px;
  top: -46px;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  filter: blur(6px);
  opacity: 0.55;
  pointer-events: none;
}

.stat--brand .stat__icon {
  background: var(--grad-brand);
  box-shadow: 0 6px 14px -6px color-mix(in srgb, var(--xf-brand) 70%, transparent);
}

.stat--brand .stat__glow {
  background: radial-gradient(circle, color-mix(in srgb, var(--xf-brand) 18%, transparent), transparent 70%);
}

.stat--violet .stat__icon {
  background: var(--grad-violet);
  box-shadow: 0 6px 14px -6px color-mix(in srgb, var(--xf-purple) 70%, transparent);
}

.stat--violet .stat__glow {
  background: radial-gradient(circle, color-mix(in srgb, var(--xf-purple) 18%, transparent), transparent 70%);
}

.stat--success .stat__icon {
  background: var(--grad-success);
  box-shadow: 0 6px 14px -6px color-mix(in srgb, var(--xf-av-3) 65%, transparent);
}

.stat--success .stat__glow {
  background: radial-gradient(circle, color-mix(in srgb, var(--xf-av-3) 16%, transparent), transparent 70%);
}

.stat--warn .stat__icon {
  background: var(--grad-warn);
  box-shadow: 0 6px 14px -6px color-mix(in srgb, var(--xf-av-4) 65%, transparent);
}

.stat--warn .stat__glow {
  background: radial-gradient(circle, color-mix(in srgb, var(--xf-av-4) 16%, transparent), transparent 70%);
}
</style>
