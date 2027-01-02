<p align="center"><img src="docs/brand/banner.png" alt="心飞 IM · ITXINFEI IM" width="100%"/></p>

<h1 align="center">心飞 IM · itxinfei-im</h1>

<p align="center">
  <b>一套 IM 即时通讯加协同办公的服务端：消息、群组、审批、考勤、云盘、会议、公告在同一套上下文里</b><br/>
  基于 RuoYi-Vue 二次开发，后端 Spring Boot 4.0.10 / JDK 25；自有 IM 与协同办公模块以 AGPL-3.0 双许可发布
</p>

<p align="center">
  <b>GitHub Pages</b>　
  <a href="https://itxinfei-im.pages.dev/"><b>🌐 官网</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/admin/"><b>🖥 后台演示</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/app/"><b>📱 移动端</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/desktop/"><b>💻 桌面端</b></a>
</p>

<p align="center">
  <b>Cloudflare Pages</b>　
  <a href="https://itxinfei-im.pages.dev/"><b>🌐 官网</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/admin/"><b>🖥 后台演示</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/app/"><b>📱 移动端</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/desktop/"><b>💻 桌面端</b></a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-im" target="_blank">Gitee</a> ·
  <a href="https://github.com/itxinfei/itxinfei-im" target="_blank">GitHub</a> ·
  <a href="https://gitee.com/itxinfei/itxinfei-im/releases">版本发布</a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-im/stargazers"><img src="https://gitee.com/itxinfei/itxinfei-im/badge/star.svg?theme=gvp" alt="star"></a>
  <a href="https://gitee.com/itxinfei/itxinfei-im/members"><img src="https://gitee.com/itxinfei/itxinfei-im/badge/fork.svg?theme=gvp" alt="fork"></a>
</p>

<p align="center">
  <img src="docs/badges/jdk.svg" alt="Java 25"/>
  <img src="docs/badges/spring-boot.svg" alt="Spring Boot 4.0.10"/>
  <img src="docs/badges/license.svg" alt="License AGPL-3.0"/>
</p>

<p align="center"><b>简体中文</b> · <a href="README.en.md">English</a></p>

<p align="center"><sub>演示站为静态 mock 数据，不对接真实后端；入口访问码 <code>itxinfei</code>（Cloudflare 与 GitHub Pages 一致），演示账号 <code>admin / 123456</code> 已预填。完整后端需按「快速启动」本地部署；桌面端为 Electron 外壳、加载 Web 前端。GitHub Pages 为备用镜像。</sub></p>

---

## 60 秒看懂

心飞 IM 是一套面向**企业内部沟通与协同办公**的开源工程：在 RuoYi-Vue 通用后台底座上，自研了即时通讯（会话、消息、群组）与协同办公（审批、考勤、云盘、会议、公告）模块，让「沟通」和「办公流程」落在同一套用户、组织与权限上下文里，而不是两套割裂系统。

| 你关心的 | 心飞 IM 怎么解 |
| --- | --- |
| IM 与 OA 各用一套账号、数据不通 | 同一套用户 / 组织 / 权限体系，消息与审批、考勤、云盘共用上下文 |
| 只想要后台管理，不要重客户端 | 提供管理后台、IM Web 端、UniApp 移动端与 Electron 桌面端多端形态 |
| 开源协议与商用边界不清 | 默认 AGPL-3.0，另提供商业双许可（见 [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md)） |
| 演示站能不能直接点进去看 | 静态 mock 演示站，访问码 `itxinfei`、`admin / 123456` 预填，无需后端 |

> 本项目为学习与二次开发参考工程；演示数据均为虚构，真实即时通讯、会议与云盘能力需部署后端及中间件并完成联调。

## 三条主线

1. **即时通讯主线**：会话与消息、群组、通讯录、公告等 IM 基础能力，消息与组织架构、权限体系打通。
2. **协同办公主线**：审批流程、考勤、云盘文件、会议、公告等办公模块，复用同一套用户与权限模型。
3. **多端交付主线**：管理后台（Vue 3 + Vite + TS）、IM Web 客户端（Vue 3 + Element Plus + Vuex）、UniApp 移动端（H5 / App / 小程序）、Electron 桌面端外壳，外加静态演示站与 GitHub Pages / Cloudflare Pages 双轨发布。

## 关键数字

以下为 2026-12-19 在本机对当前工作区的**结构与版本统计**（排除 `target/`、`node_modules/`；非压测数据）：

- **后端**：根 POM 聚合 **7 个 Maven 模块**（admin / framework / system / quartz / generator / common / im），约 **1500 个 Java 文件**（含 `archive/legacy-src` 历史归档，当前构建以 admin 聚合的 7 个模块为准）；当前唯一 `@SpringBootApplication` 启动类为 `itxinfei-im-admin` 的 `ImApplication`，controller / mapper 目录 Java 约 **186 / 196** 个（含归档目录，仅供规模参考）。
- **数据库脚本**：`sql/` 下 **15 个 `.sql` 文件**，合计约 **520 张 `CREATE TABLE`**、**25717 条 `INSERT`**（含 RuoYi 基础库、IM / 协同业务库、Quartz 表与 `migration/` 增量迁移）。
- **前端工程**：**5 个 `package.json`** —— 管理后台 `itxinfei-im-admin-ui`、IM Web 端 `itxinfei-im-web`、移动 UniApp `itxinfei-im-uniapp`、Electron 桌面端 `electron`，以及文档站工具链 `docs`；`.nvmrc` 锁定 **24.16.0**。
- **演示与素材**：`docs/demo/` 提供 **admin / app / desktop 三端**静态演示，`docs/screenshots/` 附 **4 张**截图，`docs/badges/` 提供本地技术徽章。
- **技术基线**：Spring Boot **4.0.10** / JDK **25** / MyBatis-Plus **3.5.18.1** / MySQL **8.4.13** / Redis **8.10.3**。

## 为什么选它

- **IM 与协同办公同上下文**：消息、群组、审批、考勤、云盘、会议、公告共用 RuoYi 的用户、角色、菜单与组织体系，避免沟通工具和办公系统各建一套账号。
- **多端形态齐全**：管理后台、IM Web、UniApp 移动多端、Electron 桌面外壳覆盖常见企业沟通场景；桌面端复用 Web 前端，维护成本低。
- **底座成熟、业务自研**：沿用 RuoYi-Vue 的用户 / 角色 / 菜单 / 字典 / 定时任务 / 代码生成等通用能力，自研 IM 与协同办公模块聚焦业务差异。
- **新基线工程化**：Spring Boot 4.0.10 + JDK 25 + MyBatis-Plus 3.5.18.1，前端 Vue 3.5 + Vite 8 + TypeScript 6，配套中间件 compose、CF Pages 演示部署与完整文档目录（技术文档 / 架构设计 / 需求文档）。
- **许可路径清晰**：默认 AGPL-3.0 开源，同时提供商业双许可，闭源商用与交付可走 [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md) 约定的授权路径。

## 界面预览

在线演示站为静态 mock 数据（`docs/demo/`），不对接真实后端；仓库 `docs/screenshots/` 附有演示截图，可在 `docs/screenshots/` 目录查看。

- 管理后台：[GitHub Pages](https://itxinfei-im.pages.dev/demo/admin/) · [Cloudflare](https://itxinfei-im.pages.dev/demo/admin/)
- 移动端：[GitHub Pages](https://itxinfei-im.pages.dev/demo/app/) · [Cloudflare](https://itxinfei-im.pages.dev/demo/app/)
- 桌面端：[GitHub Pages](https://itxinfei-im.pages.dev/demo/desktop/) · [Cloudflare](https://itxinfei-im.pages.dev/demo/desktop/)

> 演示站访问码统一为 `itxinfei`，演示账号 `admin / 123456` 已预填；桌面端演示为 Web 页面形态，真实 Electron 安装包需按「快速启动」构建。

## 系统架构

工程为「**RuoYi-Vue 单体多模块 + 多前端**」形态：后端由 `itxinfei-im-admin` 聚合启动，IM 与协同业务放在 `itxinfei-im-im` 模块，通用能力复用 framework / system / common / quartz / generator。

```text
itxinfei-im/
├── itxinfei-im-admin          主启动入口（ImApplication，端口 8080）与 Web 层
├── itxinfei-im-framework      安全、配置、拦截器等框架能力
├── itxinfei-im-system         用户 / 角色 / 菜单 / 字典等系统管理
├── itxinfei-im-im             自研 IM 与协同办公业务模块（消息/群组/审批/考勤/云盘/会议/公告）
├── itxinfei-im-quartz         定时任务
├── itxinfei-im-generator      代码生成
├── itxinfei-im-common         通用工具与基础实体
├── itxinfei-im-admin-ui       管理后台前端（Vue3 + Vite + TS，dev 5180）
├── itxinfei-im-web            IM Web 客户端（Vue3 + Element Plus + Vuex，dev 5173）
├── itxinfei-im-uniapp         移动端（UniApp + Vue3，H5 / App / 小程序）
├── electron                   Electron 桌面外壳（加载 itxinfei-im-web 构建产物）
├── docs/                      演示站、截图、徽章、技术/架构/需求文档与商业方案
└── deploy/middleware         中间件 docker-compose
```

- **后端形态**：Spring Boot 单体（根 POM 未引入 Spring Cloud），`itxinfei-im-admin` 为唯一当前启动类，默认端口 **8080**、`context-path: /`，激活 `druid` profile（`application-druid.yml` 配置数据源）。
- **运行态中间件**：`application.yml` 的健康检查清单包含 MySQL 8.4、Redis 8.10、RabbitMQ 4.4、RustFS（S3，9000）、Elasticsearch 9.5 / Kibana 5.6 等探测项；清单中另列 Nacos 探测，但本工程为 Boot 单体、未引入 Spring Cloud，实际依赖以各模块 `pom.xml` 与部署环境为准，可按业务裁剪。
- **多端关系**：管理后台与 IM Web 是两个独立前端工程；移动端为 UniApp；Electron 桌面端通过 `build:web` 复用 `itxinfei-im-web` 的产物，再用 electron-builder 打包。
- **演示部署**：`docs/demo/` 为纯静态站，由 `.github/workflows/deploy-cf-pages.yml` 部署到 GitHub Pages / Cloudflare Pages。

## 技术栈

| 类别 | 选型（以仓库 `pom.xml` / `package.json` 实测为准） |
| --- | --- |
| 后端框架 | Spring Boot **4.0.10**、JDK **25**、Maven 多模块（7 模块） |
| 底座 | RuoYi-Vue 二次开发（上游版权与许可见 [NOTICE](NOTICE)） |
| ORM | MyBatis-Plus **3.5.18.1** |
| 安全 / 令牌 | 沿用 RuoYi-Vue 安全体系，JWT 令牌（具体依赖以 `pom.xml` 为准） |
| 数据库 | MySQL **8.4.13**（Druid 连接池，`druid` profile） |
| 缓存 / 消息 / 存储 / 搜索 | Redis **8.10.3**、RabbitMQ **4.4.1**、RustFS（S3 兼容）、Elasticsearch **9.5.7** / Kibana |
| 管理后台前端 | Vue **3.5.46**、Vite **8.4.1**、TypeScript **6.0.3**、vue-router **5.6.0**（轻量工程，未依赖 Element Plus，dev 端口 **5180**） |
| IM Web 前端 | Vue **3.5.46**、Element Plus **2.14.9**、Vuex **4.1.0**、vue-router **5.6.0**、axios（dev 端口 **5173**） |
| 移动端 | UniApp（`@dcloudio/uni-app` 3.0.0-alpha）+ Vue **3.4.x**，支持 H5 / App / 微信小程序等 |
| 桌面端 | Electron 外壳 + electron-builder，加载 `itxinfei-im-web` 构建产物 |
| 前端运行时 | Node **24.16.0**（`.nvmrc` 锁定，写全版本号） |
| 演示与部署 | 静态 mock 演示站、GitHub Pages + Cloudflare Pages、中间件 compose |

> 版本基线与仓库约定见 [AGENTS.md](AGENTS.md)；中间件运行版本以 `部署手册-中间件与数据.md` §2 与 192.168.20.88 实测为准。

## 快速启动

### 1. 环境准备

- JDK **25**、Maven 3.9+、Node.js **24.16.0**（前端）、MySQL **8.4.13**、Redis **8.10.3**；按业务需要准备 RabbitMQ、RustFS、Elasticsearch 等。
- 中间件可参考 `deploy/middleware/docker-compose.yml`（仓内编排为开发用途，镜像版本以部署手册与实际环境为准）。

### 2. 初始化数据库

- 建库脚本位于 `sql/`：RuoYi 基础库与 IM / 协同业务库（如 `ry-vue-full.sql`、`im.sql`、`im_fixed.sql`、`quartz.sql` 等），增量变更见 `sql/migration/`。
- 建议先导入全量基础脚本，再按 `sql/migration/` 中的时间顺序执行增量；具体库名、字符集与导入顺序以 `docs/技术文档/` 与脚本头部说明为准。`im.sql` 与 `im_fixed.sql` 内容相近，不要重复导入，优先以全量脚本 + 迁移脚本为准。
- 全量脚本自带演示数据（虚构员工、机器人账号、演示会话 / 消息 / 审批 / 邮件等）。**正式交付前请按 [docs/wiki/数据库演示数据清理.md](docs/wiki/数据库演示数据清理.md) 清库**，一键清空演示数据，只保留表结构与 admin 账号；脚本幂等，可重复执行。

### 3. 配置并启动后端

- 修改 `itxinfei-im-admin/src/main/resources/application.yml` 与 `application-druid.yml` 中的数据源、Redis、RabbitMQ、对象存储、ES 等连接信息（默认端口 **8080**、`context-path: /`、`active: druid`）。
- 对象存储（RustFS，S3）凭据默认是占位值 `change-me`，必须用环境变量 `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` 注入真实凭据，否则上传能成功但换取访问地址（预签名）会失败、聊天图片变成裂图。桶名固定为 `itxinfei-im`；**改名 / 换桶必须同步迁移旧桶对象**（2026-12-12 更名时漏迁，历史图片直到 2026-01-02 才从旧桶 `xfim` 复制恢复），只改配置不改数据会让老文件全部 404。旧桶 `xfim`（32 个对象，2026-01-02 已全量复制到 `itxinfei-im`）**保留作历史备份，勿再写入、勿直接删除**。
- 编译与启动：

```bash
# 编译（本机 2026-12-19 实测 mvn -DskipTests compile，EXIT=0）
mvn -f pom.xml -DskipTests compile

# 打包并运行主服务
mvn clean package -DskipTests
java -jar itxinfei-im-admin/target/itxinfei-im-admin.jar
```

也可在 IDE 中运行 `itxinfei-im-admin` 的 `ImApplication`。

### 4. 启动前端

```bash
# 管理后台（轻量 Vue3 + Vite + TS，dev 5180）
cd itxinfei-im-admin-ui
npm install
npm run dev

# IM Web 客户端（Vue3 + Element Plus + Vuex，dev 5173）
cd itxinfei-im-web
npm install
npm run dev

# 移动端 H5（UniApp）
cd itxinfei-im-uniapp
npm install
npm run dev:h5

# Electron 桌面端（先构建 Web 产物，再启动外壳）
cd electron
npm install
npm run build:web
npm start
```

各前端开发服务器端口与代理目标以对应 `vite.config.*` 为准（admin-ui 为 5180、im-web 为 5173）。

### 5. 访问在线演示（无需本地后端）

打开 [GitHub Pages 演示站](https://itxinfei-im.pages.dev/) 或 [Cloudflare 镜像](https://itxinfei-im.pages.dev/)，输入访问码 `itxinfei`，使用 `admin / 123456` 登录 admin / app / desktop 各端。演示站为静态 mock，不连接本地后端。

## 文档与资源

- [项目官网（GitHub Pages）](https://itxinfei-im.pages.dev/) · [Cloudflare 镜像](https://itxinfei-im.pages.dev/)
- [docs/技术文档/](docs/技术文档/)、[docs/架构设计/](docs/架构设计/)、[docs/需求文档/](docs/需求文档/)：后端与业务设计资料。
- [docs/demo/](docs/demo/)：admin / app / desktop 三端静态演示站源码。
- [docs/screenshots/](docs/screenshots/)：演示截图；[docs/badges/](docs/badges/)：本地技术徽章。
- [docs/paid/](docs/paid/)：商业交付方案目录。
- [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md)：商业双许可说明；[NOTICE](NOTICE)：RuoYi-Vue 上游版权归属。
- [DESIGN.md](DESIGN.md)：前端设计约定；[AGENTS.md](AGENTS.md)：仓库协作与版本约定。
- [README.en.md](README.en.md)：English README；[CHANGELOG.md](CHANGELOG.md)：版本变更。
- 仓库：[Gitee](https://gitee.com/itxinfei/itxinfei-im) · [GitHub](https://github.com/itxinfei/itxinfei-im) · [Releases](https://gitee.com/itxinfei/itxinfei-im/releases)。

- [17-接口与入口清单.md](docs/17-接口与入口清单.md)
- [33-API接口设计.md](docs/33-API接口设计.md)
- [50-部署指南.md](docs/50-部署指南.md)
- [77-虚拟机中间件部署实测.md](docs/77-虚拟机中间件部署实测.md)
- [java-api-optimization-report.md](docs/java-api-optimization-report.md)
- [01-系统上下文与部署架构.md](docs/架构设计/01-系统上下文与部署架构.md)
- [06-RESTful-API设计.md](docs/架构设计/06-RESTful-API设计.md)
- [10-Docker部署与DevOps.md](docs/架构设计/10-Docker部署与DevOps.md)
- [12-API完整请求响应JSON示例.md](docs/架构设计/12-API完整请求响应JSON示例.md)
- [16-部署与环境搭建.md](docs/需求文档/16-部署与环境搭建.md)
- [24-RESTful_API_端点清单.md](docs/需求文档/24-RESTful_API_端点清单.md)
- [26-信创部署验证清单.md](docs/需求文档/26-信创部署验证清单.md)

## 边界与限制

- **演示为静态 mock**：IM 实时消息、群组、会议、云盘、审批流等在演示站均由模拟数据驱动；真实能力需部署后端、MySQL / Redis / RabbitMQ / ES / RustFS 等中间件并完成客户端联调。
- **无压测报告**：本 README 数字为结构与版本统计，不是性能或容量结论；长连接、消息吞吐与会议并发需按实际部署压测。
- **AGPL 合规边界**：默认 AGPL-3.0 许可下，通过网络提供服务也需向用户提供对应源代码；若需闭源商用、二次分发或作为自有交付，应按 [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md) 取得商业授权。本仓包含 RuoYi-Vue 上游代码，其版权与许可继续有效（见 [NOTICE](NOTICE)）。
- **桌面端是外壳而非原生重写**：Electron 端加载 `itxinfei-im-web` 构建产物，能力受 Web 技术栈与 Electron 主进程桥接限制。
- **历史归档不参与构建**：`archive/legacy-src/` 内为旧版源码与历史启动类，当前 Maven 构建以根 POM 聚合的 7 个模块为准。
- 仓内 `deploy/middleware/docker-compose.yml` 为开发编排，示例口令（如 RabbitMQ 管理台 `xf/123456`）与镜像版本仅供本地参考，生产部署必须更换默认密钥 / 口令，并以 `部署手册-中间件与数据.md` 与 192.168.20.88 实测为准。

## 开源版与商业交付

- 本仓默认以 **AGPL-3.0** 开源（见 [LICENSE](LICENSE)），并采用**双许可**：在 AGPL 之外，可按 [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md) 约定获得商业许可，用于闭源商用、定制交付或代运维。
- 若需要在开源版基础上提供部署上线、按业务定制、IM / 协同办公模块改造或整体交付，可联系 [itxinfei@gmail.com](mailto:itxinfei@gmail.com) 获取方案与报价；商业方案素材见 [docs/paid/](docs/paid/)。

## 授权与联系

- 默认开源协议：[AGPL-3.0](LICENSE)；商业许可：[LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md)；上游归属：[NOTICE](NOTICE)。
- 作者：心飞为你飞（itxinfei）。
- 邮箱：[itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- Gitee：[gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub：[github.com/itxinfei](https://github.com/itxinfei)
- 技术问题、Bug 反馈、合作与闭源商用授权，均可通过邮箱联系。

## 常见问题（FAQ）

**1. 演示站怎么进？**
访问 [GitHub Pages](https://itxinfei-im.pages.dev/) 或 [Cloudflare 镜像](https://itxinfei-im.pages.dev/)，输入访问码 `itxinfei`，使用 `admin / 123456` 登录；演示数据为静态 mock，刷新后恢复初始状态。

**2. `itxinfei-im-admin-ui` 和 `itxinfei-im-web` 有什么区别？**
前者是**管理后台**工程（Vue 3 + Vite + TypeScript，dev 端口 5180，轻量、未依赖 Element Plus）；后者是 **IM Web 客户端**（Vue 3 + Element Plus + Vuex，dev 端口 5173）。两者独立构建、分别部署。

**3. 桌面端怎么运行？**
`electron/` 是 Electron 外壳，先在 `itxinfei-im-web` 执行 `npm run build`（或在 `electron` 目录执行 `npm run build:web`），再 `npm start` 启动；`npm run dist:win` 可通过 electron-builder 产出 Windows 安装包。

**4. 后端启动端口与 profile？**
主服务 `itxinfei-im-admin` 默认端口 **8080**、`context-path: /`，激活 `druid` profile；数据源、Redis、RabbitMQ 等连接在 `application.yml` / `application-druid.yml` 中配置，启动前需确保对应中间件可达。

**5. 数据库脚本怎么导入？**
`sql/` 含 RuoYi 基础库与 IM / 协同业务库，建议先导入全量脚本（如 `ry-vue-full.sql`），再按 `sql/migration/` 时间顺序执行增量；`im.sql` 与 `im_fixed.sql` 内容相近，避免重复导入，具体以 `docs/技术文档/` 为准。全量脚本自带演示数据，正式交付前按 [docs/wiki/数据库演示数据清理.md](docs/wiki/数据库演示数据清理.md) 清除（只留表结构与 admin 账号，幂等可重复）。

**6. AGPL-3.0 和商业许可怎么选？**
若你的使用符合 AGPL 开源要求（包括通过网络提供服务时开放完整源码），可直接使用 AGPL 版本；若需要闭源商用、不公开衍生作品源码或作为自有交付，应联系作者取得商业许可，详见 [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md)。

## 参与贡献

欢迎提交 Issue 与 Pull Request。提交前请阅读：

- [CONTRIBUTING.md](CONTRIBUTING.md)：贡献流程与提交规范；
- [SECURITY.md](SECURITY.md)：安全问题披露方式；
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)：社区行为约定；
- [CHANGELOG.md](CHANGELOG.md)：版本变更记录；
- [AGENTS.md](AGENTS.md)：仓库结构、版本基线与协作约定。

所有仓库主分支统一为 `master`；提交邮箱使用 `itxinfei@gmail.com`。提交代码前请确保本地编译通过（`mvn -DskipTests compile`），并避免提交 `target/`、`node_modules/`、`dist/` 等构建产物。