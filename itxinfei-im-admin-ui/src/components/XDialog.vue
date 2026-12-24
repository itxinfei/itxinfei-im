<template>
  <!-- 确认弹窗统一用 Element Plus el-dialog，对外 props / 事件保持不变 -->
  <el-dialog
    :model-value="modelValue"
    :width="'400px'"
    :show-close="false"
    append-to-body
    class="xf-dialog"
    @update:model-value="(v: boolean) => emit('update:modelValue', v)"
    @close="cancel"
  >
    <div class="dlg__box">
      <span class="dlg__ic" :class="`is-${tone}`">
        <XIcon
          :name="tone === 'danger' ? 'alert' : 'checkCircle'"
          :size="20"
          color="var(--xf-text-inverse)"
        />
      </span>
      <h3>{{ title }}</h3>
      <p>{{ desc }}</p>
    </div>

    <template #footer>
      <div class="dlg__act">
        <el-button class="xf-dlg-btn" @click="cancel">取消</el-button>
        <el-button class="xf-dlg-btn" :type="tone === 'danger' ? 'danger' : 'primary'" @click="confirm">
          {{ confirmText }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import XIcon from '@/components/XIcon.vue'

withDefaults(
  defineProps<{
    modelValue: boolean
    title: string
    desc: string
    confirmText?: string
    tone?: 'danger' | 'primary'
  }>(),
  { confirmText: '确认', tone: 'primary' },
)

const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void; (e: 'confirm'): void }>()

function cancel() {
  emit('update:modelValue', false)
}
function confirm() {
  emit('confirm')
  emit('update:modelValue', false)
}
</script>

<style scoped>
.dlg__box {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.dlg__ic {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 14px;
}

.dlg__ic.is-danger {
  background: var(--grad-danger);
  box-shadow: 0 10px 22px -10px color-mix(in srgb, var(--xf-danger) 90%, transparent);
}

.dlg__ic.is-primary {
  background: var(--grad-brand);
  box-shadow: 0 10px 22px -10px color-mix(in srgb, var(--xf-brand) 90%, transparent);
}

.dlg__box h3 {
  font-size: var(--fs-4);
  font-weight: 650;
  color: var(--t-1);
}

.dlg__box p {
  margin-top: 8px;
  font-size: var(--fs-2);
  line-height: 1.7;
  color: var(--t-3);
}

.dlg__act {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  width: 100%;
}

.xf-dlg-btn {
  width: 100%;
  margin-left: 0;
}
</style>
