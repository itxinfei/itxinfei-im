<p align="center"><img src="docs/brand/banner.png" alt="心飞 IM · ITXINFEI IM" width="100%"/></p>

<h1 align="center">心飞 IM</h1>

<p align="center">
  <b>一套 IM 加协同办公的服务端：消息、审批、考勤、云盘、会议在同一个上下文里</b><br/>
  基于 RuoYi-Vue 二次开发，后端 Spring Boot 4.0.10 / JDK 25；自有 IM 与协同办公模块以 AGPL-3.0 双许可发布
</p>

<p align="center">
  <b>GitHub Pages</b>　
  <a href="https://itxinfei.github.io/itxinfei-im/"><b>🌐 官网</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/admin/"><b>🖥 后台演示</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/app/"><b>📱 移动端</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/desktop/"><b>💻 桌面端</b></a>
</p>

<p align="center">
  <b>Cloudflare</b>　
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
  <img src="https://img.shields.io/badge/license-AGPL--3.0-blue.svg" alt="License AGPL-3.0"/>
</p>

<p align="center"><b>简体中文</b> · <a href="README.en.md">English</a></p>

<p align="center"><sub>演示站为静态 mock 数据，不对接真实后端；入口访问码 <code>itxinfei</code>（Cloudflare 与 GitHub Pages 一致），演示账号 <code>admin / 123456</code> 已预填。完整后端需按「快速开始」本地部署；桌面端为 Electron 外壳、加载 Web 前端。GitHub Pages 为备用镜像。</sub></p>

<p align="center">
  <a href="#一这是什么">这是什么</a> ·
  <a href="#二能力矩阵">能力</a> ·
  <a href="#三技术架构">架构</a> ·
  <a href="#四快速开始">快速开始</a> ·
  <a href="#七常见问题">常见问题</a> ·
  <a href="https://gitee.com/itxinfei/itxinfei-im/releases">版本发布</a>
</p>

---

## 一、这是什么

一套 IM 加协同办公的服务端。消息、群组是底子，上面长着审批、考勤、云盘、视频会议、工作汇报这些日常要用的东西。

市面上做 IM 的开源方案不少，多数停在"能发消息"就收工了。真实的企业沟通不是这样的：一条消息经常要把人拉进一个审批、约一个会议室、扔一个文件进去、再补一句语音说明。这些动作散在五个系统里，最后所有人都回到微信群里发 Excel。

itxinfei-im 的出发点就是把它们塞进同一个上下文。后端目前铺开 66 个控制器。

## 60 秒看懂：痛点 → 系统怎么解

| 你关心的 | itxinfei-im 怎么解 |
| --- | --- |
| 消息、审批、考勤、云盘、会议散在五个系统 | 塞进同一个上下文，一条消息可拉起审批、约会议、挂文件 |
| 团队沟通最后都回到群里发 Excel | 审批、汇报、考勤在 IM 上下文里直接完成 |
| 实时消息多实例部署难扩展 | WebSocket + Redis 订阅广播，加节点即可横向扩 |
| 企业要自托管、不想按连接数付费 | 开源服务端，自己部署，无连接数授权 |

## 二、能力矩阵

### 1、沟通

- **单聊 / 群聊** —— 一对一会话与多人群聊，成员可增删
- **已读回执** —— 消息发出后能看到谁读了
- **消息引用** —— 回复时带上原文片段，不在时间线里断章
- **编辑历史** —— 消息改过什么，前后版本可查
- **收藏与标记** —— 重要消息打标，稍后统一看
- **表情回应** —— 不占消息流的轻量回应
- **@提醒** —— 群里定向提醒到人
- **敏感词过滤** —— 入库前拦截，词表可配置
- **全局搜索** —— 跨会话检索历史消息
- **会话置顶** —— 高频会话钉在列表顶部

### 2、群组

- **建群与成员管理** —— 创建、邀请、移除、退群
- **群公告** —— 全员可见的固定信息
- **群文件** —— 群内共享文件区
- **群禁言** —— 全员或指定成员静音
- **群机器人** —— Webhook 接入，外部系统往群里推消息
- **外部联系人** —— 跨组织沟通，不要求对方是同事

### 3、办公

- **审批** —— 模板、节点、表单数据、审批记录，流程可配
- **考勤** —— 班次、排班、打卡组、节假日、统计
- **任务与待办** —— 分派、跟踪、闭环
- **工作汇报** —— 日报周报，可抄送
- **日程** —— 个人与团队日程
- **公告** —— 全员通知，带评论与点赞

### 4、协作

- **云盘** —— 个人与团队文件空间
- **文档与协作** —— 在线文档，支持多人协作
- **邮件** —— 站内邮件
- **会议室预定** —— 按时间段占用
- **视频会议 / 视频通话** —— 会议与一对一通话

### 5、文件与辅助

- **分片上传** —— 大文件切片上传
- **文件预览** —— 常见格式直接查看
- **URL 元数据抓取** —— 粘贴链接自动带出标题与摘要
- **语音转写 / 消息翻译** —— 语音转文字，跨语言会话
- **审计日志 / 操作统计 / 数据备份** —— 运维与合规面
- **AI 能力** —— 预留接入点

### 6、底座

用户、角色、菜单、字典、部门、定时任务、代码生成，来自 RuoYi-Vue，沿用不动。

## 三、技术架构

```
itxinfei-im/
├── itxinfei-im-admin          启动入口、Web 层
├── itxinfei-im-im             业务核心：66 个控制器 + 领域模型 + WebSocket
├── itxinfei-im-framework      安全、拦截器、全局配置
├── itxinfei-im-system         系统管理
├── itxinfei-im-common         通用能力
├── itxinfei-im-quartz         定时任务
└── itxinfei-im-generator      代码生成
```

实时消息走 WebSocket（`ImWebSocketEndpoint`），多实例之间用 Redis 订阅广播（`WebSocketRedisListenerConfig`）——单机扛得住小团队，要横向扩就加节点，不需要改代码。

| 层 | 选型 |
|---|---|
| JDK | 25 |
| 框架 | Spring Boot 4.0.10 |
| 认证 | Spring Security + JWT |
| ORM | MyBatis-Plus |
| 连接池 | Druid |
| 缓存 / 广播 | Redis |
| 调度 | Quartz |
| 实时通道 | WebSocket |

> 版本基线（2026-11-24 冻结）：后端 Spring Boot **4.0.10** / JDK 25。**禁止回退到 4.1.1/4.1.2**，也禁止擅自改到 4.2.x（4.2.0 刚 GA、Spring Cloud 2026.0 仍 RC）。详细基线见 docs/需求文档/21-前后端组件与技术锁定清单.md §2.1（该 docs/ 目录当前未纳入版本库）。

## 关键数字

以下数字来自本 README 结构描述与技术栈表，可核对（结构统计，非压测数据）：

- 业务核心 **66 个控制器**
- **7** 个后端模块（admin / im / framework / system / common / quartz / generator）
- 实时通道 **WebSocket** + **Redis** 广播；技术基线 **Spring Boot 4.0.10 / JDK 25**

## 四、快速开始

1. 准备 JDK 25、MySQL 8、Redis
2. 执行 `sql/` 下的建库脚本
3. 改配置，打包启动

```bash
mvn clean package -DskipTests
java -jar itxinfei-im-admin/target/itxinfei-im-admin.jar
```

数据库和 Redis 在 `itxinfei-im-admin/src/main/resources/application.yml`，数据源细节在 `application-druid.yml`，建库脚本在 `sql/`。

## 五、目录说明

| 路径 | 内容 |
|---|---|
| `docs/`、`doc/`、`prototype/`、`design-artifacts/` | 需求、接口与原型资料，本地保留，不入库 |
| `archive/legacy-src/` | 改造前旧源码，仅作对照，不参与构建 |
| `electron/` | PC 客户端外壳，加载 `itxinfei-im-web/dist` |

## 六、现状

后端接口和领域模型已经铺开，前端还停在原型阶段——设计稿放在本地 `prototype/` 和 `design-artifacts/` 目录（不入库），界面正在按稿推进。

说清楚这一点，是因为仓库里能看到大量表和接口，容易误以为整套已经能上线。能用的是后端，界面还在做。

## 七、常见问题

**1、启动就退出，日志提示数据源初始化失败**

十有八九是库还没建。先执行 `sql/` 下的脚本，再确认 `application-druid.yml` 里的地址、库名、账号对得上。MySQL 8 连接串记得带时区参数，不然启动时会因为 serverTimezone 报错。

**2、登录拿不到 token**

Redis 没起来。认证信息落在 Redis 里，缓存不可用时会静默失败，表现就是登录接口返回 200 但没 token。

**3、WebSocket 连不上，或者连上就断**

两个方向查：一是反向代理没转发升级头（`Upgrade` / `Connection`），二是跨域配置没放行。本地直连后端端口能通、过 Nginx 就不通，基本是前者。

**4、多实例部署后，A 节点发的消息 B 节点收不到**

Redis 广播没生效。`WebSocketRedisListenerConfig` 依赖 Redis 的发布订阅，几个实例必须连同一个 Redis，且频道名一致。

**5、JDK 版本要求**

必须 25。低版本会在编译期就失败，报的是 class file version 不匹配。

## 八、路线图

- **M1（当前）**：后端能力铺开，领域模型与接口成型
- **M2**：前端原型转正式界面，跑通单聊、群聊、审批、考勤四条主链路
- **M3**：多端接入（小程序、桌面端），消息漫游与离线推送
- **M4**：音视频增强、AI 能力落地

没有具体日期。这是个副业项目，排期按空闲时间走，写死时间只会变成空头承诺。

## 界面截图

> 以下为仓库自带在线演示站（`docs/demo/`，静态演示数据，不对接真实后端）的真实运行截图，2026-12-15 用 Chrome 实拍，未做修饰。

<div align="center">
<img src="docs/screenshots/demo-admin-01.png" alt="管理后台 · 工作台" width="100%">
</div>

<p align="center"><sub>管理后台 · 工作台</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-02.png" alt="管理后台 · 用户管理" width="100%">
</div>

<p align="center"><sub>管理后台 · 用户管理</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-03.png" alt="管理后台 · 群组管理" width="100%">
</div>

<p align="center"><sub>管理后台 · 群组管理</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-04.png" alt="管理后台 · 内容安全" width="100%">
</div>

<p align="center"><sub>管理后台 · 内容安全</sub></p>

<div align="center">
<img src="docs/site/shots/admin.png" alt="配置中心" width="100%">
</div>

<p align="center"><sub>配置中心</sub></p>

<div align="center">
<img src="docs/site/shots/workbench.png" alt="工作台" width="100%">
</div>

<p align="center"><sub>工作台</sub></p>

<div align="center">
<img src="docs/site/shots/calendar.png" alt="日程" width="100%">
</div>

<p align="center"><sub>日程</sub></p>

## 边界与限制

- 在线演示为 mock 数据；音视频会议、云盘等能力依赖外部服务与配置，仓库不含真实密钥。
- 未附压测报告与性能数字；上文数字是结构统计，不是并发/承载能力数据。
- 这是副业项目，排期按空闲时间走（见路线图），不承诺交付日期。
- 项目用于学习与二次开发参考，生产部署前需自行完成安全审计。

## 九、参与贡献

欢迎提 Issue 和 PR，规则见 [CONTRIBUTING.md](CONTRIBUTING.md)，安全策略见 [SECURITY.md](SECURITY.md)，版本变更见 [CHANGELOG.md](CHANGELOG.md)。

## 十、开源协议

自有代码采用 **AGPL-3.0**（OSI 认证的开源协议，全文见 [LICENSE](./LICENSE)），采用双许可：

| 项 | 内容 |
|---|---|
| 免费范围 | 个人学习、研究、教学、毕业设计；公司内部使用；对外提供服务并公开修改后的源码 |
| 开源义务 | 通过网络向用户提供服务时，须按 AGPL-3.0 第 13 条提供修改后的完整源码 |
| 商业许可 | 闭源商用（私有化交付、二次开发转售、闭源 SaaS）需购买商业许可，见 [LICENSE-COMMERCIAL.md](./LICENSE-COMMERCIAL.md) |
| 变更说明 | 2026-12-02 起由 BUSL-1.1 改为 AGPL-3.0；此前发布的版本仍按当时的 BUSL-1.1 授权 |

## 十一、来源与归属

基于 RuoYi-Vue（MIT，Copyright (c) 2018 RuoYi）二次开发，包名由 `com.ruoyi` 迁至 `com.itxinfei`，模块统一 `itxinfei-im-` 前缀。RuoYi 原始代码继续适用其 MIT 许可，归属声明见 [NOTICE](NOTICE)。即时通讯与协同办公模块为原创开发，以 AGPL-3.0 授权；AGPL 的开源义务不追溯至 RuoYi 的 MIT 部分。

## 十二、交流

作者：心飞为你飞（itxinfei）

<p align="center">
  <a href="https://qm.qq.com/cgi-bin/qm/qr?k=0&group_code=661543188"><img src="https://img.shields.io/badge/QQ%E7%BE%A4-661543188-blue.svg?logo=tencentqq&logoColor=white" alt="QQ群"></a>
  <a href="mailto:itxinfei@gmail.com"><img src="https://img.shields.io/badge/email-itxinfei%40gmail.com-orange.svg" alt="email"></a>
</p>

## 联系

技术问题、bug 反馈、合作与闭源商用授权，都可以直接找我：

- 邮箱：[itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ：747011882 · QQ 群：[661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- 微信公众号：心飞为你飞 · 扫码关注
  <img src="wechat-qr.jpg" alt="心飞为你飞 公众号二维码" width="160">
- Gitee：[gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub：[github.com/itxinfei](https://github.com/itxinfei)

## 商业交付方案

本仓源码以 Apache-2.0 协议开源，可自由修改与商用，不收授权费。若需要在此基础上部署上线、按你的业务改造，或由我方承担交付，请先看方案：

- [在线查看方案](docs/paid/商业交付方案-im.md)　|　[下载 Word 版](docs/paid/商业交付方案-im.docx)
- 咨询与报价：itxinfei@gmail.com
