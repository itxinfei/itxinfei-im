/**
 * 组织架构事实源：5 个部门、32 人。
 * 名称与职位沿用原型与 H5 版保持一致，避免同一个人在不同端口径不同。
 */
export interface Person {
  name: string
  title: string
  dept: string
  /** 工号 */
  id: string
  email: string
  phone: string
  station: string
  /** 汇报对象 */
  reportsTo: string
  online: boolean
  /** 真实头像地址；没有时 DAvatar 按姓名回退 */
  avatar?: string
}

export interface Department {
  name: string
  /** 部门负责人 */
  head: string
  people: Person[]
}

interface RawPerson {
  name: string
  title: string
}

const RAW: { name: string; head: string; people: RawPerson[] }[] = [
  {
    name: '产品设计部',
    head: '徐静',
    people: [
      { name: '张三', title: '产品经理' },
      { name: '李四', title: 'UI 设计师' },
      { name: '郑冬', title: '交互设计师' },
      { name: '刘梅', title: '用户研究员' },
      { name: '陈曦', title: '视觉设计师' },
      { name: '杨帆', title: '产品实习生' },
      { name: '黄磊', title: '产品运营' },
      { name: '徐静', title: '设计总监' },
    ],
  },
  {
    name: '技术研发部',
    head: '何敏',
    people: [
      { name: '王五', title: '前端工程师' },
      { name: '赵六', title: '测试工程师' },
      { name: '钱七', title: '后端工程师' },
      { name: '何敏', title: '架构师' },
      { name: '高翔', title: '运维工程师' },
      { name: '林悦', title: '数据工程师' },
      { name: '罗成', title: '移动端工程师' },
      { name: '梁雪', title: '安全工程师' },
      { name: '宋佳', title: '前端工程师' },
      { name: '唐磊', title: '测试工程师' },
    ],
  },
  {
    name: '市场运营部',
    head: '冯刚',
    people: [
      { name: '孙八', title: '运营专员' },
      { name: '吴十', title: '销售顾问' },
      { name: '韩雪', title: '市场专员' },
      { name: '冯刚', title: '商务经理' },
      { name: '曹颖', title: '客服主管' },
      { name: '许涛', title: '渠道经理' },
    ],
  },
  {
    name: '人力资源部',
    head: '周九',
    people: [
      { name: '周九', title: 'HRBP' },
      { name: '邓琪', title: '招聘专员' },
      { name: '萧然', title: '薪酬绩效' },
      { name: '程琳', title: '行政前台' },
      { name: '袁博', title: '培训经理' },
    ],
  },
  {
    name: '财务法务部',
    head: '邓艾',
    people: [
      { name: '邓艾', title: '财务经理' },
      { name: '苏芮', title: '会计' },
      { name: '卢卡', title: '法务专员' },
    ],
  },
]

/** 工号/邮箱在原型里给前几个人定过值，其余按规则派生 */
const FIXED: Record<string, [string, string, string]> = {
  // [工号, 邮箱前缀, 手机号]
  张三: ['XF10023', 'zhangsan', '138 0013 8023'],
  李四: ['XF10035', 'lisi', '138 0013 8035'],
  王五: ['XF10052', 'wangwu', '138 0013 8052'],
  赵六: ['XF10058', 'zhaoliu', '138 0013 8058'],
  钱七: ['XF10061', 'qianqi', '138 0013 8061'],
  孙八: ['XF10072', 'sunba', '138 0013 8072'],
  周九: ['XF10080', 'zhoujiu', '138 0013 8080'],
  吴十: ['XF10085', 'wushi', '138 0013 8085'],
}

let seq = 0
const DEP_LETTER = ['A', 'B', 'C', 'D', 'E']

export const DEPARTMENTS: Department[] = RAW.map((d, di) => ({
  name: d.name,
  head: d.head,
  people: d.people.map((p) => {
    seq += 1
    const n = 10000 + seq
    const fixed = FIXED[p.name]
    const id = fixed ? fixed[0] : `XF${n}`
    const email = `${fixed ? fixed[1] : 'u' + n}@xinfei.com`
    const phone = fixed ? fixed[2] : `138 0013 ${String(n).slice(-4)}`
    return {
      name: p.name,
      title: p.title,
      dept: d.name,
      id,
      email,
      phone,
      station: `3F-${DEP_LETTER[di]}-${id.slice(-4)}`,
      reportsTo: p.name === d.head ? '林可（CEO）' : `${d.head}（${d.people.find((x) => x.name === d.head)?.title ?? '负责人'}）`,
      // 在线状态按名字稳定散列，避免每次刷新跳变
      online: [...p.name].reduce((s, c) => s + c.charCodeAt(0), 0) % 3 !== 0,
    } satisfies Person
  }),
}))

export const ALL_PEOPLE: Person[] = DEPARTMENTS.flatMap((d) => d.people)

export const COMPANY = { name: '心飞科技有限公司', total: ALL_PEOPLE.length }

export function findPerson(name: string): Person | undefined {
  return ALL_PEOPLE.find((p) => p.name === name)
}

/** 我的群组：通讯录第二个 tab */
export const MY_GROUPS = [
  { name: '产品需求评审群', members: 8, desc: '张三: 交互稿已更新', unread: 3, people: ['张三', '李四', '王五', '赵六'] },
  { name: '技术架构组', members: 12, desc: '部署架构图', unread: 12, people: ['王五', '陈七', '张三', '周八'] },
  { name: '产品设计部', members: 5, desc: '上周消息', unread: 0, people: ['李四', '赵六', '张三', '周八'] },
  { name: '前端开发小组', members: 9, desc: '[待办] 修复 iOS 兼容性', unread: 5, people: ['陈七', '赵六', '周八', '张三'] },
  { name: '全员大群', members: 32, desc: '行政: 本周五团建', unread: 0, people: ['张三', '李四', '王五', '赵六'] },
]
