# 变更记录

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，版本号遵循语义化版本。

## 未发布

### 构建

- build: Spring Boot `4.1.2` → `4.1.3`（补丁位统一，4.1 线最新补丁，2026-11-19 发布）。不选刚 GA 的 `4.2.0`：Spring Cloud 2026.0 仍 RC、Sa-Token/MyBatis-Plus 组合仅在 4.1 验证过。**禁止回退到 4.1.1/4.1.2**，依据见 `docs/需求文档/21-前后端组件与技术锁定清单.md` §2.1。

### 新增

- feat(desktop): Electron 壳改为原生窗框，补齐单实例、托盘、全局快捷键、系统通知与窗口控制；`app://` 页面通过主进程同源代理后端接口，修掉打包后 `/login` 落到静态文件 404 的问题；preload 用 `contextBridge` 暴露 `electronAPI` 和后端地址，WebSocket 直连 `/ws/im`
- feat(admin): 新增「系统配置」页（`/config`），七组侧栏：安全策略、文件与存储、消息、群组、功能开关、AI 助手、系统公告；支持脏标记、底部保存条、放弃更改二次确认、逐项范围/URL/必填校验、公告客户端预览
- feat(web): 工作台快捷入口、待办/审批行、常用应用、最近文档接通真实路由；顶部搜索可同时过滤应用、待办、审批、文档；未接入功能统一提示，不再点了没反应
- feat(web): 云文档支持新建（标题 + 类型），mock 落本地列表、真实模式调用 `/api/im/document/create` 后重拉列表；移除预览弹窗里只关闭弹窗的假「在云文档中打开」
- feat(web): 通讯录「发消息」按联系人匹配现有会话并定位聊天；无会话时明确提示新建单聊待接入；视频/语音通话改为禁用并说明暂未开放；移除无内容的「查看完整资料」死链
- fix(web): 聊天页新建会话、发起通话、更多三个图标补上明确提示；邮件左栏移除无数据支撑且点不动的「标签」筛选
- fix(web): 通讯录在 900 宽（Electron 最小窗）隐藏手机列，修复操作列被挤出可视区、通话图标只露一半的问题
- feat(admin): `configApi` 对齐 `ImSystemConfigAdminController`，保存时只 PUT 6 个真实键，其余配置明确列为「待后端接口」，不做假成功；mock 保存后版本号 +1
- feat(admin): 新增 `regress-config.cjs`（17 项断言），后台全量回归 20 脚本 447 项通过
- feat(uniapp): 页面数据源统一到 `store` + `@/api`，七类数据（会话/消息/通讯录/DING/通知/应用目录/当前用户）不再由页面直接引用 `src/mock`；mock 仍默认开启，接真实后端只改环境变量
- feat(uniapp): TabBar 未读角标改按会话真实未读汇总；消息四档筛选与 DING 两页签空态分文案；资料页视频通话改为「暂未开放」明确提示
- feat(P2.3): 用户域切换若依 SysUser 并下线 im_user
- feat(P2.2): 迁移 IM controller/service/config 并切换若依认证
- feat(P2.1): 新建 xfim-im 模块并迁移 IM 数据层（domain/dto/vo/mapper/XML）
- feat(P2.0): ORM 统一到 MyBatis-Plus（POC 定案）
- 用户体系打通 - sys_user 扩展 IM 字段并迁移 im_user 数据

### 修复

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
- 项目改名 心飞IM(xfim) — 包名 com.itxinfei / 模块 xfim-* / 类名 Xfim*
- 若依基座 JDK 升级到 25
- 迁移到 RuoYi-Vue 基座（Spring Boot 4.1.2）

> 本文件由此前的提交历史整理，共 20 次提交。后续版本按实际发布节点追加。
