import { defineStore } from 'pinia'

export interface UiState {
  /** 当前会话 id */
  activeSessionId: string
}

/**
 * 全局 UI 状态（Pinia，替代原 Vuex）。
 * 原 infoPanelOpen / railCompact 两个字段全仓无消费者，一并移除。
 */
export const useUiStore = defineStore('ui', {
  state: (): UiState => ({
    activeSessionId: 's-1',
  }),
  actions: {
    setActiveSession(id: string) {
      this.activeSessionId = id
    },
  },
})
