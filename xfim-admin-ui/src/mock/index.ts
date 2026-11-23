/** 演示数据：仅用于前端 UI 验收。接后端时按同名结构替换即可（字段对齐若依 /im/* 返回体）。 */

export const overview = {
  greeting: '下午好，心飞',
  kpis: [
    { title: '当前在线用户', value: '1,286', delta: '12.4%', note: '较昨日同时段', icon: 'users', tone: 'brand' },
    { title: '今日消息量', value: '86,412', delta: '8.1%', note: '较昨日', icon: 'chat', tone: 'violet' },
    { title: '待确认 DING', value: '37', delta: '3 条超时', note: '需人工介入', icon: 'bell', tone: 'warn', trend: 'down' },
    { title: '活跃会话数', value: '2,045', delta: '5.6%', note: '较昨日', icon: 'layers', tone: 'success' },
  ],
  trend: {
    labels: ['11-16', '11-17', '11-18', '11-19', '11-20', '11-21', '11-22'],
    series: [
      { name: '消息量', color: '#1b7dff', values: [62180, 65840, 71450, 69320, 78900, 82410, 86412] },
      { name: '活跃用户', color: '#7e5bff', values: [7420, 7680, 8130, 8010, 8920, 9240, 9686] },
    ],
  },
  /** 按时间范围切换的趋势数据，均为日均口径 */
  trendByRange: {
    '近 7 天': {
      labels: ['11-16', '11-17', '11-18', '11-19', '11-20', '11-21', '11-22'],
      series: [
        { name: '消息量', color: '#1b7dff', values: [62180, 65840, 71450, 69320, 78900, 82410, 86412] },
        { name: '活跃用户', color: '#7e5bff', values: [7420, 7680, 8130, 8010, 8920, 9240, 9686] },
      ],
    },
    '近 30 天': {
      labels: ['10-24', '10-27', '10-30', '11-02', '11-05', '11-08', '11-11', '11-14', '11-17', '11-20', '11-22'],
      series: [
        { name: '消息量', color: '#1b7dff', values: [52400, 51900, 54600, 58200, 60100, 58800, 63400, 67200, 70150, 77900, 86412] },
        { name: '活跃用户', color: '#7e5bff', values: [6310, 6280, 6540, 6890, 7020, 6980, 7410, 7860, 8110, 8900, 9686] },
      ],
    },
    '本季度': {
      labels: ['9 月上旬', '9 月中旬', '9 月下旬', '10 月上旬', '10 月中旬', '10 月下旬', '11 月上旬', '11 月中旬', '11 月下旬'],
      series: [
        { name: '消息量', color: '#1b7dff', values: [38600, 40200, 41800, 45300, 48900, 52400, 63200, 74800, 91200] },
        { name: '活跃用户', color: '#7e5bff', values: [4820, 5010, 5140, 5460, 5880, 6310, 7260, 8420, 9880] },
      ],
    },
  },
  convTypes: [
    { label: '单聊会话', value: 1286, color: '#1b7dff' },
    { label: '群聊会话', value: 542, color: '#7e5bff' },
    { label: '外部群', value: 138, color: '#14c0d8' },
    { label: '机器人会话', value: 79, color: '#ff8800' },
  ],
  dings: [
    { id: 'D2401', title: '生产库主从延迟告警', from: '运维值班号', to: '张启明、李雯', status: 'timeout', time: '14:02', level: 'P0' },
    { id: 'D2402', title: '合同审批超 24h 未处理', from: '审批中心', to: '法务组 3 人', status: 'pending', time: '13:26', level: 'P1' },
    { id: 'D2403', title: '集团周会材料待补充', from: '周会秘书', to: '产品中心 8 人', status: 'confirmed', time: '11:48', level: 'P2' },
    { id: 'D2404', title: '客户投诉需 30 分钟内响应', from: '客服中台', to: '华东区 5 人', status: 'confirmed', time: '10:15', level: 'P1' },
    { id: 'D2405', title: '离职交接清单确认', from: 'HRBP 王琳', to: '陈亦然', status: 'pending', time: '09:33', level: 'P2' },
  ],
  health: [
    { label: '消息网关', value: 99, text: '99.98%', tone: 'success' },
    { label: '文件服务', value: 96, text: '96.4% 容量', tone: 'success' },
    { label: 'AI 助手', value: 78, text: '78.2% 配额', tone: 'warn' },
    { label: 'Webhook 回调', value: 61, text: '61.7% 成功率', tone: 'danger' },
  ],
  online: [
    { name: '张启明', dept: '技术中心 / 架构组', ip: '10.20.3.77', client: 'macOS · Web', at: '14:02:11' },
    { name: '李雯', dept: '产品中心 / 协作组', ip: '10.20.8.12', client: 'iOS · App', at: '13:58:40' },
    { name: '王琳', dept: '人力中心 / HRBP', ip: '10.20.5.203', client: 'Windows · 桌面端', at: '13:41:26' },
    { name: '陈亦然', dept: '技术中心 / 前端组', ip: '10.20.3.91', client: 'Android · App', at: '13:20:05' },
  ],
}

/** DING 列表：触达链路与确认进度是这一页的核心信息 */
export const dings = [
  { id: 'D2401', title: '生产库主从延迟告警', from: '运维值班号', to: '张启明、李雯', receivers: 2, level: 'P0', channel: '电话 + 短信', status: 'timeout', sentAt: '今日 14:02', confirmed: 1, escalate: '5 分钟未确认 → 值班主管' },
  { id: 'D2402', title: '合同审批超 24h 未处理', from: '审批中心', to: '法务组 3 人', receivers: 3, level: 'P1', channel: '应用内', status: 'pending', sentAt: '今日 13:26', confirmed: 0, escalate: '30 分钟未确认 → 部门负责人' },
  { id: 'D2403', title: '集团周会材料待补充', from: '周会秘书', to: '产品中心 8 人', receivers: 8, level: 'P2', channel: '应用内', status: 'confirmed', sentAt: '今日 11:48', confirmed: 8, escalate: '无需升级' },
  { id: 'D2404', title: '客户投诉需 30 分钟内响应', from: '客服中台', to: '华东区 5 人', receivers: 5, level: 'P1', channel: '短信', status: 'pending', sentAt: '今日 10:15', confirmed: 0, escalate: '30 分钟未确认 → 区域经理' },
  { id: 'D2405', title: '离职交接清单确认', from: 'HRBP 王琳', to: '陈亦然', receivers: 1, level: 'P2', channel: '应用内', status: 'pending', sentAt: '今日 09:33', confirmed: 0, escalate: '无需升级' },
  { id: 'D2406', title: '支付网关证书 7 天到期', from: '运维值班号', to: '技术中心 6 人', receivers: 6, level: 'P1', channel: '应用内', status: 'confirmed', sentAt: '今日 08:56', confirmed: 6, escalate: '2 小时未确认 → 技术负责人' },
  { id: 'D2407', title: '大促库存同步失败', from: '供应链中台', to: '仓储组 4 人', receivers: 4, level: 'P0', channel: '电话', status: 'timeout', sentAt: '今日 08:12', confirmed: 2, escalate: '5 分钟未确认 → 值班主管' },
  { id: 'D2408', title: '新版本灰度发布评审', from: '研发效能', to: '架构组 5 人', receivers: 5, level: 'P2', channel: '应用内', status: 'confirmed', sentAt: '昨日 19:20', confirmed: 5, escalate: '无需升级' },
  { id: 'D2409', title: '财务月结数据异常', from: '财务中心', to: '结算组 3 人', receivers: 3, level: 'P1', channel: '短信', status: 'confirmed', sentAt: '昨日 17:05', confirmed: 3, escalate: '1 小时未确认 → 财务总监' },
  { id: 'D2410', title: '客户拜访行程确认', from: '销售助理', to: '华南区 7 人', receivers: 7, level: 'P2', channel: '应用内', status: 'pending', sentAt: '昨日 15:40', confirmed: 4, escalate: '无需升级' },
  { id: 'D2411', title: '安全演练通知', from: '安全运营', to: '全员 268 人', receivers: 268, level: 'P1', channel: '应用内', status: 'confirmed', sentAt: '昨日 10:00', confirmed: 261, escalate: '4 小时未确认 → 部门负责人' },
  { id: 'D2412', title: '机房断电应急', from: '基础设施组', to: '值班 6 人', receivers: 6, level: 'P0', channel: '电话 + 短信', status: 'timeout', sentAt: '昨日 03:12', confirmed: 4, escalate: '5 分钟未确认 → 值班主管' },
]

export const dingStats = [
  { label: '今日发送', value: '128', note: '较昨日 +9', icon: 'bell', tone: 'brand' },
  { label: '待确认', value: '37', note: '12 条已提醒 2 次', icon: 'clock', tone: 'warn' },
  { label: '已超时', value: '3', note: 'P0 级 2 条', icon: 'alert', tone: 'danger' },
  { label: '平均响应', value: '4m12s', note: '较上周 -38s', icon: 'activity', tone: 'success' },
]

export const conversations = [
  { id: 'C10231', name: '心飞产品决策群', type: 'group', members: 18, messages: 12480, owner: '张启明', last: '2 分钟前', status: 'active' },
  { id: 'C10232', name: '华东区客户支持', type: 'group', members: 42, messages: 8931, owner: '王琳', last: '6 分钟前', status: 'active' },
  { id: 'C10233', name: '李雯', type: 'single', members: 2, messages: 1024, owner: '—', last: '12 分钟前', status: 'active' },
  { id: 'C10234', name: '供应商对接（外部）', type: 'external', members: 9, messages: 612, owner: '陈亦然', last: '28 分钟前', status: 'muted' },
  { id: 'C10235', name: '运维值班通知', type: 'group', members: 12, messages: 45210, owner: '运维值班号', last: '34 分钟前', status: 'active' },
  { id: 'C10236', name: '心飞机器人 · 日报', type: 'bot', members: 2, messages: 3310, owner: '系统', last: '1 小时前', status: 'active' },
  { id: 'C10237', name: '集团周会', type: 'group', members: 26, messages: 2874, owner: '周会秘书', last: '2 小时前', status: 'active' },
  { id: 'C10238', name: '实习生答疑', type: 'group', members: 6, messages: 941, owner: '李雯', last: '3 小时前', status: 'archived' },
  { id: 'C10239', name: '法务合规咨询', type: 'single', members: 2, messages: 388, owner: '—', last: '5 小时前', status: 'active' },
  { id: 'C10240', name: '前端技术交流', type: 'group', members: 31, messages: 15672, owner: '陈亦然', last: '昨天 18:04', status: 'active' },
]

export interface DeptNode {
  id: string
  name: string
  head: string
  staff: number
  children?: DeptNode[]
}

/** 组织架构：全站唯一的部门名单，用户管理页的树也从这里取 */
export const deptTree: DeptNode[] = [
  {
    id: 'D1',
    name: '心飞科技',
    head: '张启明',
    staff: 1286,
    children: [
      {
        id: 'D11',
        name: '技术中心',
        head: '徐立',
        staff: 436,
        children: [
          { id: 'D111', name: '架构组', head: '张启明', staff: 36 },
          { id: 'D112', name: 'IM 平台组', head: '孙皓', staff: 188 },
          { id: 'D113', name: '移动端组', head: '李雯', staff: 92 },
          { id: 'D114', name: '质量与运维', head: '何雨', staff: 120 },
        ],
      },
      {
        id: 'D12',
        name: '产品与设计',
        head: '赵敏',
        staff: 126,
        children: [
          { id: 'D121', name: '产品组', head: '赵敏', staff: 48 },
          { id: 'D122', name: '设计组', head: '陈曦', staff: 32 },
          { id: 'D123', name: '用研组', head: '周扬', staff: 18 },
        ],
      },
      {
        id: 'D13',
        name: '运营中心',
        head: '王琳',
        staff: 352,
        children: [
          { id: 'D131', name: '门店运营 · 华东', head: '何雨', staff: 260 },
          { id: 'D132', name: '客户服务 · 一线', head: '郭启', staff: 62 },
          { id: 'D133', name: '内容运营', head: '林深', staff: 30 },
        ],
      },
      {
        id: 'D14',
        name: '交付中心',
        head: '郭启',
        staff: 218,
        children: [
          { id: 'D141', name: '实施组', head: '孙皓', staff: 96 },
          { id: 'D142', name: '培训组', head: '周扬', staff: 24 },
        ],
      },
      {
        id: 'D15',
        name: '职能中心',
        head: '周扬',
        staff: 154,
        children: [
          { id: 'D151', name: '人力行政', head: '王琳', staff: 52 },
          { id: 'D152', name: '财务', head: '陈曦', staff: 26 },
          { id: 'D153', name: '法务合规', head: '林深', staff: 18 },
        ],
      },
    ],
  },
]

/** 按部门 id 取「中心 / 组」路径；用户记录里的 dept 一律由它生成，别再手写部门名 */
export function deptPath(id: string): string {
  const walk = (nodes: DeptNode[], trail: string[]): string[] | null => {
    for (const n of nodes) {
      const t = [...trail, n.name]
      if (n.id === id) return t
      const hit = n.children ? walk(n.children, t) : null
      if (hit) return hit
    }
    return null
  }
  const path = walk(deptTree, [])
  return path ? path.slice(1).join(' / ') || path[0] : ''
}

export const users = [
  { id: 'U0001', name: '张启明', dept: deptPath('D111'), role: '超级管理员', phone: '138****2201', status: 'active', joined: '2024-03-11' },
  { id: 'U0002', name: '李雯', dept: deptPath('D121'), role: '产品经理', phone: '139****3442', status: 'active', joined: '2024-05-20' },
  { id: 'U0003', name: '王琳', dept: deptPath('D151'), role: '人事专员', phone: '137****1180', status: 'active', joined: '2024-08-02' },
  { id: 'U0004', name: '陈亦然', dept: deptPath('D112'), role: '研发工程师', phone: '136****5527', status: 'active', joined: '2024-09-14' },
  { id: 'U0005', name: '赵敏', dept: deptPath('D121'), role: '运营专员', phone: '135****9033', status: 'disabled', joined: '2025-01-06' },
  { id: 'U0006', name: '孙皓', dept: deptPath('D112'), role: '研发工程师', phone: '134****7712', status: 'active', joined: '2025-02-18' },
  { id: 'U0007', name: '周瑾', dept: deptPath('D152'), role: '财务主管', phone: '133****4408', status: 'active', joined: '2025-04-21' },
  { id: 'U0008', name: '林深', dept: deptPath('D153'), role: '外部联系人', phone: '—', status: 'pending', joined: '2026-10-30' },
  { id: 'U0009', name: '何雨', dept: deptPath('D131'), role: '客服组长', phone: '132****6621', status: 'active', joined: '2025-06-09' },
  { id: 'U0010', name: '郭启', dept: deptPath('D114'), role: '测试工程师', phone: '131****8820', status: 'active', joined: '2025-07-15' },
]

/** 消息审计：status = normal | risk | recalled */
export const messages = [
  { id: 'MSG-8842013', text: '华东区 Q4 目标已同步到周报，请各组本周五前确认。', from: '张启明', conv: '华东区客户支持', type: 'text', at: '2026-11-22 15:02:11', status: 'normal', size: '112 B', ip: '10.20.1.41', client: 'macOS · Chrome 131' },
  { id: 'MSG-8842008', text: '[图片] 现场施工进度-11-22.jpg', from: '李雯', conv: '心飞产品决策群', type: 'image', at: '2026-11-22 14:48:33', status: 'normal', size: '1.8 MB', ip: '10.20.8.12', client: 'iOS · 心飞 App' },
  { id: 'MSG-8841996', text: '合同终稿 V3 已上传，麻烦法务复核第 7 条违约条款。', from: '王琳', conv: '法务合规咨询', type: 'file', at: '2026-11-22 14:21:05', status: 'normal', size: '2.4 MB', ip: '10.20.6.30', client: 'Windows 11 · 桌面端' },
  { id: 'MSG-8841982', text: '客户反馈工单 #20261122-018，涉及身份证号 3201********0031，已自动打码。', from: '何雨', conv: '华东区客户支持', type: 'text', at: '2026-11-22 13:57:44', status: 'risk', size: '246 B', ip: '10.20.3.77', client: 'macOS · Chrome 131' },
  { id: 'MSG-8841970', text: '[语音] 47″ 关于排班调整的说明', from: '孙皓', conv: '运维值班通知', type: 'voice', at: '2026-11-22 13:30:12', status: 'normal', size: '312 KB', ip: '10.20.5.9', client: 'Android · 心飞 App' },
  { id: 'MSG-8841955', text: '该消息已撤回', from: '周瑾', conv: '集团周会', type: 'recalled', at: '2026-11-22 12:44:09', status: 'recalled', size: '—', ip: '10.20.7.22', client: 'Windows 11 · 桌面端' },
  { id: 'MSG-8841941', text: '本周排班表见附件，晚班统一调整到 22:00 下班。', from: '何雨', conv: '实习生答疑', type: 'file', at: '2026-11-22 11:26:51', status: 'normal', size: '684 KB', ip: '10.20.3.77', client: 'iOS · 心飞 App' },
  { id: 'MSG-8841928', text: '先把款转到这张私人卡上，回头补合同。', from: '林深', conv: '供应商对接（外部）', type: 'text', at: '2026-11-22 10:58:20', status: 'risk', size: '88 B', ip: '183.12.44.9', client: 'Web · 外部链接' },
  { id: 'MSG-8841912', text: '[文件] 2026Q4 预算表.xlsx', from: '赵敏', conv: '集团周会', type: 'file', at: '2026-11-22 10:12:07', status: 'normal', size: '2.4 MB', ip: '10.20.4.18', client: 'macOS · Chrome 131' },
  { id: 'MSG-8841890', text: '明早 9:30 全员同步会，地点 A301，请提前 5 分钟到场。', from: '张启明', conv: '心飞产品决策群', type: 'text', at: '2026-11-22 09:34:40', status: 'normal', size: '128 B', ip: '10.20.1.41', client: 'macOS · Chrome 131' },
  { id: 'MSG-8841866', text: '客户合同用印申请已提交，等法务回签。', from: '王琳', conv: '法务合规咨询', type: 'text', at: '2026-11-21 18:02:33', status: 'normal', size: '96 B', ip: '10.20.6.30', client: 'Windows 11 · 桌面端' },
  { id: 'MSG-8841840', text: '[图片] 门店陈列整改前后对比.png', from: '何雨', conv: '实习生答疑', type: 'image', at: '2026-11-21 17:15:48', status: 'normal', size: '920 KB', ip: '10.20.3.77', client: 'iOS · 心飞 App' },
]

export const msgStats = [
  { label: '今日消息', value: '12.4k', note: '较昨日 +6%', icon: 'chat', tone: 'brand' },
  { label: '命中风险', value: '6', note: '2 条待复核', icon: 'alert', tone: 'danger' },
  { label: '撤回记录', value: '12', note: '近 24 小时', icon: 'refresh', tone: 'warn' },
  { label: '审计留存', value: '180 天', note: '合规基线', icon: 'shield', tone: 'success' },
]

/** 群组：type = all | dept | project | external */
export const groups = [
  { id: 'G1001', name: '心飞科技 · 全员群', owner: '张启明', members: 268, type: 'all', announcements: 6, policy: '未禁言', bots: 2, createdAt: '2023-06-12', desc: '公司全员通知、制度发布与月度同步会资料归档。' },
  { id: 'G1002', name: '技术中心 · 架构组', owner: '张启明', members: 24, type: 'dept', announcements: 3, policy: '未禁言', bots: 1, createdAt: '2023-08-30', desc: '架构评审、技术方案沉淀与线上问题复盘。' },
  { id: 'G1003', name: '项目 Alpha 攻坚群', owner: '李雯', members: 46, type: 'project', announcements: 2, policy: '全员禁言', bots: 3, createdAt: '2024-02-18', desc: 'Alpha 项目交付攻坚，日报与风险同步。' },
  { id: 'G1004', name: '华东区 · 销售一部', owner: '何雨', members: 31, type: 'dept', announcements: 1, policy: '未禁言', bots: 0, createdAt: '2023-11-05', desc: '区域目标、客户跟进与合同进展同步。' },
  { id: 'G1005', name: '外部 · 供应商协作', owner: '林深', members: 12, type: 'external', announcements: 0, policy: '仅管理员发言', bots: 0, createdAt: '2025-04-22', desc: '与外部供应商的对接群，含 4 位外部联系人。' },
  { id: 'G1006', name: '法务支持群', owner: '王琳', members: 18, type: 'dept', announcements: 2, policy: '未禁言', bots: 1, createdAt: '2023-09-14', desc: '合同审核、用印申请与合规咨询。' },
  { id: 'G1007', name: '财务月结协作群', owner: '周瑾', members: 15, type: 'dept', announcements: 4, policy: '未禁言', bots: 1, createdAt: '2023-10-08', desc: '月结数据核对、异常单据处理。' },
  { id: 'G1008', name: '交付中心 · 排班群', owner: '孙皓', members: 38, type: 'dept', announcements: 1, policy: '未禁言', bots: 0, createdAt: '2024-05-27', desc: '排班表发布、临时调班与值班交接。' },
  { id: 'G1009', name: '门店运营 · 华东', owner: '何雨', members: 52, type: 'project', announcements: 3, policy: '未禁言', bots: 2, createdAt: '2024-01-16', desc: '门店巡检、陈列整改与活动执行。' },
  { id: 'G1010', name: '预算评审组', owner: '赵敏', members: 11, type: 'project', announcements: 2, policy: '仅管理员发言', bots: 0, createdAt: '2025-08-11', desc: '2026 年度预算评审与部门口径对齐。' },
  { id: 'G1011', name: '客户服务 · 一线', owner: '何雨', members: 64, type: 'dept', announcements: 5, policy: '未禁言', bots: 3, createdAt: '2023-07-03', desc: '工单流转、客户投诉响应与话术更新。' },
  { id: 'G1012', name: '测试验收群', owner: '郭启', members: 22, type: 'project', announcements: 1, policy: '未禁言', bots: 2, createdAt: '2024-11-19', desc: '版本验收、缺陷回归与发布确认。' },
]

export const groupStats = [
  { label: '群总数', value: '326', note: '较上月 +18', icon: 'users', tone: 'brand' },
  { label: '7 日活跃', value: '218', note: '占比 66.9%', icon: 'chat', tone: 'success' },
  { label: '公告待读', value: '1,284', note: '3 条超 24h', icon: 'bell', tone: 'warn' },
  { label: '禁言中', value: '7', note: '全员禁言 2 个', icon: 'lock', tone: 'danger' },
]

/** 群公告：抽屉里展示最近 3 条 */
export const announcements: Record<string, { title: string; by: string; at: string; read: number; total: number }[]> = {
  G1001: [
    { title: '2026 年 Q4 全员目标与考核口径', by: '张启明', at: '11-20 09:12', read: 231, total: 268 },
    { title: '办公区网络改造通知（本周六 22:00）', by: '孙皓', at: '11-18 16:40', read: 264, total: 268 },
    { title: '新版报销流程上线说明', by: '周瑾', at: '11-15 10:05', read: 258, total: 268 },
  ],
  G1003: [
    { title: 'Alpha 里程碑 M3 延期至 11-28', by: '李雯', at: '11-21 18:30', read: 41, total: 46 },
    { title: '本周联调窗口与回归排期', by: '陈亦然', at: '11-19 14:20', read: 44, total: 46 },
    { title: '线上问题复盘会（周五 16:00）', by: '张启明', at: '11-17 11:00', read: 46, total: 46 },
  ],
  G1011: [
    { title: '客户投诉响应时效调整为 30 分钟', by: '何雨', at: '11-22 08:45', read: 52, total: 64 },
    { title: '双十一话术库更新 v3', by: '何雨', at: '11-19 20:10', read: 61, total: 64 },
    { title: '工单系统升级期间临时操作指引', by: '郭启', at: '11-16 09:30', read: 64, total: 64 },
  ],
}

/** 云盘文件：type = doc | img | video | zip | other；status = normal | deleted | expired */
export const files = [
  { id: 'F-20261122-018', name: '2026Q4 预算表.xlsx', where: '群 · 心飞科技 · 全员群', by: '赵敏', size: '2.4 MB', type: 'doc', at: '2026-11-22 10:12', status: 'normal', path: '/groups/G1001/files/', md5: '9c2f41ab74e5c8d3' },
  { id: 'F-20261122-012', name: '现场施工进度-11-22.jpg', where: '群 · 项目 Alpha 攻坚群', by: '李雯', size: '1.8 MB', type: 'img', at: '2026-11-22 09:48', status: 'normal', path: '/groups/G1003/files/', md5: '4ab09ee21c7d6f15' },
  { id: 'F-20261121-064', name: '合同终稿 V3.docx', where: '群 · 法务支持群', by: '王琳', size: '860 KB', type: 'doc', at: '2026-11-21 18:02', status: 'normal', path: '/groups/G1006/files/', md5: 'a71c3f0e9b42d6c8' },
  { id: 'F-20261121-051', name: '产品演示视频-11月.mp4', where: '个人空间', by: '李雯', size: '128 MB', type: 'video', at: '2026-11-21 16:20', status: 'normal', path: '/user/U0002/files/', md5: 'ee91b0d43a7c22f6' },
  { id: 'F-20261121-040', name: '门店排班表-1122.xlsx', where: '群 · 华东区 · 销售一部', by: '何雨', size: '684 KB', type: 'doc', at: '2026-11-21 11:26', status: 'normal', path: '/groups/G1004/files/', md5: '3d0e7a1c5948bb20' },
  { id: 'F-20261120-092', name: '供应商资质材料.zip', where: '群 · 外部 · 供应商协作', by: '林深', size: '42 MB', type: 'zip', at: '2026-11-20 15:44', status: 'normal', path: '/groups/G1005/files/', md5: '71b8c9e02fa4d635' },
  { id: 'F-20261120-071', name: '品牌视觉规范 v2.pdf', where: '个人空间', by: '赵敏', size: '12 MB', type: 'doc', at: '2026-11-20 11:08', status: 'normal', path: '/user/U0005/files/', md5: 'c58a10f7d3b9ee24' },
  { id: 'F-20261119-088', name: '客户回访录音-华东.zip', where: '群 · 华东区 · 销售一部', by: '何雨', size: '318 MB', type: 'zip', at: '2026-11-19 20:31', status: 'normal', path: '/groups/G1004/files/', md5: '2fa7d61b0c48e395' },
  { id: 'F-20261119-045', name: '架构评审纪要.md', where: '群 · 技术中心 · 架构组', by: '张启明', size: '24 KB', type: 'doc', at: '2026-11-19 14:05', status: 'normal', path: '/groups/G1002/files/', md5: '0b93ce814a2f776d' },
  { id: 'F-20261118-036', name: '门店巡检照片集.zip', where: '群 · 华东区 · 销售一部', by: '何雨', size: '96 MB', type: 'zip', at: '2026-11-18 17:52', status: 'normal', path: '/groups/G1004/files/', md5: 'd6e20c37f81b4a90' },
  { id: 'F-20261015-002', name: '旧版客户端安装包.exe', where: '群 · 心飞科技 · 全员群', by: '孙皓', size: '88 MB', type: 'other', at: '2026-10-15 09:12', status: 'expired', path: '/groups/G1001/files/', md5: '5ba8d07e1c93f264' },
  { id: 'F-20260930-001', name: '撤下的活动海报.png', where: '个人空间', by: '赵敏', size: '4.2 MB', type: 'img', at: '2026-09-30 16:40', status: 'deleted', path: '/user/U0005/files/', md5: '8ef4b2a0d71c5e63' },
]

export const fileStats = [
  { label: '存储用量', value: '1.5 TB', note: '占配额 62%', icon: 'layers', tone: 'brand' },
  { label: '文件总数', value: '18.6 万', note: '本月 +2.1 万', icon: 'file', tone: 'success' },
  { label: '今日上传', value: '1,284', note: '较昨日 +8%', icon: 'upload', tone: 'warn' },
  { label: '即将过期', value: '24', note: '90 天未访问', icon: 'clock', tone: 'danger' },
]

/** 通知邮件：trigger = meeting | approval | ding | weekly | alert；status = delivered | read | failed */
export const mails = [
  {
    id: 'M-20261122-040',
    subject: '【会议邀请】11-24 门店运营周会',
    to: '门店运营 · 华东 12 人',
    from: '心飞 IM 系统',
    trigger: 'meeting',
    status: 'delivered',
    at: '2026-11-22 10:40',
    size: '22 KB',
    attach: '会议议程.docx',
    read: 4,
    total: 12,
    body: '各位好，11 月 24 日 14:00 于 3F 会议室召开门店运营周会，议题：Q4 门店巡检结果复盘、12 月排班方案确认。请准时参加，如需调整请直接回复本邮件。',
  },
  {
    id: 'M-20261122-038',
    subject: '【审批提醒】你的报销单已通过',
    to: '赵敏',
    from: '审批中心',
    trigger: 'approval',
    status: 'read',
    at: '2026-11-22 09:52',
    size: '16 KB',
    attach: '',
    read: 1,
    total: 1,
    body: '你提交的报销单（金额 ¥1,284.00，门店巡检差旅）已于 11-22 09:51 审批通过，款项将在 3 个工作日内打至工资卡，无需重复提交。',
  },
  {
    id: 'M-20261122-031',
    subject: '【DING 抄送】P0 告警：支付网关超时',
    to: '运维值班 · 9 人',
    from: '告警中心',
    trigger: 'ding',
    status: 'delivered',
    at: '2026-11-22 08:14',
    size: '24 KB',
    attach: '',
    read: 6,
    total: 9,
    body: 'P0 告警：支付网关 08:10 起 P99 超时由 320ms 上升至 2.3s，已自动扩容 2 个实例。值班同学请在 15 分钟内响应，并在告警群同步处置进展。',
  },
  {
    id: 'M-20261121-097',
    subject: '【周报】技术中心 2026 W47',
    to: '技术中心 8 人',
    from: '张启明',
    trigger: 'weekly',
    status: 'read',
    at: '2026-11-21 19:30',
    size: '86 KB',
    attach: '周报-W47.pdf',
    read: 8,
    total: 8,
    body: '本周合并 PR 32 个、发布 2 个版本。重点：消息审计索引重建完成，DING 触达成功率 99.2%。下周重点：IM 网关灰度、群公告已读回执统计上线。',
  },
  {
    id: 'M-20261121-085',
    subject: '【告警】对象存储写入延迟升高',
    to: '运维值班 · 3 人',
    from: '告警中心',
    trigger: 'alert',
    status: 'failed',
    at: '2026-11-21 16:02',
    size: '12 KB',
    attach: '',
    read: 0,
    total: 3,
    body: '对象存储 us-east-1 写入 P99 由 40ms 升至 310ms，近 10 分钟触发重试 128 次，请检查网关限流配置与分片大小。',
  },
  {
    id: 'M-20261121-072',
    subject: '【会议邀请】合同 V3 终稿评审',
    to: '法务支持群 5 人',
    from: '王琳',
    trigger: 'meeting',
    status: 'read',
    at: '2026-11-21 14:20',
    size: '20 KB',
    attach: '合同终稿 V3.docx',
    read: 5,
    total: 5,
    body: '11-21 16:00 于 5F 小会议室召开合同评审会，议题：V3 终稿条款确认、供应商 SLA 罚则口径、违约金上限。请提前阅读附件并在会上给出结论。',
  },
  {
    id: 'M-20261121-060',
    subject: '【审批提醒】待你审批：供应商准入申请',
    to: '赵敏',
    from: '审批中心',
    trigger: 'approval',
    status: 'delivered',
    at: '2026-11-21 11:05',
    size: '18 KB',
    attach: '',
    read: 0,
    total: 1,
    body: '林深提交的供应商准入申请（外部 · 供应商协作群）待你审批，请在 24 小时内处理，超时将自动升级至上级审批人。',
  },
  {
    id: 'M-20261120-048',
    subject: '【DING 抄送】P1 告警：消息队列积压',
    to: '何雨、孙皓',
    from: '告警中心',
    trigger: 'ding',
    status: 'read',
    at: '2026-11-20 20:41',
    size: '22 KB',
    attach: '',
    read: 2,
    total: 2,
    body: 'IM 消息队列 20:30 起积压 12 万条，已提升消费并发至 64，预计 30 分钟消化完毕。若 21:10 仍未回落请回滚消费限流配置。',
  },
  {
    id: 'M-20261120-036',
    subject: '【周报】门店运营 2026 W47',
    to: '门店运营 · 华东 64 人',
    from: '何雨',
    trigger: 'weekly',
    status: 'delivered',
    at: '2026-11-20 18:00',
    size: '74 KB',
    attach: '门店排班表-1122.xlsx',
    read: 41,
    total: 64,
    body: '本周华东 64 家门店巡检完成率 100%，客诉 3 起均已闭环。12 月排班表已下发至群公告，请各店长在 11-25 前确认并回执。',
  },
  {
    id: 'M-20261119-029',
    subject: '【告警】短信通道余额不足',
    to: '运维值班、赵敏',
    from: '告警中心',
    trigger: 'alert',
    status: 'failed',
    at: '2026-11-19 21:12',
    size: '10 KB',
    attach: '',
    read: 0,
    total: 2,
    body: '短信通道余额剩余 2,180 条，按近 7 日均耗 1,400 条/日测算，预计 1.5 天后耗尽。DING 电话触达将受影响，请尽快充值。',
  },
  {
    id: 'M-20261119-021',
    subject: '【会议邀请】架构评审：IM 网关灰度方案',
    to: '技术中心 · 架构组 7 人',
    from: '张启明',
    trigger: 'meeting',
    status: 'delivered',
    at: '2026-11-19 15:30',
    size: '26 KB',
    attach: '网关灰度方案.pdf',
    read: 3,
    total: 7,
    body: '11-20 10:00 架构评审，议题：网关灰度比例与回滚阈值、DING 双通道切换策略、长连接迁移窗口。请提前在文档留评论。',
  },
  {
    id: 'M-20261118-014',
    subject: '【审批提醒】加班申请已通过',
    to: '孙皓',
    from: '审批中心',
    trigger: 'approval',
    status: 'read',
    at: '2026-11-18 19:02',
    size: '14 KB',
    attach: '',
    read: 1,
    total: 1,
    body: '你提交的 11-18 加班申请（4 小时，版本发布值守）已通过，本月累计加班 12 小时，调休额度同步至人事系统。',
  },
]

export const mailStats = [
  { label: '今日发信', value: '3,482', note: '较昨日 +12%', icon: 'mail', tone: 'brand' },
  { label: '送达率', value: '98.6%', note: '近 7 日均值', icon: 'checkCircle', tone: 'success' },
  { label: '待重试', value: '12', note: 'SMTP 限流退避', icon: 'refresh', tone: 'warn' },
  { label: '退信', value: '47', note: '较昨日 +9', icon: 'alert', tone: 'danger' },
]

export const orgStats = [
  { label: '部门总数', value: '42', note: '较上月 +3', icon: 'building', tone: 'brand' },
  { label: '在职人数', value: '1,286', note: '含试用 96 人', icon: 'users', tone: 'success' },
  { label: '本月新增', value: '18', note: '入职待办 4 项', icon: 'plus', tone: 'warn' },
  { label: '待分配', value: '7', note: '未挂部门', icon: 'alert', tone: 'danger' },
]

export const orgPosts = ['部门负责人', '技术专家', '高级工程师', '工程师', '产品经理', '设计师', '运营专员', '实施顾问', '专员']

/** 角色：scope 决定能看多少数据，perms 为已授权权限项数 */
export const roles = [
  { id: 'R001', name: '超级管理员', code: 'super_admin', members: 3, scope: 'all', perms: 40, status: 'on', builtin: true, at: '2026-11-18 14:20', by: '系统内置', note: '内置角色，拥有全部菜单与数据权限，不可编辑或删除' },
  { id: 'R002', name: '系统运维', code: 'ops_admin', members: 4, scope: 'all', perms: 34, status: 'on', builtin: false, at: '2026-11-21 09:36', by: '张启明', note: '负责在线用户、操作日志与服务健康度，不接触消息正文' },
  { id: 'R003', name: '部门管理员', code: 'dept_admin', members: 9, scope: 'dept_child', perms: 22, status: 'on', builtin: false, at: '2026-11-20 16:04', by: '张启明', note: '管理本部门及下级部门的用户、群组与 DING' },
  { id: 'R004', name: '审计员', code: 'auditor', members: 2, scope: 'read_all', perms: 12, status: 'on', builtin: false, at: '2026-11-19 11:42', by: '李雯', note: '全部数据只读，可导出审计包，不能改写任何记录' },
  { id: 'R005', name: '消息巡查', code: 'msg_auditor', members: 5, scope: 'dept', perms: 9, status: 'on', builtin: false, at: '2026-11-19 10:18', by: '王琳', note: '只看本部门消息与敏感词命中，无删除权限' },
  { id: 'R006', name: '客服主管', code: 'cs_lead', members: 6, scope: 'dept', perms: 14, status: 'on', builtin: false, at: '2026-11-17 15:22', by: '何雨', note: '处理外部群会话与客户文件，可解散本部门外部群' },
  { id: 'R007', name: '交付项目经理', code: 'delivery_pm', members: 8, scope: 'dept', perms: 11, status: 'on', builtin: false, at: '2026-11-16 09:50', by: '孙皓', note: '发起 DING、查看项目群文件，不能看其他部门数据' },
  { id: 'R008', name: '外部协作（临时）', code: 'ext_guest', members: 12, scope: 'self', perms: 4, status: 'off', builtin: false, at: '2026-11-12 18:07', by: '林深', note: '供应商与顾问用，仅本人会话，到期自动回收，当前已停用' },
  { id: 'R009', name: '新手引导', code: 'onboarding', members: 0, scope: 'self', perms: 3, status: 'off', builtin: false, at: '2026-11-08 10:30', by: '赵敏', note: '新员工入职首月使用，只保留基础查看权限' },
]

export const roleStats = [
  { label: '角色总数', value: '9', note: '含 1 个内置角色', icon: 'shield', tone: 'brand' },
  { label: '已分配账号', value: '49', note: '覆盖 9 个部门', icon: 'users', tone: 'success' },
  { label: '权限项', value: '40', note: '按 8 组划分', icon: 'key', tone: 'warn' },
  { label: '停用角色', value: '2', note: '仍有 12 人挂靠', icon: 'alert', tone: 'danger' },
]

/** 权限项按模块分组，抽屉里按角色实际授权情况逐项勾选 */
export const permGroups: { group: string; icon: string; items: string[] }[] = [
  { group: '会话与消息', icon: 'chat', items: ['查看会话列表', '查看消息正文', '导出聊天记录', '撤回他人消息', '删除会话记录'] },
  { group: '群组管理', icon: 'users', items: ['查看群列表', '解散群聊', '修改群公告', '设置发言策略', '移除群成员'] },
  { group: 'DING 管理', icon: 'bell', items: ['查看 DING 记录', '新建 DING', '撤回 DING', '导出确认记录', '修改升级策略'] },
  { group: '云盘与文件', icon: 'folder', items: ['查看文件列表', '下载文件', '删除文件', '清理过期文件', '生成分享链接'] },
  { group: '邮件服务', icon: 'mail', items: ['查看发信记录', '重发失败邮件', '配置发信通道', '修改邮件模板', '导出送达报表'] },
  { group: '用户与组织', icon: 'building', items: ['查看用户档案', '编辑用户信息', '调整所属部门', '设置部门主管', '导入导出花名册'] },
  { group: '角色与权限', icon: 'key', items: ['查看角色列表', '新建角色', '分配权限项', '停用角色', '查看授权变更记录'] },
  { group: '监控中心', icon: 'activity', items: ['查看在线用户', '强制下线', '查看操作日志', '导出操作日志', '查看服务健康度'] },
]

/** 在线会话：client = pc | mobile | web，abnormal 标记异地或新设备登录 */
export const onlineUsers = [
  { id: 'T-8f3c21', name: '张启明', dept: '技术中心', ip: '10.12.3.48', place: '杭州', client: 'pc', ver: 'PC 3.8.2', at: '2026-11-22 08:12', last: '2 分钟前', abnormal: false, why: '' },
  { id: 'T-4b1902', name: '李雯', dept: '产品与设计', ip: '10.12.8.21', place: '杭州', client: 'pc', ver: 'PC 3.8.2', at: '2026-11-22 08:40', last: '5 分钟前', abnormal: false, why: '' },
  { id: 'T-7c55ae', name: '王琳', dept: '法务合规', ip: '10.12.9.14', place: '杭州', client: 'web', ver: 'Web 3.8.2', at: '2026-11-22 09:03', last: '8 分钟前', abnormal: false, why: '' },
  { id: 'T-2d77f0', name: '陈亦然', dept: '技术中心', ip: '10.12.3.66', place: '杭州', client: 'mobile', ver: 'iOS 3.8.1', at: '2026-11-22 09:15', last: '1 分钟前', abnormal: false, why: '' },
  { id: 'T-9e0184', name: '孙皓', dept: '交付中心', ip: '172.20.4.11', place: '武汉', client: 'pc', ver: 'PC 3.8.2', at: '2026-11-22 09:22', last: '12 分钟前', abnormal: true, why: '首次在武汉登录，常用地为杭州' },
  { id: 'T-6a3b8d', name: '周瑾', dept: '客户服务 · 一线', ip: '10.12.6.3', place: '杭州', client: 'mobile', ver: 'Android 3.8.1', at: '2026-11-22 09:48', last: '3 分钟前', abnormal: false, why: '' },
  { id: 'T-1f92c5', name: '何雨', dept: '门店运营 · 华东', ip: '10.20.1.77', place: '上海', client: 'pc', ver: 'PC 3.8.2', at: '2026-11-22 10:06', last: '6 分钟前', abnormal: false, why: '' },
  { id: 'T-5b6043', name: '郭启', dept: '技术中心', ip: '10.12.3.90', place: '杭州', client: 'web', ver: 'Web 3.8.2', at: '2026-11-22 10:19', last: '9 分钟前', abnormal: false, why: '' },
  { id: 'T-3c881e', name: '赵敏', dept: '产品与设计', ip: '10.12.8.33', place: '深圳', client: 'mobile', ver: 'iOS 3.8.1', at: '2026-11-22 10:31', last: '4 分钟前', abnormal: true, why: '异地登录，常用地为杭州' },
  { id: 'T-0b4779', name: '林深', dept: '交付中心', ip: '172.20.4.28', place: '武汉', client: 'pc', ver: 'PC 3.8.1', at: '2026-11-22 10:44', last: '15 分钟前', abnormal: false, why: '' },
  { id: 'T-2a7106', name: '唐棠', dept: '人力行政', ip: '10.12.5.12', place: '杭州', client: 'pc', ver: 'PC 3.8.2', at: '2026-11-22 11:02', last: '7 分钟前', abnormal: false, why: '' },
  { id: 'T-8d3057', name: '许扬', dept: '门店运营 · 华东', ip: '10.20.1.90', place: '上海', client: 'mobile', ver: 'Android 3.8.1', at: '2026-11-22 11:18', last: '11 分钟前', abnormal: false, why: '' },
]

export const onlineStats = [
  { label: '当前在线', value: '1,286', note: '峰值 1,842', icon: 'globe', tone: 'brand' },
  { label: '今日登录', value: '2,140', note: '较昨日 +6%', icon: 'key', tone: 'success' },
  { label: '移动端占比', value: '58%', note: 'iOS 与 Android', icon: 'activity', tone: 'warn' },
  { label: '异地登录', value: '2', note: '需人工确认', icon: 'alert', tone: 'danger' },
]

/** 操作日志：mod 为模块，result = success | fail，err 只在失败时出现 */
export const logs = [
  { id: 'L-9241', at: '2026-11-22 11:42', who: '张启明', dept: '技术中心', mod: '角色', act: '新建角色「华东运营主管」', result: 'success', ip: '10.12.3.48', ms: 38, method: 'PUT', path: '/system/role', req: '{"name":"华东运营主管","code":"east_ops_lead","scope":"dept"}', res: '{"code":200,"data":{"roleId":"R010"}}', err: '' },
  { id: 'L-9238', at: '2026-11-22 11:31', who: '何雨', dept: '门店运营 · 华东', mod: '群组', act: '解散群「门店巡检临时群」', result: 'success', ip: '10.20.1.77', ms: 62, method: 'DELETE', path: '/im/group/G1012', req: '{"groupId":"G1012","reason":"巡检已结束"}', res: '{"code":200,"data":true}', err: '' },
  { id: 'L-9235', at: '2026-11-22 11:18', who: '孙皓', dept: '交付中心', mod: '文件', act: '删除过期文件「旧版客户端安装包.exe」', result: 'success', ip: '172.20.4.11', ms: 45, method: 'DELETE', path: '/im/file/F-20261015-002', req: '{"keepDays":0}', res: '{"code":200,"data":{"recycled":true}}', err: '' },
  { id: 'L-9231', at: '2026-11-22 10:56', who: '赵敏', dept: '产品与设计', mod: '消息', act: '导出聊天记录（12 条）', result: 'success', ip: '10.12.8.33', ms: 128, method: 'POST', path: '/im/message/export', req: '{"conversationId":"C-20261122-004","limit":12}', res: '{"code":200,"data":{"fileId":"F-20261122-020"}}', err: '' },
  { id: 'L-9229', at: '2026-11-22 10:41', who: '王琳', dept: '法务合规', mod: '消息', act: '标记敏感消息风险', result: 'success', ip: '10.12.9.14', ms: 33, method: 'PATCH', path: '/im/message/M-20261122-011/risk', req: '{"risk":true,"words":["转账","私下"]}', res: '{"code":200,"data":true}', err: '' },
  { id: 'L-9226', at: '2026-11-22 10:22', who: '李雯', dept: '产品与设计', mod: '会话', act: '查看会话「产品中心 · 需求评审」详情', result: 'success', ip: '10.12.8.21', ms: 21, method: 'GET', path: '/im/conversation/C-20261122-006', req: '', res: '{"code":200,"data":{"members":24}}', err: '' },
  { id: 'L-9221', at: '2026-11-22 09:58', who: '周瑾', dept: '客户服务 · 一线', mod: '组织', act: '导入花名册 18 人', result: 'fail', ip: '10.12.6.3', ms: 2140, method: 'POST', path: '/system/user/import', req: '{"file":"花名册-1122.xlsx","deptSync":true}', res: '{"code":500,"msg":"部门「客户服务 · 二线」不存在"}', err: '第 7 行部门「客户服务 · 二线」在组织架构里找不到，整批回滚，未导入任何人。' },
  { id: 'L-9218', at: '2026-11-22 09:44', who: '郭启', dept: '技术中心', mod: '系统', act: '手动清理过期文件', result: 'success', ip: '10.12.3.90', ms: 302, method: 'POST', path: '/im/file/clean', req: '{"olderThan":90}', res: '{"code":200,"data":{"cleaned":24,"size":"1.8 GB"}}', err: '' },
  { id: 'L-9214', at: '2026-11-22 09:30', who: '唐棠', dept: '人力行政', mod: '组织', act: '调整部门主管为「唐棠」', result: 'success', ip: '10.12.5.12', ms: 51, method: 'PATCH', path: '/system/dept/head', req: '{"deptId":"D0203","headUserId":"U0011"}', res: '{"code":200,"data":true}', err: '' },
  { id: 'L-9211', at: '2026-11-22 09:12', who: '林深', dept: '交付中心', mod: 'DING', act: '新建 DING「P0 支付网关超时」', result: 'success', ip: '172.20.4.28', ms: 44, method: 'POST', path: '/im/ding', req: '{"level":"P0","receivers":"运维值班 · 9 人"}', res: '{"code":200,"data":{"dingId":"D2412"}}', err: '' },
  { id: 'L-9208', at: '2026-11-22 08:47', who: '许扬', dept: '门店运营 · 华东', mod: '邮件', act: '重发失败邮件 M-20261121-052', result: 'fail', ip: '10.20.1.90', ms: 890, method: 'POST', path: '/im/email/resend/M-20261121-052', req: '{"mailId":"M-20261121-052"}', res: '{"code":502,"msg":"收件地址不存在"}', err: '收件人「lin.shen@wrong-domain.cn」域名不存在，重发没有成功。' },
  { id: 'L-9203', at: '2026-11-22 08:20', who: '张启明', dept: '技术中心', mod: '系统', act: '登录管理后台', result: 'success', ip: '10.12.3.48', ms: 12, method: 'POST', path: '/auth/login', req: '{"username":"zhangqm","captcha":true}', res: '{"code":200,"data":{"token":"eyJhbGciOi..."}}', err: '' },
]

export const logStats = [
  { label: '今日操作', value: '2,431', note: '较昨日 +12%', icon: 'list', tone: 'brand' },
  { label: '失败操作', value: '2', note: '均已定位原因', icon: 'alert', tone: 'danger' },
  { label: '平均耗时', value: '86ms', note: '最慢 2.1s', icon: 'clock', tone: 'warn' },
  { label: '高风险操作', value: '5', note: '删除、解散、清理', icon: 'shield', tone: 'success' },
]
