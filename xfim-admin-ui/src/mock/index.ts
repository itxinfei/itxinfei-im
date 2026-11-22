/** 演示数据：仅用于前端 UI 验收。接后端时按同名结构替换即可（字段对齐若依 /im/* 返回体）。 */

export const overview = {
  greeting: '下午好，心飞',
  subtitle: '今天是 2026 年 11 月 22 日 星期日，系统运行平稳，暂无高危告警。',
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

export const users = [
  { id: 'U0001', name: '张启明', dept: '技术中心 / 架构组', role: '超级管理员', phone: '138****2201', status: 'active', joined: '2024-03-11' },
  { id: 'U0002', name: '李雯', dept: '产品中心 / 协作组', role: '产品经理', phone: '139****3442', status: 'active', joined: '2024-05-20' },
  { id: 'U0003', name: '王琳', dept: '人力中心 / HRBP', role: '人事专员', phone: '137****1180', status: 'active', joined: '2024-08-02' },
  { id: 'U0004', name: '陈亦然', dept: '技术中心 / 前端组', role: '研发工程师', phone: '136****5527', status: 'active', joined: '2024-09-14' },
  { id: 'U0005', name: '赵敏', dept: '市场中心 / 品牌组', role: '运营专员', phone: '135****9033', status: 'disabled', joined: '2025-01-06' },
  { id: 'U0006', name: '孙皓', dept: '技术中心 / 后端组', role: '研发工程师', phone: '134****7712', status: 'active', joined: '2025-02-18' },
  { id: 'U0007', name: '周瑾', dept: '财务中心 / 结算组', role: '财务主管', phone: '133****4408', status: 'active', joined: '2025-04-21' },
  { id: 'U0008', name: '林深', dept: '外部 / 合作方', role: '外部联系人', phone: '—', status: 'pending', joined: '2026-10-30' },
  { id: 'U0009', name: '何雨', dept: '客服中心 / 华东区', role: '客服组长', phone: '132****6621', status: 'active', joined: '2025-06-09' },
  { id: 'U0010', name: '郭启', dept: '技术中心 / 测试组', role: '测试工程师', phone: '131****8820', status: 'active', joined: '2025-07-15' },
]

/** 未实现页面的占位说明：写清该页对接的接口前缀，方便后端起好后直接接 */
export const PLACEHOLDER_META: Record<string, { title: string; desc: string; apis: string[] }> = {
  messages: {
    title: '消息审计',
    desc: '按会话 / 发送人 / 时间检索消息，支持命中上下文回溯与撤回记录查看。',
    apis: ['/im/message/list', '/im/message/{id}', '/im/messageEditHistory/list', '/im/messageRead/list'],
  },
  ding: {
    title: 'DING 管理',
    desc: '查看 DING 触达链路（短信 / 电话 / 应用内），跟踪确认状态与超时升级。',
    apis: ['/im/dingMessage/list', '/im/dingMessage/{id}', '/im/dingMessage/confirm'],
  },
  groups: {
    title: '群组与公告',
    desc: '群资料、成员、禁言策略、群公告与群机器人 webhook 的统一管理入口。',
    apis: ['/im/group/list', '/im/groupAnnouncement/list', '/im/groupMute/list', '/im/groupBot/list'],
  },
  files: {
    title: '云盘与文件',
    desc: '云盘空间配额、文件分片上传记录、预览与回收站治理。',
    apis: ['/im/cloudDrive/list', '/im/file/list', '/im/fileChunkUpload/status', '/im/filePreview/{id}'],
  },
  mail: {
    title: '邮件服务',
    desc: '企业邮箱账号、收发记录与反垃圾策略配置。',
    apis: ['/im/email/list', '/im/email/{id}', '/im/email/config'],
  },
  org: {
    title: '组织架构',
    desc: '部门树维护、岗位与人员归属，支持批量导入与停用。',
    apis: ['/system/dept/list', '/system/dept/treeselect', '/system/post/list'],
  },
  roles: {
    title: '角色权限',
    desc: '角色定义、菜单权限分配与数据范围控制。',
    apis: ['/system/role/list', '/system/role/{id}', '/system/menu/treeselect'],
  },
  online: {
    title: '在线用户',
    desc: '实时会话列表，支持强制下线与登录地追踪。',
    apis: ['/monitor/online/list', '/monitor/online/{tokenId}'],
  },
  logs: {
    title: '操作日志',
    desc: '按模块、操作人、结果检索后台操作留痕，支持导出。',
    apis: ['/monitor/operlog/list', '/monitor/logininfor/list'],
  },
}
