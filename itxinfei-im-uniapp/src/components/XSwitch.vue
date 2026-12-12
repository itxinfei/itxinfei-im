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

/* 条件未满足时不可点：轨道直接压成关闭色并整体减淡，滑块仍停在右侧表示「当前的值」。
   不能沿用开启态的品牌蓝再叠半透明——那会被读成「已经开了但没生效」，
   而实际语义是「这个值由系统决定，你别动」。 */
.x-switch--disabled {
  background: var(--sw-off);
  opacity: 0.55;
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
