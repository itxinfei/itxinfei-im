/** 后端统一返回结构，与若依 / ruoyi 保持一致 */
export interface ApiResult<T> {
  code: number
  msg: string
  data: T
}

/** 分页返回：列表接口统一用这个 */
export interface PageResult<T> {
  rows: T[]
  total: number
}

/** 分页查询参数 */
export interface PageQuery {
  pageNum?: number
  pageSize?: number
  orderByColumn?: string
  isAsc?: 'asc' | 'desc'
}

/** 一条消息（消息审计） */
export interface MessageRow {
  id: string
  text: string
  from: string
  conv: string
  type: 'text' | 'image' | 'file' | 'voice' | 'recalled'
  at: string
  status: 'normal' | 'risk' | 'recalled'
  size: string
  ip: string
  client: string
}

/** 登录结果 */
export interface LoginResult {
  token: string
  expiresIn: number
}
