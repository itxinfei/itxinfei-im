/**
 * 演示头像：只在 mock 模式按姓名/群名兜底，真实接口仍以 src/faces 为准。
 * 群头像按钉钉式 2×2 成员拼图，个人头像是本地职业照。
 */
import zhang from '@/assets/avatars/zhang-san.jpg'
import li from '@/assets/avatars/li-si.jpg'
import wang from '@/assets/avatars/wang-wu.jpg'
import zhao from '@/assets/avatars/zhao-liu.jpg'
import chen from '@/assets/avatars/chen-qi.jpg'
import zhou from '@/assets/avatars/zhou-ba.jpg'
import self from '@/assets/avatars/self.jpg'

export interface DemoAvatar {
  src?: string
  faces?: string[]
  icon?: 'bell' | 'heart'
}

const PEOPLE: Record<string, string> = {
  张三: zhang,
  李四: li,
  王五: wang,
  赵六: zhao,
  陈七: chen,
  周八: zhou,
  架构师: self,
  我: self,
}

const GROUPS: Record<string, string[]> = {
  产品需求评审群: [zhang, li, wang, zhao],
  技术架构组: [wang, chen, zhang, zhou],
  前端开发小组: [chen, zhao, zhou, zhang],
  产品设计部: [li, zhao, zhang, zhou],
  全员大群: [zhang, li, wang, zhao],
}

const SYSTEM: Record<string, DemoAvatar> = {
  'DING 助手': { icon: 'bell' },
  DING助手: { icon: 'bell' },
  心飞服务通知: { icon: 'heart' },
}

export function demoAvatar(name?: string): DemoAvatar | null {
  const key = (name || '').trim()
  if (!key) return null
  if (GROUPS[key]) return { faces: GROUPS[key] }
  if (PEOPLE[key]) return { src: PEOPLE[key] }
  return SYSTEM[key] ?? null
}
