/**
 * 演示头像：只在 mock 模式按姓名/群名兜底，真实接口仍以 src/faces 为准。
 * 群头像按钉钉式 2×2 成员拼图，个人头像是本地职业照。
 */
export interface DemoAvatar {
  src?: string
  faces?: string[]
  icon?: 'bell' | 'heart'
}

const p = (file: string) => `/static/avatars/${file}`

const PEOPLE: Record<string, string> = {
  张三: p('zhang-san.jpg'),
  李四: p('li-si.jpg'),
  王五: p('wang-wu.jpg'),
  赵六: p('zhao-liu.jpg'),
  陈七: p('chen-qi.jpg'),
  周八: p('zhou-ba.jpg'),
  架构师: p('self.jpg'),
  我: p('self.jpg'),
}

const GROUPS: Record<string, string[]> = {
  产品需求评审群: [p('zhang-san.jpg'), p('li-si.jpg'), p('wang-wu.jpg'), p('zhao-liu.jpg')],
  技术架构组: [p('wang-wu.jpg'), p('chen-qi.jpg'), p('zhang-san.jpg'), p('zhou-ba.jpg')],
  前端开发小组: [p('chen-qi.jpg'), p('zhao-liu.jpg'), p('zhou-ba.jpg'), p('zhang-san.jpg')],
  产品设计部: [p('li-si.jpg'), p('zhao-liu.jpg'), p('zhang-san.jpg'), p('zhou-ba.jpg')],
  全员大群: [p('zhang-san.jpg'), p('li-si.jpg'), p('wang-wu.jpg'), p('zhao-liu.jpg')],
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
