import { ref } from 'vue'

/**
 * 左侧导航未读总数。
 * 聊天页维护会话列表，是唯一知道真实未读变化的地方；导航栏只读这个共享值，
 * 这样标记已读、收到新消息时角标能立即同步，而不是停在挂载时的快照。
 */
export const unreadTotal = ref(0)

export function setUnreadTotal(total: number): void {
  unreadTotal.value = Math.max(0, total)
}
