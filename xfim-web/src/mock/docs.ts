/**
 * 云文档事实源：个人空间 + 团队空间。
 * 数值口径与需求文档 09 的「文档中心」一致。
 */
export interface DocItem {
  id: string
  name: string
  type: 'doc' | 'sheet' | 'slide' | 'pdf' | 'mind'
  space: string
  owner: string
  updated: string
  /** 体积或页数说明 */
  size: string
  starred: boolean
  /** 共享给我的 */
  shared: boolean
  /** 是否当前登录用户创建的（真实模式按 ownerId 判断） */
  mine?: boolean
}

export const DOCS: DocItem[] = [
  { id: 'd1', name: 'XinFei IM 产品需求文档 v3.2', type: 'doc', space: '产品设计部', owner: '张三', updated: '今天 09:12', size: '42 页', starred: true, shared: false },
  { id: 'd2', name: 'Q4 OKR 团队对齐表', type: 'sheet', space: '产品设计部', owner: '李四', updated: '今天 08:40', size: '6 个工作表', starred: true, shared: true },
  { id: 'd3', name: '前端架构设计说明', type: 'doc', space: '技术研发部', owner: '王五', updated: '昨天 18:26', size: '18 页', starred: false, shared: false },
  { id: 'd4', name: '交互稿 v2.1 · 消息模块', type: 'slide', space: '产品设计部', owner: '郑冬', updated: '昨天 16:05', size: '24 页', starred: false, shared: true },
  { id: 'd5', name: '周报模板（团队通用）', type: 'doc', space: '全员共享', owner: '张三', updated: '昨天 11:30', size: '3 页', starred: false, shared: false },
  { id: 'd6', name: '竞品分析：钉钉 8.2 vs 飞书 7.0', type: 'doc', space: '产品设计部', owner: '刘梅', updated: '11/19 15:48', size: '56 页', starred: true, shared: false },
  { id: 'd7', name: '发布检查清单 · 11 月版本', type: 'sheet', space: '技术研发部', owner: '高翔', updated: '11/19 10:22', size: '1 个工作表', starred: false, shared: true },
  { id: 'd8', name: 'RESTful 接口文档 v1.4', type: 'doc', space: '技术研发部', owner: '钱七', updated: '11/18 20:10', size: '62 个端点', starred: false, shared: false },
  { id: 'd9', name: '设计 Token 对照表', type: 'sheet', space: '产品设计部', owner: '陈曦', updated: '11/18 14:02', size: '4 个工作表', starred: false, shared: false },
  { id: 'd10', name: '用户调研纪要 · 10 位受访者', type: 'doc', space: '产品设计部', owner: '刘梅', updated: '11/17 17:35', size: '12 页', starred: false, shared: true },
  { id: 'd11', name: '部署架构图（三期）', type: 'mind', space: '技术研发部', owner: '何敏', updated: '11/17 09:18', size: '38 个节点', starred: false, shared: false },
  { id: 'd12', name: '财务报销制度 2026 版', type: 'pdf', space: '全员共享', owner: '邓艾', updated: '11/16 16:44', size: '2.4 MB', starred: false, shared: true },
]

export interface SpaceNode {
  key: string
  label: string
  count: number
  icon: 'clock' | 'star' | 'user' | 'users'
}

export const PERSON_SPACES: SpaceNode[] = [
  { key: 'recent', label: '最近使用', count: 12, icon: 'clock' },
  { key: 'star', label: '我的收藏', count: 3, icon: 'star' },
  { key: 'mine', label: '我创建的', count: 5, icon: 'user' },
  { key: 'shared', label: '共享给我的', count: 4, icon: 'users' },
]

export const TEAM_SPACES = [
  { key: 'team-product', label: '产品设计部', count: 26 },
  { key: 'team-tech', label: '技术研发部', count: 41 },
  { key: 'team-all', label: '全员共享', count: 9 },
]

/** 文档类型 → 展示名与色调 */
export const DOC_TYPE: Record<DocItem['type'], { label: string; tone: 'brand' | 'success' | 'warning' | 'purple' | 'pink' }> = {
  doc: { label: '文档', tone: 'brand' },
  sheet: { label: '表格', tone: 'success' },
  slide: { label: '演示', tone: 'warning' },
  pdf: { label: 'PDF', tone: 'pink' },
  mind: { label: '脑图', tone: 'purple' },
}

export const STORAGE = { used: 8.2, total: 20 }
