/**
 * 审批中心事实源：待办、我发起、已处理。
 * 流程节点用于右侧详情时间线。
 */
export interface FlowNode {
  name: string
  role: string
  action: string
  time: string
  state: 'done' | 'current' | 'wait'
}

export type ApprovalStatus = 'pending' | 'approved' | 'rejected'

export interface ApprovalItem {
  id: string
  type: 'leave' | 'expense' | 'travel' | 'purchase'
  title: string
  applicant: string
  dept: string
  /** 表单摘要 */
  fields: { label: string; value: string }[]
  submittedAt: string
  status: ApprovalStatus
  urgent?: boolean
  /** 真实后端返回的"我发起的"列表用它标记，mock 数据不设置 */
  mine?: boolean
  flow: FlowNode[]
}

export const APPROVAL_TYPE: Record<ApprovalItem['type'], { label: string; tone: 'brand' | 'success' | 'warning' | 'purple' }> = {
  leave: { label: '请假', tone: 'warning' },
  expense: { label: '报销', tone: 'brand' },
  travel: { label: '出差', tone: 'success' },
  purchase: { label: '采购', tone: 'purple' },
}

export const APPROVAL_ITEMS: ApprovalItem[] = [
  {
    id: 'ap1',
    type: 'leave',
    title: '请假申请 · 年假 2 天',
    applicant: '李四',
    dept: '产品设计部',
    submittedAt: '11/20 14:20',
    status: 'pending',
    urgent: true,
    fields: [
      { label: '请假类型', value: '年假' },
      { label: '请假时间', value: '11/24 09:00 - 11/25 18:00（2 天）' },
      { label: '请假事由', value: '家中有事，需回老家处理' },
      { label: '工作交接', value: '交互稿已同步给郑冬' },
    ],
    flow: [
      { name: '李四', role: '发起人', action: '提交申请', time: '11/20 14:20', state: 'done' },
      { name: '张三', role: '直属主管', action: '审批中', time: '待处理', state: 'current' },
      { name: '周九', role: 'HRBP', action: '待审批', time: '—', state: 'wait' },
    ],
  },
  {
    id: 'ap2',
    type: 'travel',
    title: '出差申请 · 武汉 → 深圳',
    applicant: '王五',
    dept: '技术研发部',
    submittedAt: '11/19 09:05',
    status: 'pending',
    fields: [
      { label: '出差城市', value: '深圳' },
      { label: '出差时间', value: '11/26 - 11/28（3 天）' },
      { label: '事由', value: '客户现场联调与部署支持' },
      { label: '预算', value: '¥3,200（交通 + 住宿）' },
    ],
    flow: [
      { name: '王五', role: '发起人', action: '提交申请', time: '11/19 09:05', state: 'done' },
      { name: '张三', role: '直属主管', action: '审批中', time: '待处理', state: 'current' },
      { name: '邓艾', role: '财务', action: '待审批', time: '—', state: 'wait' },
    ],
  },
  {
    id: 'ap3',
    type: 'expense',
    title: '报销申请 · 差旅费 ¥1,280',
    applicant: '张三',
    dept: '产品设计部',
    submittedAt: '11/18 16:40',
    status: 'approved',
    fields: [
      { label: '报销类型', value: '差旅费' },
      { label: '金额', value: '¥1,280.00' },
      { label: '关联项目', value: 'XinFei IM · 客户拜访' },
      { label: '票据', value: '4 张（已上传）' },
    ],
    flow: [
      { name: '张三', role: '发起人', action: '提交申请', time: '11/18 16:40', state: 'done' },
      { name: '徐静', role: '部门负责人', action: '同意', time: '11/18 17:02', state: 'done' },
      { name: '邓艾', role: '财务', action: '已打款', time: '11/20 10:15', state: 'done' },
    ],
  },
  {
    id: 'ap4',
    type: 'purchase',
    title: '采购申请 · 设计软件年费',
    applicant: '陈曦',
    dept: '产品设计部',
    submittedAt: '11/17 11:10',
    status: 'pending',
    fields: [
      { label: '采购物品', value: 'Figma 团队版年费（10 席）' },
      { label: '金额', value: '¥9,600.00' },
      { label: '用途', value: '设计协作与交付' },
    ],
    flow: [
      { name: '陈曦', role: '发起人', action: '提交申请', time: '11/17 11:10', state: 'done' },
      { name: '张三', role: '直属主管', action: '审批中', time: '待处理', state: 'current' },
      { name: '邓艾', role: '财务', action: '待审批', time: '—', state: 'wait' },
    ],
  },
]

export const TEMPLATES = [
  { key: 'leave', label: '请假', icon: 'clock' },
  { key: 'expense', label: '报销', icon: 'file' },
  { key: 'travel', label: '出差', icon: 'briefcase' },
  { key: 'purchase', label: '采购', icon: 'grid' },
] as const
