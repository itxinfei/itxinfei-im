<template>
  <view v-if="visible" class="sheet" @tap="close">
    <view class="sheet__card" @tap.stop>
      <text v-if="title" class="sheet__title">{{ title }}</text>
      <slot />
    </view>
    <view class="sheet__cancel" @tap.stop="close">
      <text class="sheet__cancel-txt">取消</text>
    </view>
  </view>
</template>

<script setup lang="ts">
/** 底部动作面板：遮罩 + 内容卡 + 取消，内容走默认插槽，编辑类与选择类共用 */
withDefaults(defineProps<{ visible: boolean; title?: string }>(), { title: '' })
const emit = defineEmits<{ (e: 'close'): void }>()

function close() {
  emit('close')
}
</script>

<style scoped>
.sheet {
  position: fixed;
  inset: 0;
  z-index: 40;
  background: rgba(0, 0, 0, 0.42);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--sp-3) calc(var(--sp-4) + var(--safe-bottom));
}

.sheet__card {
  background: var(--bg-card);
  border-radius: var(--r-3);
  overflow: hidden;
  padding-bottom: var(--sp-2);
}

.sheet__title {
  display: block;
  padding: var(--sp-3) var(--sp-4) var(--sp-2);
  font-size: var(--fs-13);
  color: var(--t-3);
  text-align: center;
}

.sheet__cancel {
  height: 104rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-card);
  border-radius: var(--r-3);
}

.sheet__cancel:active {
  background: var(--bg-soft);
}

.sheet__cancel-txt {
  font-size: var(--fs-16);
  color: var(--t-2);
}
</style>
