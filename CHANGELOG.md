# 变更记录

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，版本号遵循语义化版本。

## Unreleased

### 变更

- chore(license): 补记许可证变更——由 BUSL-1.1 改为 GNU Affero General Public License v3.0（AGPL-3.0，另提供商业双许可），`LICENSE` / `NOTICE` / `README` 三方口径以此为准（对应历史提交 `b661e46`，2026-12-02）

## v3.10.0（2026-12-25）

### 新增

- feat: im 移动端升级 vue3.5 + vite8 + TS，对齐 uni-app alpha-50401

### 修复

- fix: 令牌文件统一为设计系统真名 itxinfei-im-tokens（对齐 sync-tokens 与 DESIGN.md）
- fix: minio 收口到根 POM 属性 8.6.0，补 okhttp-jvm 5.1.0（5.x 多平台拆分后需显式声明）
- fix: 首页元信息、加群协议、备份默认库、调度器名与初始化数据去 RuoYi 标识

### 文档与维护

- docs: 官网与演示链接切换到 Cloudflare Pages
- chore: 补齐开源协作基建（CODEOWNERS / dependabot / 行为准则）
- docs(readme): 开头点明克隆后跑不起来是正常的，避免重复提问
- build: 加 .mvn/jvm.config 抑制 lombok 在 JDK25 的 Unsafe 弃用告警
- refactor: im 管理端由自研组件切换为 Element Plus，主题经 --el-* 映射到设计令牌
- docs: Kafka 生产者注释版本口径统一为 Boot 4.0.10
- style: 字体栈统一 Noto Sans SC 优先，清理商业字体声明
- style: 全站字体改用免费可商用的思源黑体（Noto Sans SC），清除商业字体声明
- chore: 清理不存在的 .ruoyi-base 死忽略规则
- refactor: 清理旧代号，主题与故障注入本地键统一现名
- chore: 同步 lockfile（依赖去 ^/~ 钉版后）
- chore: 前端依赖去 ^/~，钉精确版本
- refactor: 清理旧代号，配置标识符与 E2E 常量统一现名
- refactor: im-web 状态管理 Vuex 迁移 Pinia（移除无消费者的 infoPanel/railCompact 死状态）
- refactor: pagehelper starter 换纯库 6.1.1，MybatisPlusConfig 手动注册 PageInterceptor
- chore(security): SCA 依赖版本对齐（httpcore5 5.4.3 / httpclient5 5.6.3 / commons-compress 1.28.0 / poi 6.0.0 / minio 8.6.0 / guava 33.7.2-jre / commons-io 2.22.0 / commons-beanutils 1.11.0 / commons-collections 3.2.2 / httpclient 4.5.14）+ 明文凭据改环境变量注入


## 未发布

### 构建

- build: Spring Boot `4.1.2` → `4.1.3`（补丁位统一，4.1 线最新补丁，2026-11-19 发布）。不选刚 GA 的 `4.2.0`：Spring Cloud 2026.0 仍 RC、Sa-Token/MyBatis-Plus 组合仅在 4.1 验证过。**禁止回退到 4.1.1/4.1.2**，依据见 `docs/需求文档/21-前后端组件与技术锁定清单.md` §2.1。

### 新增

- feat(web): 左栏消息未读角标改为共享实时值：聊天页标记已读、切换会话、收到新消息都会同步更新，不再停在首次挂载时的 24；左栏「我」可直达设置页
- feat(desktop): 新增设置页（`/settings`）：账号资料读真实 `/getInfo`，桌面通知开关持久化并对系统通知即时生效，展示客户端版本/Electron/Chromium（新增 `app-info` IPC，取安装包真实版本），退出登录带二次确认；左栏「设置」不再是空按钮
- feat(web): 左栏「搜索」入口直达聊天会话搜索：点击带 `focus=search` 进聊天并展开搜索面板，消费后清 query；在聊天页内再次点击也能触发
- feat(web): 工作台支持自定义显示内容：顶部「自定义」与快捷操作/常用应用的「编辑」「管理」打开同一弹窗，勾选保留哪些快捷操作和应用，保存到 `/api/im/workbench/layout`（mock 落 localStorage），可一键恢复默认；应用中心入口复用应用档，不再提示「暂未接入」
- feat(web): 工作台待办支持新建与勾选完成：新建弹窗校验标题（60 字内）、可选描述与优先级，调用 `POST /api/im/workbench/todos`；行首圆环点一下调用 `/todos/{id}/complete` 并从列表移除，失败回滚；待办行不再错误跳转审批，快捷入口角标改为实时数量

- build(desktop): 接入 electron-builder，新增 `pack:dir` 与 `dist:win`，生成 NSIS 安装包和便携版；打包后 Web 产物放 `resources/web`，壳自动切换静态目录，可直接双击运行；补 512px 应用图标与国内镜像说明
- feat(web): 聊天右侧信息面板改用真实会话成员（新增 `GET /api/im/conversationMember/{id}/members`，校验当前用户成员身份）；单聊显示联系人卡片与真实在线状态，删掉写死的 8 人名单和假群公告，页头不再无条件显示“在线”
- feat(web): 云文档支持标题与正文编辑保存（`PUT /api/im/document/update`，非自动保存按修改生成新版本），保存后列表标题/时间/版本同步；表格、幻灯片、脑图明确标注桌面端只读，不再只有「文档信息」弹窗
- feat(web): 文档页顶部「新建」和左栏新建入口都能打开新建文档弹窗，创建成功直接进入编辑器
- feat(web): 工作台考勤卡接通真实打卡：上班/下班调用 `/api/im/attendance/checkIn|checkOut`，显示今日打卡时间、迟到/早退状态与本月出勤/迟到/早退统计，不再用假按钮切换
- feat(web): 聊天页「更多」从占位提示改为真实会话操作：置顶/取消置顶、消息免打扰、标记全部已读、复制会话编号，点空白处自动收起
- feat(web): 聊天页新增「DING 中心」页签，分「我收到/我发出」两档：未读角标、发送人/会话/时间、紧急标记、确认与打开会话；打开即标记已读，确认后状态即时更新；收到 DING 时页签角标与列表同步，不再只有失焦通知
- feat(desktop): 实时连接上提到 App 全局持有，停在日历/云文档/邮箱时也能收新消息；窗口失焦或收进托盘才弹系统通知，普通消息按群名/发送人分标题、DING 单独标注，点通知直接定位对应会话
- feat(web): 聊天页 DING 从假发送改为真实调用 `/api/im/ding/send`：发送范围为当前会话全部成员，内容限 500 字并显示计数，空内容禁用；电话/短信提醒明确标注需第三方服务
- feat(desktop): Electron 壳改为原生窗框，补齐单实例、托盘、全局快捷键、系统通知与窗口控制；`app://` 页面通过主进程同源代理后端接口，修掉打包后 `/login` 落到静态文件 404 的问题；preload 用 `contextBridge` 暴露 `electronAPI` 和后端地址，WebSocket 直连 `/ws/im`；窗口收起后仍收消息，系统通知点击回到对应会话
- feat(admin): 新增「系统配置」页（`/config`），七组侧栏：安全策略、文件与存储、消息、群组、功能开关、AI 助手、系统公告；支持脏标记、底部保存条、放弃更改二次确认、逐项范围/URL/必填校验、公告客户端预览
- feat(web): 工作台快捷入口、待办/审批行、常用应用、最近文档接通真实路由；顶部搜索可同时过滤应用、待办、审批、文档；未接入功能统一提示，不再点了没反应
- feat(web): 聊天页「新建会话」接通单聊/群聊：可搜索通讯录、单聊选中即建、群聊填群名并多选成员；已有同名私聊直接复用，不再产生重复会话
- feat(web): 云文档支持新建（标题 + 类型），mock 落本地列表、真实模式调用 `/api/im/document/create` 后重拉列表；移除预览弹窗里只关闭弹窗的假「在云文档中打开」
- feat(web): 通讯录「发消息」优先定位现有会话，没有会话时按用户 ID 新建单聊并直接进入聊天；视频/语音通话改为禁用并说明暂未开放；移除无内容的「查看完整资料」死链
- fix(web): 聊天页发起通话、更多两个图标补上明确提示；邮件左栏移除无数据支撑且点不动的「标签」筛选
- fix(web): 通讯录在 900 宽（Electron 最小窗）隐藏手机列，修复操作列被挤出可视区、通话图标只露一半的问题
- feat(admin): `configApi` 对齐 `ImSystemConfigAdminController`，保存时只 PUT 6 个真实键，其余配置明确列为「待后端接口」，不做假成功；mock 保存后版本号 +1
- feat(admin): 新增 `regress-config.cjs`（17 项断言），后台全量回归 20 脚本 447 项通过
- feat(uniapp): 页面数据源统一到 `store` + `@/api`，七类数据（会话/消息/通讯录/DING/通知/应用目录/当前用户）不再由页面直接引用 `src/mock`；mock 仍默认开启，接真实后端只改环境变量
- feat(uniapp): TabBar 未读角标改按会话真实未读汇总；消息四档筛选与 DING 两页签空态分文案；资料页视频通话改为「暂未开放」明确提示
- feat(P2.3): 用户域切换若依 SysUser 并下线 im_user
- feat(P2.2): 迁移 IM controller/service/config 并切换若依认证
- feat(P2.1): 新建 itxinfei-im-im 模块并迁移 IM 数据层（domain/dto/vo/mapper/XML）
- feat(P2.0): ORM 统一到 MyBatis-Plus（POC 定案）
- 用户体系打通 - sys_user 扩展 IM 字段并迁移 im_user 数据

### 修复

- fix(admin): 1024/1280 下 DING、文件、组织、日志表的固定列宽超容器，导致事项 0 宽、状态/操作列被推出屏幕；按断点收起触达/确认、类型/所属、手机号/入职时间、耗时等次要列，操作列回归可视区；文件表类型列保留收起至 1400，覆盖侧栏从 208 回到 248 后 1367–1400 的再次溢出
- fix(web): 900 宽审批行的状态和操作被挤出屏幕，且详情面板被隐藏后点「审批」无反馈；收紧金额/操作列，详情在 ≤1279 改为右侧抽屉（遮罩关闭、同意/拒绝可用），1280 起才切回静态第三列，避免 1181–1279 列表标题被抽屉压扁
- fix(web): 900 宽邮件详情的发件人姓名被 flex 压成竖排单字，改为姓名不收缩、邮箱省略
- fix(admin): 表格 `.clip` 单元格被 `display:block` 变成块级盒，DING/会话/文件等列表的同一行「发起方 / 接收方」竖着叠起来、列与表头错位、行高翻倍；补 `.table td.clip` 的 `table-cell` 还原
- fix(web): 设置页在 1100px 以上从单列改为两列（账号/客户端在左，通知/退出在右），内容与页头统一 1080px 居中，宽屏不再把右半屏整片留空
- fix(im-api): `selectUserDingList` 把回执 `read_time`/`confirmed` 映射为 `isRead`/`confirmed`，收到 DING 的「待处理/已读/已确认」不再全部显示待处理
- fix(im-api): `sendDing` 在 `targetUsers` 为空时按会话有效成员展开接收人（排除发送者），与 DTO 约定一致，避免 DING 落库却无回执、无推送
- fix(web): 桌面端发送消息后同步会话预览/时间/草稿/未读，mock 下切换会话不再丢刚发的消息；发送过程锁定会话 id，避免切会话发错人
- fix(web): 邮件回复框随邮件切换清空，回复按钮聚焦到回复框，转发带入原邮件正文，删除移入垃圾箱，切文件夹时阅读区同步落位
- fix(admin): 新页面不能用 `/system-config`——vite 的 `/system` 代理会先吞掉，改为 `/config`
- fix(P2.6): 修复审批域结构缺陷并完成辅助域冒烟验证
- fix(P2.5): WebSocket 握手鉴权放行与双端收发可靠性修复
- fix(P2.4): 修复核心域（消息/会话/群组）迁移缺陷并补全群管理
- 迁移用户重名自动加 _legacy 后缀

### 文档

- 系统配置：需求 `10` §十二改为「UI / 后端落库」双列并补 §12.2 六个真实键；状态矩阵 4.4 更新为实际页面路径与接口缺口
- 补充常见问题、贡献指南、安全策略与 Issue 模板
- README 重写为产品级说明，去除模板化表述
- 固化静态原型保护红线 + 忽略原型会话痕迹
- IM 业务模块迁移设计 + 总需求与实施计划
- P1 用户体系打通设计（im_user 并入 sys_user）

### 其他

- 品牌统一，README 改为心飞 IM
- 许可协议由 MIT 调整为 BUSL-1.1，补 NOTICE 保留 RuoYi 归属
- 静态原型页面纳入版本控制（禁止删除）
- 项目改名 心飞IM(itxinfei-im) — 包名 com.itxinfei / 模块 itxinfei-im-* / 类名 Im*
- 若依基座 JDK 升级到 25
- 迁移到 RuoYi-Vue 基座（Spring Boot 4.1.2）

> 本文件由此前的提交历史整理，共 20 次提交。后续版本按实际发布节点追加。
