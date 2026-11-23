<template>
  <view class="x-switch" :class="{ 'x-switch--on': modelValue, 'x-switch--disabled': disabled }" @tap="toggle">
    <view class="x-switch__knob" />
  </view>
</template>

<script setup lang="ts">
const props = defineProps<{ modelValue: boolean; disabled?: boolean }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>()

function toggle() {
  if (props.disabled) return
  emit('update:modelValue', !props.modelValue)
}
</script>

<style scoped>
.x-switch {
  flex: none;
  position: relative;
  width: 88rpx;
  height: 52rpx;
  border-radius: var(--r-full);
  background: var(--sw-off);
  transition: background 0.16s ease;
}

.x-switch--on {
  background: var(--c-brand);
}

/* 条件未满足时不可点：灰化并吞掉点击，不做「点了没反应」的假开关。
   关闭态本身不额外加类，只靠没有 --on 判断，所以禁用态必须自带名字。 */
.x-switch--disabled {
  opacity: 0.4;
}

.x-switch__knob {
  position: absolute;
  top: 4rpx;
  left: 4rpx;
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: var(--bg-card);
  box-shadow: 0 2rpx 6rpx rgba(31, 35, 41, 0.16);
  transition: transform 0.16s ease;
}

.x-switch--on .x-switch__knob {
  transform: translateX(36rpx);
}
</style>
