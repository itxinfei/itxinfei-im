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

/** 系统配置：七大块，与 10 文档 AD-SC-001~007 一一对应 */
export interface SystemConfigData {
  security: {
    /** 密码复杂度 1=简单 2=中等 3=复杂 */
    passwordLevel: number
    /** 登录失败锁定阈值（次） */
    loginFailLimit: number
    /** 会话有效期（分钟） */
    sessionMinutes: number
    /** 是否强制二次验证 */
    require2fa: boolean
    /** 后台页面是否显示水印 */
    watermark: boolean
  }
  file: {
    maxMb: number
    formats: string[]
    keepDays: number
    quotaGb: number
  }
  message: {
    maxLength: number
    recallMinutes: number
    imageMb: number
  }
  group: {
    maxMembers: number
    createPolicy: 'all' | 'admin'
    allowAnnouncement: boolean
    allowExternal: boolean
  }
  features: {
    secretChat: boolean
    readReceipt: boolean
    cloud: boolean
    mail: boolean
    ai: boolean
    video: boolean
  }
  ai: {
    enabled: boolean
    baseUrl: string
    model: string
    apiKey: string
    temperature: number
  }
  notice: {
    title: string
    content: string
    scope: 'all' | 'admin' | 'dept'
    active: boolean
    publishAt: string
  }
  meta: {
    updatedBy: string
    updatedAt: string
    version: string
  }
}

export interface ConfigSaveResult {
  /** 已提交到后端的配置项（中文名） */
  saved: string[]
  /** 后端暂无接口、本次未提交的配置项（中文名） */
  skipped: string[]
}

/** 真实模式的缺省基线：不含任何演示内容（公告、修改人、密钥一律留空），演示值只放在 api/mock.ts */
export const DEFAULT_SYSTEM_CONFIG: SystemConfigData = {
  security: { passwordLevel: 3, loginFailLimit: 5, sessionMinutes: 720, require2fa: false, watermark: true },
  file: { maxMb: 100, formats: ['pdf', 'png', 'jpg', 'docx', 'xlsx', 'zip'], keepDays: 90, quotaGb: 200 },
  message: { maxLength: 5000, recallMinutes: 2, imageMb: 10 },
  group: { maxMembers: 500, createPolicy: 'all', allowAnnouncement: true, allowExternal: false },
  features: { secretChat: true, readReceipt: true, cloud: true, mail: true, ai: true, video: false },
  ai: {
    enabled: true,
    baseUrl: 'http://ai.internal:8000/v1',
    model: 'qwen2.5-72b-instruct',
    apiKey: '',
    temperature: 0.7,
  },
  notice: {
    title: '',
    content: '',
    scope: 'all',
    active: false,
    publishAt: '',
  },
  meta: { updatedBy: '', updatedAt: '', version: 'v2.7' },
}
