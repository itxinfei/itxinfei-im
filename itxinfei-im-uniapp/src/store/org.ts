/**
 * 组织架构（部门 + 成员）。种子保证首屏可渲染，接口结果到了再替换。
 */
import { reactive } from 'vue'
import { DEPTS, type Dept, type OrgMember } from '@/mock'
import { contactApi, USE_MOCK } from '@/api'

/* 真实模式初值为空，接口回来再填；mock 才用本地种子 */
export const depts = reactive<Dept[]>(
  USE_MOCK ? DEPTS.map((d) => ({ ...d, members: d.members.map((m) => ({ ...m })) })) : [],
)

let loading: Promise<void> | null = null

export function loadDepts(): Promise<void> {
  if (loading) return loading
  loading = Promise.all([contactApi.depts(), contactApi.members().catch(() => [] as OrgMember[])])
    .then(async ([list, people]) => {
      const safe = (list || [])
        .filter((d: any) => d && d.name)
        .map((d: any) => ({
          id: d.id === undefined ? undefined : Number(d.id),
          name: d.name,
          leader: d.leader || d.leaderName || '',
          count: Number(d.count ?? d.memberCount ?? d.members?.length ?? 0),
          members: Array.isArray(d.members) ? d.members : [],
        }))
      const byDept = new Map<string, OrgMember[]>()
      for (const p of people) {
        if (!p.dept) continue
        const bucket = byDept.get(p.dept) || []
        bucket.push(p)
        byDept.set(p.dept, bucket)
      }
      const merged = await Promise.all(
        safe.map(async (d: any) => {
          if (d.members.length) return d
          // 优先取部门成员接口：它直接带 avatar，且不会只返回最新 10 个用户
          if (d.id !== undefined) {
            const members = await contactApi.deptMembers(d.id).catch(() => [] as OrgMember[])
            if (members.length) return { ...d, members, count: members.length }
          }
          const members = byDept.get(d.name) || []
          return { ...d, members, count: d.count || members.length }
        }),
      )
      if (merged.length) depts.splice(0, depts.length, ...merged)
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
