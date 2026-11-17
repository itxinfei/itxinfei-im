# 33 · RuoYi 基座迁移总需求与实施计划

> 版本：v1.0（2026-11-17）
> 前置文档：`docs/架构设计/30-RuoYi基座迁移-P1用户体系打通设计.md`、`docs/架构设计/31-RuoYi基座迁移-P2-IM业务模块迁移设计.md`
> 权威基线：`docs/00-钉钉8.2像素级权威基线.md`
> 决策来源：2026-11-17 用户确认（AskQuestion 结论 + 口头指令）

---

## 1. 背景与目标

### 1.1 背景

原 IM 后端为单体 `ruoyi-im-api`（Spring Boot 4.1.2 / JDK 25 / MyBatis-Plus），前端为自研 Vue3 客户端 + 静态原型。为支撑后续**后台管理系统、H5、uniapp 多端**与**中间件扩展**，需迁移到若依 `RuoYi-Vue` 多模块基座（官方 master，Spring Boot 4.1.2），并保留 IM 全部业务能力。

### 1.2 总目标

| 编号 | 目标 | 验收标准 |
|---|---|---|
| G1 | 以若依 `sys_user` 为唯一用户表 | `im_user` 数据全量并入 `sys_user`，业务表零回填 |
| G2 | IM 后端能力完整迁移 | 旧 65 个 Controller 能力在新基座可用 |
| G3 | 认证统一到若依 | 登录/鉴权/WebSocket 握手走若依 TokenService |
| G4 | 前端单仓库多目录 | `admin / IM / H5 / uniapp` 同仓维护 |
| G5 | 中间件可扩展 | 预留 RabbitMQ/Kafka、ES、MinIO 等接入点 |
| G6 | 不删除静态原型页面 | `prototype/` 原位保留 |
| G7 | 技术栈统一 | 全栈 JDK 25 + Spring Boot 4.1.2 + 统一 ORM |

---

## 2. 需求清单

### 2.1 功能性需求

| 编号 | 需求 | 优先级 | 来源 |
|---|---|---|---|
| R1 | 用户体系统一：`sys_user` 承载 IM 扩展字段（签名/部门/职位/在线时间/生日/状态） | P0 | 用户指令 |
| R2 | 业务表 `user_id` 与 `sys_user.user_id` 同值，历史数据零回填 | P0 | 用户确认 |
| R3 | 角色映射：旧 `USER/ADMIN/SUPER_ADMIN` → 若依 `common/admin` | P0 | P1 设计 |
| R4 | IM 消息域（消息/已读/标记/回应/收藏/编辑历史/Mention/翻译/DING） | P0 | 旧代码盘点 |
| R5 | IM 会话域（会话/会话成员/免打扰/置顶） | P0 | 旧代码盘点 |
| R6 | IM 群组域（群组/公告/文件/禁言/Bot） | P0 | 旧代码盘点 |
| R7 | 通讯录（联系人/好友/黑名单） | P0 | 旧代码盘点 |
| R8 | 实时通信（WebSocket + Redis 广播/监听） | P0 | 旧代码盘点 |
| R9 | 辅助域（邮件/日历/待办/审批/AI/搜索/文件/云盘/监控） | P1 | 旧代码盘点 |
| R10 | 后台管理系统（若依自带 + IM 业务菜单） | P0 | 用户指令 |
| R11 | H5 移动端页面 | P1 | 用户指令 |
| R12 | uniapp 端 | P2 | 用户指令 |
| R13 | 中间件扩展（消息队列/搜索/对象存储） | P2 | 用户指令 |

### 2.2 非功能性需求

| 编号 | 需求 | 验收标准 |
|---|---|---|
| N1 | 技术栈 JDK 25 + Spring Boot 4.1.2 | 全模块编译运行 |
| N2 | 迁移幂等 | 迁移脚本可重复执行 |
| N3 | 不破坏若依既有功能 | 若依登录/系统管理回归通过 |
| N4 | 静态原型保留 | `prototype/` 未被删除 |
| N5 | 数据可回滚 | `im_user` 删除前备份为 `im_user_bak_20261117` |
| N6 | 单仓库多端 | 前端一个仓库含 4 个目录 |

---

## 3. 范围与不做

**做**：基座迁移、用户体系融合、IM 后端迁移、前端多端、中间件预留、文档。
**不做**：重写 IM 业务逻辑、删除静态原型、生产环境搭建（另期）、若依既有功能改造。

---

## 4. 实施计划（路线图）

### P0 · 若依基座落地 ✅ 已完成

- 替换为若依 `RuoYi-Vue` master 基座，`<java.version>25</java.version>`。
- 旧代码归档：`archive/ruoyi-im-legacy-20261117.tar.gz` + `.bundle` + `archive/legacy-src/`。
- 新 git 仓库，本地启动验证通过（登录/getInfo/health/swagger/druid）。
- 提交：`5634568`。

### P1 · 用户体系打通 ✅ 已完成

- `sys_user` 扩展 7 个 IM 字段（`SysUser` + `SysUserMapper.xml`）。
- 幂等迁移脚本：`sql/migration/20261117_p1_sys_user_extend.sql`、`20261117_p1_im_user_to_sys_user.sql`。
- 数据迁移验证：ID 沿用、BCrypt 登录兼容、扩展字段返回正确。
- 提交：`9f0abfc`、`27663b0`。

### P2 · IM 业务模块迁移 🚧 进行中

- 设计：`31-RuoYi基座迁移-P2-IM业务模块迁移设计.md`。
- 实施阶段：P2.0 ORM POC → P2.1 骨架/实体 → P2.2 认证 → P2.3 用户域 → P2.4 核心 IM → P2.5 WebSocket → P2.6 辅助域 → P2.7 脚本修复与回归。
- 验收：`mvn compile/test` 通过、核心 IM 接口冒烟通过、若依回归通过。

### P3 · 前端多端

- 单仓库多目录：`admin`（若依 Vue3 后台）、`IM`（桌面客户端适配若依接口）、`H5`、`uniapp`。
- 认证切换：旧 IM 前端 token 逻辑适配若依登录/刷新。
- 静态原型 `prototype/` 原位保留，作为设计参照。

### P4 · 中间件扩展预留

- 消息队列（RabbitMQ/Kafka）：消息可靠投递、事件总线。
- 搜索（Elasticsearch）：消息/通讯录检索。
- 对象存储（MinIO）：文件/图片存储。
- 缓存/会话：Redis 扩展。

---

## 5. 关键决策记录

| 决策 | 结论 | 来源 |
|---|---|---|
| 仓库形态 | 新建独立仓库（replace 到 `D:\MyCode\im`） | AskQuestion |
| 用户表 | 以若依 `sys_user` 为唯一用户表 | AskQuestion |
| IM 代码 | 全部保留，按若依规范重构迁移 | AskQuestion |
| 前端形态 | 单仓库多目录（admin/IM/H5/uniapp） | AskQuestion |
| 旧代码 | 保留作迁移来源（`archive/legacy-src`） | AskQuestion |
| 远端 | 先本地，待用户提供远端地址 | AskQuestion |
| ID 策略 | 沿用旧 `im_user.id`，业务表零回填 | 用户确认 |
| 部门字段 | 保留文本字段（兼容历史数据） | 用户确认 |
| `im_user` | 先备份不物理删除，P2 验证后执行 | 用户确认 |
| ORM | 倾向统一 MyBatis-Plus（P2.0 POC 定案） | P2 设计 |

---

## 6. 验收标准

1. **编译**：`mvn clean compile -DskipTests` 全模块通过。
2. **单测**：`mvn test` 通过（含迁移后的旧 32 个测试）。
3. **启动**：`RuoYiApplication` 正常启动，端口 18080。
4. **用户体系**：`sys_user` 行数与旧 `im_user` 一致；IM 业务表 `user_id` 可关联；登录/权限正常。
5. **IM 能力**：消息、会话、群组、联系人、WebSocket 核心路径冒烟通过。
6. **若依回归**：系统管理、验证码、Druid、Swagger 正常。
7. **数据脚本**：`sql/migration/*` 与 `sql/im.sql` 可在干净库重复执行。

---

## 7. 风险与依赖

| 风险 | 应对 |
|---|---|
| ORM 方案 A 与基座冲突 | P2.0 POC 前置，失败转方案 B |
| 认证切换影响旧前端 | P2 与 P3 同步，保留兼容窗口 |
| 数据库脚本缺陷 | P2.7 修复并重复执行验证 |
| 数据迁移不可逆 | `im_user` 删除前备份，验证后执行 |
| 远端未就绪 | 本地提交优先，远端待地址 |

---

## 8. 交付物清单

- 代码：若依基座（P0）、P1 用户扩展、`ruoyi-im` 模块（P2）、前端多端（P3）。
- 脚本：`sql/migration/20261117_p1_*`、`20261117_p2_backup_drop_im_user.sql`。
- 文档：`30-P1 设计`、`31-P2 设计`、`33-总需求与实施计划`（本文）。
- 归档：`archive/ruoyi-im-legacy-20261117.*`。

---

*本计划随实施进度滚动更新；阶段完成即更新对应状态。*
