<template>
  <view v-if="feedback.modal.show" class="xf-mask" @tap="answerModal(false)">
    <view class="xf-modal" role="dialog" aria-modal="true" :aria-label="feedback.modal.title" @tap.stop>
      <view class="xf-modal__hd">
        <text class="xf-modal__title">{{ feedback.modal.title }}</text>
      </view>
      <view v-if="feedback.modal.content" class="xf-modal__bd">
        <text class="xf-modal__text">{{ feedback.modal.content }}</text>
      </view>
      <view class="xf-modal__ft">
        <view v-if="feedback.modal.cancelText" class="xf-modal__btn" role="button" @tap="answerModal(false)">
          <text>{{ feedback.modal.cancelText }}</text>
        </view>
        <view
          class="xf-modal__btn"
          :class="feedback.modal.danger ? 'is-danger' : 'is-primary'"
          role="button"
          @tap="answerModal(true)"
        >
          <text>{{ feedback.modal.confirmText }}</text>
        </view>
      </view>
    </view>
  </view>

  <view v-if="feedback.toast.show" class="xf-toast" role="status" :class="{ 'is-success': feedback.toast.icon === 'success' }">
    <text class="xf-toast__text">{{ feedback.toast.text }}</text>
  </view>
</template>

<script setup lang="ts">
import { answerModal, feedback } from '@/ui/feedback'
</script>

<style scoped>
.xf-mask {
  position: fixed;
  inset: 0;
  z-index: 1999;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--xf-bg-mask);
}

.xf-modal {
  width: 600rpx;
  overflow: hidden;
  border-radius: var(--r-4);
  background: var(--xf-bg-card);
  box-shadow: var(--xf-shadow-3);
}

.xf-modal__hd {
  padding: var(--sp-5) var(--sp-5) 0;
}

.xf-modal__title {
  display: block;
  font-size: var(--fs-17);
  font-weight: 600;
  line-height: 1.4;
  color: var(--xf-text-primary);
}

.xf-modal__bd {
  padding: var(--sp-2) var(--sp-5) var(--sp-5);
}

.xf-modal__text {
  font-size: var(--fs-15);
  line-height: 1.65;
  color: var(--xf-text-regular);
  white-space: pre-line;
}

.xf-modal__ft {
  display: flex;
  border-top: 1rpx solid var(--xf-border-light);
}

.xf-modal__btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 104rpx;
  font-size: var(--fs-16);
  font-weight: 500;
  color: var(--xf-text-regular);
}

.xf-modal__btn + .xf-modal__btn {
  border-left: 1rpx solid var(--xf-border-light);
}

.xf-modal__btn.is-primary {
  color: var(--xf-brand);
}

.xf-modal__btn.is-danger {
  color: var(--xf-danger);
}

.xf-modal__btn:active {
  background: var(--xf-bg-soft);
}

.xf-toast {
  position: fixed;
  top: 50%;
  left: 50%;
  z-index: 2000;
  max-width: 560rpx;
  padding: var(--sp-2) var(--sp-4);
  border-radius: var(--r-2);
  background: var(--xf-bg-viewer);
  transform: translate(-50%, -50%);
}

.xf-toast__text {
  font-size: var(--fs-14);
  font-weight: 500;
  line-height: 1.45;
  color: var(--xf-text-inverse);
}
</style>
