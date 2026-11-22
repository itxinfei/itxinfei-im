# xfim-admin-ui

心飞 IM 管理后台前端。独立工程，与 `xfim-web`（桌面端）、`xfim-uniapp`（移动端）、`xfim-admin`（Java 服务端）并列，互不耦合。

- 技术栈：Vue 3.5 + TypeScript 5.7 + Vite 6，UI 全自研（不引组件库），样式走 SCSS + CSS 变量
- 端口：`5180`（固定 `127.0.0.1`）
- 包管理：npm

## 启动

```bash
npm install
npm run dev        # http://127.0.0.1:5180
npm run typecheck  # vue-tsc --noEmit
npm run build      # 先类型检查再打包到 dist
```

## 工程结构

```
src/
├── main.ts               # 挂载入口
├── App.vue               # 只有 <router-view/>，布局由路由决定
├── router/index.ts       # 路由表，未实现页统一指向 Placeholder
├── layouts/
│   └── AdminLayout.vue   # 侧栏 + 顶栏 + 内容区（<1280px 自动收窄为图标栏）
├── components/
│   ├── XIcon.vue         # 24×24 描边图标，路径集中在 icons.ts
│   ├── XAvatar.vue       # FNV-1a 哈希取 8 色，中文取首字
│   ├── StatCard.vue      # 指标卡（4 种色调）
│   ├── LineChart.vue     # 折线图，多条序列自动左右双轴 + 第二条虚线区分
│   ├── DonutChart.vue    # 环形图 + 图例
│   ├── XDrawer.vue       # 右侧详情抽屉（ESC / 遮罩关闭，打开时锁滚动）
│   ├── XDialog.vue       # 危险操作二次确认弹窗
│   ├── XToast.vue        # 顶部轻提示（成功 / 警告 / 危险 / 信息，2.6s 自动消失）
│   └── toast.ts          # toast() 调用入口，供页面直接使用
├── pages/
│   ├── Login.vue         # 左品牌右表单，登录后跳概览
│   ├── Dashboard.vue     # 概览：KPI / 趋势 / 会话构成 / DING 待办 / 服务健康 / 活跃用户
│   ├── Conversations.vue # 会话管理：搜索 + 类型分段 + 全选批量 + 分页
│   ├── Users.vue         # 用户管理：部门树 + 状态筛选 + 搜索
│   ├── Ding.vue          # DING 管理：指标 + 状态/级别筛选 + 确认进度 + 触达链路抽屉
│   └── Placeholder.vue   # 未实现页占位，展示该页要对接的接口前缀
├── mock/index.ts         # 演示数据；接后端时按同名结构替换
└── styles/
    ├── tokens.scss       # 唯一设计令牌源（颜色 / 间距 / 圆角 / 字号 / 阴影 / 结构尺寸）
    └── global.scss       # reset + 原子类（card / btn / field / tag / table / empty）
```

**页面里禁止写死颜色、间距、圆角、字号**，一律取 `tokens.scss` 里的变量。要调视觉先改 token，不要逐页改。

## 设计口径

| 项 | 值 |
| --- | --- |
| 品牌主色 | `#1b7dff`（辅助 `#7e5bff` / `#14c0d8`） |
| 语义色 | 成功 `#00a870`、警告 `#ff8800`、危险 `#f53f3f` |
| 文本 | `--t-1 #1f2329` → `--t-4 #a9b1bd` 四档 |
| 间距 | 6 / 12 / 18 / 24 / 36 / 48 |
| 圆角 | 8 / 12 / 16 / 24 / full |
| 字号 | 12 / 13 / 14 / 16 / 20 / 24 / 32 |
| 结构 | 顶栏 64、侧栏 248（窄屏 76）、内容最大宽 1440 |
| 表格行 | 表头 44、数据行 64 |
| 按钮 | 默认 36 高，小号 30 |

视觉基调：白卡 + 1px 浅描边 + 双层微阴影，侧栏和顶栏用半透明毛玻璃（`backdrop-filter`），背景叠两团极淡的品牌色径向光。动效只用于状态反馈（hover 抬升 2px、按下下沉 1px、切页淡入），不做装饰性动画。

## 页面与后端接口

已实现（UI 完整、带 mock 交互）：

| 路由 | 页面 | 说明 |
| --- | --- | --- |
| `/login` | 登录 | 空值拦截、密码显隐、登录后跳 `/dashboard` |
| `/dashboard` | 概览 | KPI、双轴趋势、会话构成环图、DING 表、健康度、活跃用户 |
| `/conversations` | 会话管理 | 名称/群主/ID 搜索、类型分段筛选、行选中 + 全选批量条、分页；点行进详情抽屉，解散走二次确认 |
| `/users` | 用户管理 | 部门树折叠、状态筛选、姓名/手机号/工号搜索；点行进详情抽屉，停用/启用走二次确认；抽屉内可切「编辑资料」，姓名/部门/角色/手机号带实时校验，保存回写列表并弹轻提示 |
| `/ding` | DING 管理 | 4 项指标、事项/发起方/编号搜索、状态页签 + P0/P1/P2 级别筛选、确认进度条、分页；抽屉含 5 项信息 + 触达链路时间线 + 接收人确认状态 + 系统建议 |

占位（页面壳已就绪，接后端后替换内容）：消息审计、群组与公告、云盘与文件、邮件服务、组织架构、角色权限、在线用户、操作日志。

后端接口前缀（若依风格，与 `xfim-admin` / IM 控制器对齐）：

- 登录与身份：`POST /login`、`GET /getInfo`、`Authorization: Bearer <token>`
- 系统：`/system/user`、`/system/dept`、`/system/role`、`/system/menu`
- 监控：`/monitor/online`、`/monitor/operlog`、`/monitor/logininfor`、`/monitor/server`
- IM：`/im/conversation`、`/im/message`、`/im/dingMessage`、`/im/group`、`/im/cloudDrive`、`/im/email`

接后端时在 `src/api/` 建请求层统一处理 token、错误提示和 `{ code, msg, data }` 解包，页面只消费 `data`，不要把接口细节散在页面里。

## 验证

- `npm run typecheck` 零错误；`npm run build` 通过（首屏 JS gzip 约 49.2 KB）
- 1440×900 用 Playwright 逐页截图，控制台零错误、无横向溢出
- 交互回归 16 项全通过：登录空值拦截 / 登录跳转 / 侧栏 248 顶栏 64 / KPI 等宽等距 18px / 时间范围切换 / 双序列折线 + 右轴 4 档 / 会话默认 8 条 / 搜索命中唯一 / 群聊筛选 6 条 / 全选批量条 / 翻页 2 条 / 部门树折叠 13→1→13 / 状态筛选 / 手机号搜索 / 占位页接口清单 / 1200 宽紧凑侧栏 76 且无横向溢出
- 抽屉与二次确认回归 15 项全通过：点行开抽屉 / 抽屉宽 480 / 信息栅格 6 项 / 成员前 6 位 / 抽屉内折线 / 打开锁滚动 / ESC 关闭并解锁 / 二次确认文案含「90 天」 / 取消不删 / 确认后列表 10→9 并关抽屉 / 用户抽屉 6 项信息 + 3 个权限 + 3 台设备 / 停用确认文案 / 确认后状态即时变更 / 停用页签收录 / 点遮罩关闭
- DING 页回归 17 项全通过：页头标题 / 指标 4 张 / 首页 8 行 / P0 筛选 3 行且全为 P0 / 已超时筛选 3 行 / 搜索「证书」命中唯一 / 第 2 页 4 行 / 抽屉打开与标题 / 信息栅格 5 项 / 时间线 3 条 / 接收人非空 / 抽屉宽 480 / ESC 关闭 / 行高 64 / 侧栏 248 顶栏 64 / 无 console error

- 用户资料编辑回归 24 项全通过：只读 → 编辑态切换 / 表单 2 输入 + 2 下拉 / 姓名必填文案 / 手机号位数文案 / 校验失败不退出编辑且弹 danger 提示 / 修正后错误即时清除 / 保存退出编辑 / hero 姓名更新 / 改名后头像颜色不变 / success 提示自动消失 / 列表同步 / 取消不落库 / 手机号仍脱敏 / 无 console error

## 还没做

- 真实请求层、登录态持久化、权限指令（按钮级 `v-perm`）
- 表格列宽拖拽、导出、批量操作的进度反馈
- 深色模式、i18n
