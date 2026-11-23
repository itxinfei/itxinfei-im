/**
 * 跨页打开应用中心的意图。
 * 为什么不用 URL 参数：uni H5 复用同一页面时换 query 不会重跑 onLoad，
 * 用户先看过应用中心、返回再点某个应用，详情就弹不出来。
 * 所以把"要打开哪个应用"放进 store，应用中心每次 onShow 消费一次。
 */
import { ref } from 'vue'

export const pendingApp = ref('')

export function openAppCenter(name?: string) {
  pendingApp.value = name ?? ''
  uni.navigateTo({ url: '/pages/apps/apps' })
}
