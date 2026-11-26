/**
 * 组织架构（部门 + 成员）。种子保证首屏可渲染，接口结果到了再替换。
 */
import { reactive } from 'vue'
import { DEPTS, type Dept } from '@/mock'
import { contactApi } from '@/api'

export const depts = reactive<Dept[]>(
  DEPTS.map((d) => ({ ...d, members: d.members.map((m) => ({ ...m })) })),
)

let loading: Promise<void> | null = null

export function loadDepts(): Promise<void> {
  if (loading) return loading
  loading = contactApi
    .depts()
    .then((list: any[]) => {
      const safe = (list || [])
        .filter((d) => d && d.name)
        .map((d) => ({
          name: d.name,
          leader: d.leader || '',
          count: Number(d.count ?? d.members?.length ?? 0),
          members: Array.isArray(d.members) ? d.members : [],
        }))
      if (safe.length) depts.splice(0, depts.length, ...safe)
    })
    .catch(() => {
      /* 离线时保留种子 */
    })
    .finally(() => {
      loading = null
    })
  return loading
}

/** 全公司人数：通讯录与工作台都用它，别再各写一个 32 */
export const memberTotal = () => depts.reduce((n, d) => n + (d.count || d.members.length), 0)
