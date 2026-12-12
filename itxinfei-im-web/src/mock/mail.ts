/**
 * 邮箱事实源：收件箱 / 星标 / 已发送 / 草稿。
 * 每封邮件自带完整正文，切换列表时阅读区必须跟着换（原型里的老问题）。
 */
export interface Attachment {
  name: string
  size: string
}

export interface MailItem {
  id: string
  from: string
  email: string
  to: string
  subject: string
  summary: string
  body: string[]
  time: string
  unread: boolean
  starred: boolean
  folder: 'inbox' | 'sent' | 'draft' | 'trash'
  attachments: Attachment[]
  /** 抄送/收件人列表，阅读区展示 */
  ccs: string[]
}

export const MAILS: MailItem[] = [
  {
    id: 'm1',
    from: '张三',
    email: 'zhangsan@xinfei.com',
    to: '产品设计部全员',
    subject: '【评审通知】XinFei IM v3.2 需求评审 · 今天 16:00',
    summary: '需求文档已更新到 v3.2，新增了三个核心场景的交互细节，评审会今天下午 4 点…',
    body: [
      '各位好，',
      'XinFei IM 需求文档已更新到 v3.2，本次新增了三个核心场景：消息撤回、群公告置顶、多端已读同步。相关章节在文档第 7、9、12 章。',
      '评审会安排在今天 16:00，会议室 3F-A，预计 60 分钟。请大家提前阅读文档，会上重点确认：',
      '1. 撤回时限是 2 分钟还是 5 分钟；\n2. 群公告是否支持定时发布；\n3. 已读同步在多端弱网下的降级策略。',
      '有异议请在会前直接回复本邮件。',
      '—— 张三 / 产品经理',
    ],
    time: '今天 09:12',
    unread: true,
    starred: true,
    folder: 'inbox',
    attachments: [
      { name: 'XinFei IM 需求文档 v3.2.pdf', size: '2.3 MB' },
      { name: '评审议程.docx', size: '46 KB' },
    ],
    ccs: ['李四', '王五', '徐静'],
  },
  {
    id: 'm2',
    from: '何敏',
    email: 'hemin@xinfei.com',
    to: '技术研发部',
    subject: '技术方案评审结论：消息通道改用 WebSocket + Redis Pub/Sub',
    summary: '一期沿用 Spring WebSocket，二期切 Redis Pub/Sub 做多实例广播，RabbitMQ 暂不引入…',
    body: [
      '技术方案评审已完成，结论如下：',
      '一期继续使用 Spring WebSocket 单实例推送，保证功能闭环；二期引入 Redis Pub/Sub 做多实例广播。RabbitMQ 暂不引入，避免部署链路复杂化。',
      '客户端心跳 30s，断线重连指数退避，首次重连 1s，上限 30s。消息延迟目标 ≤300ms（P95）。',
      '请王五在周五前给出前端重连与离线消息补偿的实现说明。',
      '—— 何敏 / 架构师',
    ],
    time: '昨天 18:26',
    unread: true,
    starred: false,
    folder: 'inbox',
    attachments: [{ name: '技术方案评审纪要.md', size: '18 KB' }],
    ccs: ['王五', '钱七', '高翔'],
  },
  {
    id: 'm3',
    from: '周九',
    email: 'zhoujiu@xinfei.com',
    to: '全体员工',
    subject: '关于 11 月团建与调休安排的通知',
    summary: '11 月 28 日（周五）下午团建，当天下午不安排会议；调休申请请在本周内提交…',
    body: [
      '各位同事：',
      '11 月 28 日（周五）下午安排团建活动，地点为东湖绿道，13:30 统一从公司出发。当天下午不安排任何会议。',
      '需要调休的同学请在本周内通过审批中心提交申请，审批通过后由 HR 统一登记。',
      '—— 周九 / HRBP',
    ],
    time: '11/20 15:40',
    unread: false,
    starred: false,
    folder: 'inbox',
    attachments: [],
    ccs: [],
  },
  {
    id: 'm4',
    from: '邓艾',
    email: 'denga@xinfei.com',
    to: '张三',
    subject: '11 月差旅费报销已打款',
    summary: '你提交的 ¥1,280.00 差旅费已完成审批并打款，预计 1 个工作日内到账…',
    body: [
      '张三你好，',
      '你提交的差旅费报销（¥1,280.00，关联项目 XinFei IM · 客户拜访）已完成审批并打款，预计 1 个工作日内到账。',
      '如未收到，请携带银行卡信息联系财务。',
      '—— 邓艾 / 财务经理',
    ],
    time: '11/20 10:15',
    unread: false,
    starred: true,
    folder: 'inbox',
    attachments: [{ name: '打款凭证.pdf', size: '312 KB' }],
    ccs: [],
  },
  {
    id: 'm5',
    from: '刘梅',
    email: 'liumei@xinfei.com',
    to: '产品设计部',
    subject: '用户调研纪要（10 位受访者）已上传云文档',
    summary: '10 位受访者中 7 位认为"消息已读状态"最重要，3 位希望支持消息定时发送…',
    body: [
      '调研已完成，共 10 位受访者（企业 IM 重度用户 6 位、轻度 4 位）。',
      '关键结论：7 位把「消息已读状态」列为最重要能力；3 位希望支持「消息定时发送」；群公告的触达率明显低于 DING。',
      '完整纪要与原始录音已上传到云文档「产品设计部」空间。',
      '—— 刘梅 / 用户研究员',
    ],
    time: '11/19 17:35',
    unread: false,
    starred: false,
    folder: 'inbox',
    attachments: [{ name: '调研纪要.pdf', size: '1.1 MB' }],
    ccs: ['张三', '李四'],
  },
  {
    id: 'm6',
    from: '我',
    email: 'zhangsan@xinfei.com',
    to: '何敏',
    subject: 'Re: 技术方案评审结论',
    summary: '收到，前端重连说明我周五前给到，另外想确认弱网下已读补偿的边界…',
    body: [
      '何敏你好，',
      '结论收到。前端重连与离线消息补偿的实现说明我周五前给到。',
      '另想确认一点：弱网下已读补偿是否需要保证「最终一致」即可，还是要求 5 秒内可见？这会影响我们是否需要本地队列。',
      '—— 张三',
    ],
    time: '昨天 19:02',
    unread: false,
    starred: false,
    folder: 'sent',
    attachments: [],
    ccs: [],
  },
  {
    id: 'm7',
    from: '我',
    email: 'zhangsan@xinfei.com',
    to: '',
    subject: '（草稿）Q4 OKR 个人版',
    summary: 'O1：完成 XinFei IM 桌面端核心链路；KR1：消息、会话、通讯录可用…',
    body: ['O1：完成 XinFei IM 桌面端核心链路', 'KR1：消息发送/接收/撤回全链路可用', 'KR2：会话列表与未读口径一致'],
    time: '11/18 21:10',
    unread: false,
    starred: false,
    folder: 'draft',
    attachments: [],
    ccs: [],
  },
]
