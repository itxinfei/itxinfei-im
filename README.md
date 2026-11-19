# 心飞 IM（xfim）

[![star](https://gitee.com/itxinfei/xfim/badge/star.svg?theme=dark)](https://gitee.com/itxinfei/xfim/stargazers) [![fork](https://gitee.com/itxinfei/xfim/badge/fork.svg?theme=dark)](https://gitee.com/itxinfei/xfim/members)

**简体中文** · [English](README.en.md)

一套 IM 加协同办公的服务端。消息、群组是底子，上面长着审批、考勤、云盘、视频会议、工作汇报这些日常要用的东西。

市面上做 IM 的开源方案不少，多数停在"能发消息"就收工了。真实的企业沟通不是这样的：一条消息经常要把人拉进一个审批、约一个会议室、扔一个文件进去、再补一句语音说明。这些动作散在五个系统里，最后所有人都回到微信群里发 Excel。

xfim 的出发点就是把它们塞进同一个上下文。

## 能力

后端目前铺开 66 个控制器，按使用场景分组：

**沟通**

单聊、群聊、会话成员管理、消息已读回执、消息引用、消息编辑历史、收藏与标记、表情回应、@提醒、敏感词过滤、全局搜索、会话置顶

**群**

建群、群公告、群文件、群禁言、群机器人（含 Webhook 接入）、外部联系人

**办公**

审批（模板、节点、表单数据、审批记录）、考勤（班次、排班、打卡组、节假日、统计）、任务、待办、工作汇报、日程、公告、公告评论与点赞

**协作**

云盘、文档、文档协作、邮件、会议室预定、视频会议、视频通话

**文件**

分片上传、文件预览、URL 元数据抓取

**辅助**

AI 能力、语音转写、消息翻译、健康检查、审计日志、操作统计、数据备份、系统配置

**底座**

RuoYi-Vue 提供的用户、角色、菜单、字典、部门、定时任务、代码生成

## 技术架构

```
xfim-admin        启动入口、Web 层
xfim-im           业务核心：66 个控制器 + 领域模型 + WebSocket
xfim-framework    安全、拦截器、全局配置
xfim-system       系统管理
xfim-common       通用能力
xfim-quartz       定时任务
xfim-generator    代码生成
```

实时消息走 WebSocket（`ImWebSocketEndpoint`），多实例之间用 Redis 订阅广播（`WebSocketRedisListenerConfig`）——单机扛得住小团队，要横向扩就加节点，不需要改代码。

| 层 | 选型 |
|---|---|
| JDK | 25 |
| 框架 | Spring Boot 4.1.2 |
| 认证 | Spring Security + JWT |
| ORM | MyBatis-Plus |
| 连接池 | Druid |
| 缓存 / 广播 | Redis |
| 调度 | Quartz |
| 实时通道 | WebSocket |

## 跑起来

```bash
mvn clean package -DskipTests
java -jar xfim-admin/target/xfim-admin.jar
```

数据库和 Redis 在 `xfim-admin/src/main/resources/application.yml`，数据源细节在 `application-druid.yml`，建库脚本在 `sql/`。

## 目录

| 路径 | 内容 |
|---|---|
| `docs/`、`doc/` | 设计与接口文档 |
| `prototype/`、`design-artifacts/` | 原型与设计产物 |
| `archive/legacy-src/` | 改造前旧源码，仅作对照，不参与构建 |
| `bin/` | 启动脚本 |

## 现状

后端接口和领域模型已经铺开，前端还停在原型阶段——设计稿在 `prototype/` 和 `design-artifacts/` 里，界面正在按稿推进。

说清楚这一点，是因为仓库里能看到大量表和接口，容易误以为整套已经能上线。能用的是后端，界面还在做。

## 常见问题

**启动就退出，日志提示数据源初始化失败**

十有八九是库还没建。先执行 `sql/` 下的脚本，再确认 `application-druid.yml` 里的地址、库名、账号对得上。MySQL 8 连接串记得带时区参数，不然启动时会因为 serverTimezone 报错。

**登录拿不到 token**

Redis 没起来。认证信息落在 Redis 里，缓存不可用时会静默失败，表现就是登录接口返回 200 但没 token。

**WebSocket 连不上，或者连上就断**

两个方向查：一是反向代理没转发升级头（`Upgrade` / `Connection`），二是跨域配置没放行。本地直连后端端口能通、过 Nginx 就不通，基本是前者。

**多实例部署后，A 节点发的消息 B 节点收不到**

Redis 广播没生效。`WebSocketRedisListenerConfig` 依赖 Redis 的发布订阅，几个实例必须连同一个 Redis，且频道名一致。

**JDK 版本要求**

必须 25。低版本会在编译期就失败，报的是 class file version 不匹配。

## 路线图

- **M1（当前）**：后端能力铺开，领域模型与接口成型
- **M2**：前端原型转正式界面，跑通单聊、群聊、审批、考勤四条主链路
- **M3**：多端接入（小程序、桌面端），消息漫游与离线推送
- **M4**：音视频增强、AI 能力落地

没有具体日期。这是个副业项目，排期按空闲时间走，写死时间只会变成空头承诺。

## 许可

自有代码采用 **Business Source License 1.1**（SPDX `BUSL-1.1`），源码可见，**不属于 OSI 认证的开源许可证**。

| 项 | 内容 |
|---|---|
| 免费范围 | 个人学习、研究、教学、毕业设计；自有开发／测试／演示环境的生产性使用 |
| 商用范围 | 生产环境部署、商业运营、对外提供服务（含 SaaS、私有化交付、二次开发转售、替客户实施收费） |
| 商用前提 | 须事先取得作者书面商业授权并购买商业许可 |
| 变更许可 | Change Date 2030-12-31 或该版本首次发布满四年（取较早），届时转 GPL-2.0 |

## 来源与归属

基于 RuoYi-Vue（MIT，Copyright (c) 2018 RuoYi）二次开发，包名由 `com.ruoyi` 迁至 `com.itxinfei`，模块统一 `xfim-` 前缀。RuoYi 原始代码继续适用其 MIT 许可，归属声明见 [NOTICE](NOTICE)。即时通讯与协同办公模块为原创开发。

## 联系

QQ 747011882 ｜ 邮箱 747011882@qq.com
