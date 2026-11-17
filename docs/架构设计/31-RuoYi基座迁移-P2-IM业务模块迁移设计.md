# 31 · RuoYi 基座迁移 P2：IM 业务模块迁移设计

> 状态：设计已定稿，待评审后实施
> 前置：`30-RuoYi基座迁移-P1用户体系打通设计.md`（用户体系已打通，业务表 `user_id` 与 `sys_user.user_id` 同源）
> 权威基线：`docs/00-钉钉8.2像素级权威基线.md`
> 迁移来源：`archive/legacy-src/ruoyi-im-api`（旧 IM 后端，596 个主代码 Java + 32 测试）

---

## 1. 目标与范围

### 1.1 目标

1. 在若依多模块基座中新增 `ruoyi-im` 业务模块，承接旧 IM 全部后端能力（消息、会话、群组、联系人、用户、认证、WebSocket、邮件、日历、待办、审批、AI、搜索、文件、云盘、监控）。
2. 认证与用户体系完全切换到若依基座（`sys_user` + `TokenService` + `SecurityUtils`），旧 JWT 工具只保留兼容层，不做双轨长期并存。
3. 统一 ORM 技术栈，消除「若依原生 MyBatis」与「旧 IM MyBatis-Plus」双 ORM 并存的维护成本。
4. 不删除任何静态原型页面；不改动若依既有业务模块（system/quartz/generator）的对外行为。

### 1.2 范围边界

| 在范围内 | 不在范围内 |
|---|---|
| 新建 `ruoyi-im` 模块并迁移旧 IM 源码 | 前端（P3，另文档） |
| ORM 统一（POC 后定案） | 生产部署/中间件扩容（P4） |
| 认证切换到若依 TokenService | 旧 `im_user` 物理删除（P2 验证后单独执行） |
| WebSocket 握手鉴权改造 | 重写 IM 业务逻辑（只迁移不改语义） |
| 旧 `sql/im.sql` 缺陷修复（随 P2 一并） | 若依既有功能改造 |

---

## 2. 现状盘点

### 2.1 旧 IM 模块结构（`archive/legacy-src/ruoyi-im-api`，包根 `com.ruoyi.im`）

| 包 | 数量 | 说明 |
|---|---|---|
| controller | 65 | 消息 9、群组 7、会话 3、用户 3、联系人 2、认证 1，其余为辅助域 |
| service | 122（接口 61 + 实现 61） | 全部为 MyBatis-Plus `IService`/`ServiceImpl` |
| mapper | 88（XML 75） | 全部为 MyBatis-Plus `BaseMapper` |
| domain | 88 | 实体，含 `ImUser` |
| dto / vo | 84 / 81 | 传输对象 |
| config | 21 | 含 Security、WebSocket、Redis、Jackson、Druid |
| util | 20 | 含 `JwtUtils`、`SecurityUtils` |
| websocket | 2 | `ImWebSocketEndpoint`、`WsFrame` |
| security/filter | 2 | `JwtAuthenticationTokenFilter` 等 |
| 测试 | 32 | JUnit 5 + Mockito |

旧模块关键类：
- 用户域：`domain/ImUser`、`mapper/ImUserMapper`、`service/ImUserService`
- 认证域：`controller/ImAuthController`、`util/JwtUtils`、`util/SecurityUtils`、`security/JwtAuthenticationTokenFilter`
- 实时域：`websocket/ImWebSocketEndpoint`、`websocket/WsFrame`、`config/ImWebSocketConfig`、`config/WebSocketRedisListenerConfig`、`service/ImWebSocketBroadcastService`
- 配置：`application.yml`（数据源 `172.168.20.222:3306/im`、Redis 同机、上传目录 `uploads/`）

### 2.2 若依基座现状（`D:\MyCode\im`）

- 模块：`ruoyi-admin / ruoyi-framework / ruoyi-system / ruoyi-quartz / ruoyi-generator / ruoyi-common`
- ORM：`mybatis-spring-boot-starter 4.1.0`（由 `druid-spring-boot-4-starter` 传递引入），`@MapperScan("com.ruoyi.**.mapper")`，`mybatis-config.xml` 开启 `cacheEnabled/useGeneratedKeys/SLF4J`
- 分页：`pagehelper-spring-boot-starter 4.1.1` 依赖存在，但 **Java 代码零使用**（无 `PageHelper` 引用）
- 认证：`TokenService`（JWT + Redis 会话，`token.expireTime`）、`JwtAuthenticationTokenFilter`、`SecurityUtils`（`com.ruoyi.common.utils`）
- 用户表：`sys_user`（已按 P1 扩展 7 个 IM 字段）
- 配置：`application-druid.yml`（Druid 主从）、`application.yml`（`spring.data.redis`、`token`、`mybatis`）

### 2.3 核心差异矩阵

| 维度 | 旧 IM | 若依基座 | 迁移策略 |
|---|---|---|---|
| ORM | MyBatis-Plus 3.5.18（Boot4 starter） | 原生 MyBatis 4.1.0 | 统一到 MP（见 §3） |
| 分页 | MP 分页插件 | 无实际使用 | 统一 MP 分页 |
| 认证 | 自研 `JwtUtils` + 自研过滤器 | `TokenService` + 若依过滤器 | 切换到若依（见 §4） |
| 用户实体 | `ImUser` | `SysUser` | 业务代码改用 `SysUser`（见 §5） |
| 安全工具 | `com.ruoyi.im.util.SecurityUtils` | `com.ruoyi.common.utils.SecurityUtils` | 全量替换 import |
| 主键 | `im_user.id` | `sys_user.user_id` | P1 已保证同值，业务表零回填 |
| JSON | Jackson 3（Boot 4） | Jackson 3（Boot 4） | 无差异 |
| 语言 | Java 25 | Java 25 | 无差异 |

---

## 3. ORM 共存方案对比与定案

### 3.1 方案 A：统一到 MyBatis-Plus（推荐）

将基座 ORM 从原生 `mybatis-spring-boot-starter` 切换为 `mybatis-plus-spring-boot4-starter`，IM 与若依共用一套 ORM。

- 原理：MyBatis-Plus 是原生 MyBatis 的超集，`mybatis-plus-spring-boot4-starter` 内部基于 `mybatis-spring`，**原生 XML Mapper 无需改造即可继续使用**；若依 `@MapperScan("com.ruoyi.**.mapper")` 继续生效。
- 依赖处理：原生 `mybatis-spring-boot-starter` 由 `pagehelper-spring-boot-starter` 传递引入，需在 PageHelper 依赖上 `exclusion`，避免两个 starter 同时创建 `SqlSessionFactory` 造成冲突。
- 分页：**PageHelper 保留与 MP 共存**。若依 `BaseController.startPage()` / `PageUtils` 依赖 `com.github.pagehelper`，不可直接移除；PageHelper 拦截器只对 `startPage()` 后的查询生效，MP 分页只对传入 `IPage` 的查询生效，二者互不干扰。
- 配置迁移：`mybatis` 配置项（`type-aliases-package`、`mapper-locations`、`config-location`）迁移到 `mybatis-plus` 前缀下，语义不变；MP 自动配置不支持 `**` 通配，别名包显式列出。

| 优点 | 缺点 / 风险 |
|---|---|
| IM 代码 88 Mapper + 75 XML 零改造 | 动到基座 ORM，需回归若依既有功能 |
| 一套 ORM，长期维护成本最低 | MP 与原生 starter 的自动配置冲突需实测 |
| 若依原生 XML 兼容，理论上零改造 | 若依 `mybatis-config.xml` 设置需迁到 MP 配置 |

### 3.2 方案 B：IM 改原生 MyBatis

保留若依原生 MyBatis，把 IM 的 88 个 `BaseMapper` 接口改为原生 Mapper、61 个 `ServiceImpl` 重写、75 个 XML 改 `namespace`。

| 优点 | 缺点 / 风险 |
|---|---|
| 不动基座 ORM，基座零风险 | 改造面约 150 个文件，工作量与回归成本最高 |
| 技术栈与若依完全一致 | 迁移期长，易引入语义偏差 |

### 3.3 方案 C：双 ORM 独立数据源

IM 使用独立 `SqlSessionFactory` + 独立数据源，与若依原生 MyBatis 物理隔离。

| 优点 | 缺点 / 风险 |
|---|---|
| 两套 ORM 互不干扰 | 同库双数据源，事务、连接池翻倍 |
| 基座零改动 | 配置复杂，跨模块查询与事务边界不清，长期最难维护 |

### 3.4 定案

**采用方案 A**，POC（§9.1）已验证通过并定案。落地要点：
1. 删除若依手动 `MyBatisConfig`（手动 `SqlSessionFactory` 会屏蔽 MP 自动配置）；
2. 由 `ruoyi-framework` 的 `MybatisPlusConfig` 显式声明 `MybatisSqlSessionFactoryBean` + `GlobalConfig`（启用 SqlInjector）+ `MybatisPlusInterceptor`（分页），并保留若依 typeAliases/mapperLocations/configLocation 约定；
3. PageHelper 依赖保留（排除其传递的原生 starter，避免双 `SqlSessionFactory`）。

---

## 4. 认证体系改造

### 4.1 旧认证链路

```
登录: ImAuthController -> ImUserService -> 签发 JWT(JwtUtils) -> 返回 token
请求: JwtAuthenticationTokenFilter -> 解析 JWT -> 存入 SecurityContext
取用户: com.ruoyi.im.util.SecurityUtils.getUserId()
```

### 4.2 目标认证链路（若依）

```
登录: SysLoginController -> SysLoginService -> TokenService.createToken(LoginUser) -> Redis + JWT
请求: com.ruoyi.framework.security.filter.JwtAuthenticationTokenFilter -> TokenService.getLoginUser -> SecurityContext
取用户: com.ruoyi.common.utils.SecurityUtils.getUserId()
```

### 4.3 改造清单

| 旧类 | 处置 |
|---|---|
| `com.ruoyi.im.util.JwtUtils` | 删除（IM 无独立签发需求） |
| `com.ruoyi.im.util.SecurityUtils` | 删除，全量替换为 `com.ruoyi.common.utils.SecurityUtils` |
| `com.ruoyi.im.security.JwtAuthenticationTokenFilter` | 删除，改用若依过滤器 |
| `com.ruoyi.im.config.SecurityConfig` | 删除，改用若依 `SecurityConfig`（IM 接口加入放行/鉴权规则） |
| `ImAuthController` | 功能并入 `SysLoginController`；IM 扩展字段（签名/部门/职位/在线时间等）在登录响应与 `getInfo` 中返回 |
| 业务代码中 `SecurityUtils.getUserId()` / `getLoginUser()` | 仅改 import，调用不变 |

### 4.4 WebSocket 握手鉴权

- 旧：`ImWebSocketConfig` 握手阶段无独立鉴权（依赖连接后帧内 token）。
- 目标：`ImWebSocketConfig` 增加 `HandshakeInterceptor`，从握手参数 `token` 或 `Authorization` 头取 token，调用 `TokenService.getLoginUser` 校验；校验失败返回 401 并拒绝握手。
- 会话与用户绑定：`ImWebSocketEndpoint` 内以 `SecurityUtils.getUserId()` 或握手属性中的 userId 作为连接标识，保持旧有语义。

---

## 5. 用户模型适配（承接 P1）

- 旧 `ImUser` 字段已在 P1 全量并入 `sys_user`，业务表 `user_id` 与 `sys_user.user_id` 同值。
- 迁移时：
  - 删除 `com.ruoyi.im.domain.ImUser`、`ImUserMapper`、`ImUserService`（用户域）。
  - 旧代码中 `ImUserService` 的调用改为 `ISysUserService` / `SysUserMapper`（若依）或 IM 自有 XML（如需按 IM 语义查询）。
  - 字段语义映射沿用 P1：`gender(0/1/2)` → `sex('0'男/'1'女/'2'未知)`；`status(1/0)` → `status('0'/'1')`；`role` → `sys_user.role_id` + `sys_role`。
  - IM 扩展字段（signature/department/position/lastOnlineTime/birthday/userStatus/statusUpdateTime）通过 P1 扩展的 `SysUser` 字段读写。

---

## 6. 目标模块结构

```
ruoyi-im/                         # 新增业务模块
├── pom.xml                       # parent: ruoyi；deps: ruoyi-common, ruoyi-system, mybatis-plus, websocket, redis, hutool, sensitive-word, jsoup, zxing, springdoc
└── src/main/
    ├── java/com/ruoyi/im/
    │   ├── controller/           # 65
    │   ├── service/ + impl/      # 122
    │   ├── mapper/               # 88（去掉 ImUserMapper）
    │   ├── domain/               # 88（去掉 ImUser）
    │   ├── dto/ vo/              # 84 / 81
    │   ├── config/               # 保留 WebSocket/Redis/Jackson/Druid 中 IM 所需；Security 删除
    │   ├── security/             # 仅保留 IM 特有的 EntryPoint 适配（如需）
    │   ├── websocket/            # ImWebSocketEndpoint / WsFrame / Config
    │   ├── listener/             # Redis 监听
    │   ├── aspect/ annotation/ common/ constant/
    │   ├── schedule/             # 定时任务（迁移到若依 quartz 或由 IM 自持）
    │   └── exception/ util/      # util 中 JWT 相关删除
    └── resources/mapper/im/*.xml # 75
```

- 根 `pom.xml` `<modules>` 增加 `ruoyi-im`。
- `ruoyi-admin/pom.xml` 增加 `ruoyi-im` 依赖（ controller 需被 `@SpringBootApplication` 扫描，包根 `com.ruoyi` 已覆盖）。
- 包名保留 `com.ruoyi.im`：`@MapperScan("com.ruoyi.**.mapper")` 可覆盖 `com.ruoyi.im.mapper`，无需改动若依扫描配置。

---

## 7. 配置与数据源

- 删除旧 `application.yml`，配置并入若依：
  - 数据源：沿用 `application-druid.yml`（`master` 指向 IM 库；若 IM 与系统同库，直接用 `ry-vue`/IM 库，按实际库名统一）。
  - Redis：沿用 `spring.data.redis`。
  - 新增 IM 配置项（`application-im.yml` 或 `application.yml` 内 `im` 前缀）：上传根目录、敏感词开关、WebSocket 广播开关、JWT 兼容参数。
- 上传目录：旧 `uploads/` 迁到若依 `ruoyi-admin` 约定路径（`application.yml` 的 `profile`），并保留静态访问映射。
- 数据源事务：统一由若依 `DataSource` / `@Transactional`，不在 IM 模块另起数据源。

---

## 8. 分期实施计划

| 阶段 | 内容 | 交付物 | 验证 |
|---|---|---|---|
| P2.0 | ORM POC（方案 A） | 基座引入 MP + 若依回归 | 若依登录/用户列表通过 |
| P2.1 | 新建 `ruoyi-im` 骨架、迁移 domain/dto/vo/mapper/XML | 模块可编译 | `mvn -pl ruoyi-im -am compile` |
| P2.2 | 认证切换（删旧 JWT/Security，接若依 TokenService） | 登录/鉴权走若依 | 登录、401、getInfo |
| P2.3 | 用户域适配（ImUser→SysUser，业务调用改若依服务） | 用户相关接口可用 | 用户/资料/在线状态 |
| P2.4 | 消息/会话/群组/联系人核心迁移 | 核心 IM 接口可用 | 发消息、会话列表、群管理 |
| P2.5 | WebSocket 握手鉴权 + 广播 | 实时消息可用 | 双端消息互通 |
| P2.6 | 辅助域（邮件/日历/待办/审批/AI/搜索/文件/云盘/监控） | 辅助接口可用 | 逐域冒烟 |
| P2.7 | 修复 `sql/im.sql` 16 处 ALTER 缺陷；回归 | 数据库脚本可重复执行 | 干净库导入 + 全量启动 |

> 每阶段独立提交，编译/单测通过再进入下一阶段；不跨阶段大爆改。

---

## 9. 验证方案

### 9.1 ORM POC（P2.0）✅ 已通过

实际执行与结果：

| 步骤 | 结果 |
|---|---|
| 根 pom 引入 `mybatis-plus-spring-boot4-starter 3.5.18` + `jsqlparser-5.2` | ✅ |
| `ruoyi-common` 引入 MP starter；PageHelper 保留并 exclusion 原生 starter | ✅ 依赖树仅一套 mybatis-spring |
| 删除 `ruoyi-framework/config/MyBatisConfig.java` | ✅ 解除对 MP 自动配置的屏蔽 |
| 新增 `ruoyi-framework/config/MybatisPlusConfig.java`（FactoryBean + GlobalConfig + 分页插件） | ✅ BaseMapper 注入启用 |
| `application.yml`：`mybatis` → `mybatis-plus`，别名包显式化 | ✅ |
| 编译 / 打包 | ✅ `BUILD SUCCESS` |
| 启动（JDK 25 / Boot 4.1.2） | ✅ 10.5s 启动 |
| 若依 XML Mapper（登录 / getInfo / 用户列表 / 多角色聚合） | ✅ |
| MP Mapper 执行（临时测试，用后已删） | ✅ |

> 注：`BaseMapper` 内置方法（如 `selectById`）要求实体带 `@TableName/@TableId`。旧 IM 实体本就带 MP 注解，P2.1 迁移后可直接使用；若依实体（无 MP 注解）继续走 XML，不受影响。

### 9.2 功能验证

- 编译：`mvn clean compile -DskipTests`。
- 单测：`mvn test`（旧 32 个测试迁移后应可运行）。
- 启动：`RuoYiApplication`，端口 18080，Druid 控制台可访问。
- 接口冒烟：登录 → getInfo → 消息/会话/群组/联系人核心路径 → WebSocket 双端收发。
- 数据校验：`sys_user` 与旧 `im_user_bak_20261117` 行数一致；IM 业务表 `user_id` 可关联。

### 9.3 回归

- 若依既有功能：登录、系统管理（用户/角色/菜单/部门）、验证码、Druid、Swagger 全量回归。

---

## 10. 风险与回滚

| 风险 | 影响 | 应对 |
|---|---|---|
| MP 与原生 starter 自动配置冲突 | 基座无法启动 | P2.0 POC 前置；失败转方案 B |
| 若依 XML Mapper 在 MP 下行为差异（缓存/主键） | 系统功能异常 | POC 覆盖核心 mapper；保留 `mybatis-config.xml` 语义 |
| 认证切换导致 IM 前端 401 | 前端不可用 | 保留旧 token 解析兼容窗口，P3 前端同步切换 |
| WebSocket 握手改造引入连接失败 | 实时消息中断 | 握手拦截器灰度，失败回退旧握手 |
| 字段语义差异（sex/status/role） | 用户资料错误 | 沿用 P1 映射，迁移后逐字段核对 |
| 数据库脚本缺陷 | 干净库导入失败 | P2.7 修复并重复执行验证 |

**回滚策略**：每阶段独立提交（`git revert` 单阶段即可）；P2 全阶段通过前不执行 `im_user` 物理删除。

---

## 11. 待确认项

1. **ORM 定案**：方案 A（统一 MP，推荐）还是方案 B（IM 改原生）？默认按 A，POC 前置。
2. **IM 库与系统库是否同库**：同库则数据源统一；异库则需确认是否合并（影响 §7）。
3. **定时任务归属**：IM 定时任务放若依 `ruoyi-quartz` 还是 `ruoyi-im` 自持 `@Scheduled`（默认后者，减少跨模块耦合）。

---

*本设计基于 `archive/legacy-src/ruoyi-im-api` 与若依基座 master（Boot 4.1.2 / JDK 25）实测盘点，数量与类名取自实际代码统计。*
