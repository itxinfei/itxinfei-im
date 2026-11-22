import { createStore } from 'vuex'

export interface UiState {
  /** 当前会话 id */
  activeSessionId: string
  /** 右侧信息面板是否展开 */
  infoPanelOpen: boolean
  /** 左侧导航是否折叠（窄屏自动） */
  railCompact: boolean
}

export interface RootState {
  ui: UiState
}

const store = createStore<RootState>({
  modules: {
    ui: {
      namespaced: true,
      state: (): UiState => ({
        activeSessionId: 's-1',
        infoPanelOpen: false,
        railCompact: false,
      }),
      mutations: {
        SET_ACTIVE_SESSION(state, id: string) {
          state.activeSessionId = id
        },
        TOGGLE_INFO_PANEL(state) {
          state.infoPanelOpen = !state.infoPanelOpen
        },
        SET_RAIL_COMPACT(state, compact: boolean) {
          state.railCompact = compact
        },
      },
    },
  },
})

export default store
