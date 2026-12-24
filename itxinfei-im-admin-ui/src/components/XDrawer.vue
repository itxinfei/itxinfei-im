<template>
  <!-- 详情抽屉统一用 Element Plus el-drawer，对外 props / 插槽保持不变 -->
  <el-drawer
    :model-value="modelValue"
    :size="`${width}px`"
    direction="rtl"
    :show-close="false"
    append-to-body
    class="xf-drawer"
    @update:model-value="(v: boolean) => emit('update:modelValue', v)"
  >
    <template #header>
      <header class="dr__head">
        <div class="dr__hd">
          <h3>{{ title }}</h3>
          <p v-if="subtitle">{{ subtitle }}</p>
        </div>
        <el-icon class="dr__x" aria-label="关闭" @click="emit('update:modelValue', false)">
          <Close />
        </el-icon>
      </header>
    </template>

    <div class="dr__body">
      <slot />
    </div>

    <template v-if="$slots.footer" #footer>
      <footer class="dr__foot">
        <slot name="footer" />
      </footer>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { Close } from '@element-plus/icons-vue'

withDefaults(
  defineProps<{ modelValue: boolean; title: string; subtitle?: string; width?: number }>(),
  { width: 460 },
)

const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>()
</script>

<style scoped>
.dr__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-4) var(--sp-4) 14px;
  border-bottom: 1px solid var(--bd-2);
}

.dr__hd h3 {
  font-size: var(--fs-4);
  font-weight: 650;
  letter-spacing: -0.3px;
  color: var(--t-1);
}

.dr__hd p {
  margin-top: 4px;
  font-size: var(--fs-1);
  color: var(--t-4);
}

.dr__x {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: var(--xf-radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--t-3);
  cursor: pointer;
  transition: background 0.18s, color 0.18s;
}

.dr__x:hover {
  background: var(--bg-soft);
  color: var(--t-1);
}

.dr__body {
  min-height: 0;
  padding: var(--sp-4);
}

.dr__foot {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px var(--sp-4);
  border-top: 1px solid var(--bd-2);
  background: var(--bg-brand-ghost);
}
</style>
