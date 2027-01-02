/**
 * 工作台应用目录。先用本地种子，接口回来按真实应用列表替换；
 * 「常用应用」与「快捷操作」分开两份，避免同一屏上下重复。
 */
import { reactive } from 'vue'
import { COMMON_APPS, QUICK_ACTIONS, type AppItem } from '@/mock'
import { appApi, USE_MOCK } from '@/api'

/* 真实模式初值为空，接口回来再填；mock 才用本地种子 */
export const commonApps = reactive<AppItem[]>(USE_MOCK ? COMMON_APPS.map((a) => ({ ...a })) : [])
export const quickApps = reactive<AppItem[]>(USE_MOCK ? QUICK_ACTIONS.map((a) => ({ ...a })) : [])

let loading: Promise<void> | null = null

export function loadApps(): Promise<void> {
  if (loading) return loading
  loading = appApi
    .list()
    .then(({ common, quick }) => {
      if (Array.isArray(common) && common.length) commonApps.splice(0, commonApps.length, ...common)
      if (Array.isArray(quick) && quick.length) quickApps.splice(0, quickApps.length, ...quick)
    })
    .catch(() => {
      /* 离线时保留种子目录 */
    })
    .finally(() => {
      loading = null
    })
  return loading
}
