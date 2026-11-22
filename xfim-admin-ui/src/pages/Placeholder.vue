<template>
  <div class="wrap">
    <div class="card stage">
      <div class="stage__glow" />
      <div class="stage__grid" />
      <div class="stage__body">
        <span class="chip"><XIcon name="sparkle" :size="14" color="var(--c-brand)" /> 页面建设中</span>
        <h1>{{ meta.title }}</h1>
        <p>{{ meta.desc }}</p>

        <div class="apis">
          <div class="apis__head">
            <XIcon name="list" :size="15" color="var(--t-3)" />
            <span>该页对接的后端接口</span>
            <span class="tag tag--brand">若依风格</span>
          </div>
          <ul>
            <li v-for="a in meta.apis" :key="a">
              <span class="m">{{ method(a) }}</span>
              <code>{{ a }}</code>
            </li>
          </ul>
        </div>

        <div class="stage__act">
          <router-link to="/dashboard" class="btn btn--ghost">返回概览</router-link>
          <button class="btn btn--primary">查看接口文档</button>
        </div>
      </div>
    </div>

    <div class="tips">
      <div v-for="t in tips" :key="t.title" class="tip">
        <span class="tip__ic"><XIcon :name="t.icon" :size="16" :color="t.color" /></span>
        <div>
          <b>{{ t.title }}</b>
          <p>{{ t.desc }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import XIcon from '@/components/XIcon.vue'
import { PLACEHOLDER_META } from '@/mock'

const route = useRoute()

const meta = computed(() => {
  const key = (route.meta.key as string) || 'messages'
  return PLACEHOLDER_META[key] ?? { title: route.meta.title as string, desc: '该页面尚未实现。', apis: [] }
})

function method(path: string) {
  if (path.includes('confirm') || path.includes('update') || path.includes('config')) return 'PUT'
  if (path.includes('create') || path.includes('add')) return 'POST'
  return 'GET'
}

const tips = [
  { title: '统一表格壳', desc: '筛选栏 + 表格 + 分页三段式，与会话页保持一致。', icon: 'list', color: '#1b7dff' },
  { title: '统一空态', desc: '无数据、无权限、加载失败三态共用同一套插画位。', icon: 'search', color: '#7e5bff' },
  { title: '统一抽屉', desc: '详情、编辑一律走右侧抽屉，不打断列表上下文。', icon: 'layers', color: '#00a870' },
]
</script>

<style scoped>
.wrap {
  padding: var(--sp-4) var(--sp-4) var(--sp-6);
  max-width: var(--w-page);
  width: 100%;
  margin: 0 auto;
}

.stage {
  position: relative;
  overflow: hidden;
  padding: var(--sp-6) var(--sp-6);
}

.stage__glow {
  position: absolute;
  right: -80px;
  top: -110px;
  width: 380px;
  height: 380px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(27, 125, 255, 0.16), transparent 66%);
  pointer-events: none;
}

.stage__grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(31, 35, 41, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(31, 35, 41, 0.035) 1px, transparent 1px);
  background-size: 28px 28px;
  mask-image: radial-gradient(circle at 20% 10%, #000 0, transparent 62%);
  pointer-events: none;
}

.stage__body {
  position: relative;
  max-width: 720px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  background: var(--c-brand-50);
  color: var(--c-brand-600);
  font-size: var(--fs-1);
  font-weight: 600;
}

h1 {
  margin-top: var(--sp-3);
  font-size: 28px;
  font-weight: 650;
  letter-spacing: -0.6px;
  color: var(--t-1);
}

p {
  margin-top: 10px;
  font-size: var(--fs-3);
  line-height: 1.7;
  color: var(--t-3);
}

.apis {
  margin-top: var(--sp-4);
  border: 1px solid var(--bd-2);
  border-radius: var(--r-2);
  background: #fbfcfe;
  overflow: hidden;
}

.apis__head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--bd-2);
  font-size: var(--fs-1);
  color: var(--t-3);
}

.apis__head span:nth-child(2) {
  flex: 1;
  letter-spacing: 0.2px;
}

.apis ul {
  padding: 8px 0;
}

.apis li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 14px;
  font-size: var(--fs-2);
}

.m {
  width: 34px;
  flex: none;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.4px;
  color: var(--c-brand);
  background: var(--c-brand-50);
  border-radius: 4px;
  text-align: center;
  line-height: 18px;
}

code {
  font-family: ui-monospace, 'SFMono-Regular', Menlo, Consolas, monospace;
  font-size: 12.5px;
  color: var(--t-2);
}

.stage__act {
  display: flex;
  gap: 10px;
  margin-top: var(--sp-4);
}

.tips {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--sp-3);
  margin-top: var(--sp-3);
}

.tip {
  display: flex;
  gap: 10px;
  padding: var(--sp-3);
  border-radius: var(--r-3);
  background: var(--bg-card);
  border: 1px solid var(--bd-2);
  box-shadow: var(--sd-1);
}

.tip__ic {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 9px;
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
}

.tip b {
  font-size: var(--fs-2);
  color: var(--t-1);
}

.tip p {
  margin-top: 4px;
  font-size: var(--fs-1);
  line-height: 1.6;
  color: var(--t-4);
}

@media (max-width: 1080px) {
  .tips {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
