# 心飞 IM（xfim）

心飞系列即时通讯服务端。基于 RuoYi-Vue 底座深度改造：包名由 `com.ruoyi` 迁至 `com.itxinfei`，模块统一 `xfim-` 前缀。

## 技术栈

- JDK 25、Spring Boot 4.1.2
- Spring Security + JWT 认证
- MyBatis-Plus、Druid 连接池
- Redis 缓存、Quartz 定时任务

## 模块结构

| 模块 | 职责 |
| --- | --- |
| `xfim-admin` | 启动入口与 Web 层 |
| `xfim-common` | 通用工具、常量、基础类型 |
| `xfim-framework` | 安全、拦截器、全局配置 |
| `xfim-system` | 系统管理（用户、角色、菜单、字典） |
| `xfim-im` | 即时通讯核心：注解、切面、配置、控制器、领域模型 |
| `xfim-quartz` | 定时任务调度 |
| `xfim-generator` | 代码生成 |

## 构建与运行

```bash
# 打包
mvn clean package -DskipTests

# 启动
java -jar xfim-admin/target/xfim-admin.jar
```

数据库与 Redis 连接在 `xfim-admin/src/main/resources/application.yml` 配置，数据源细节在 `application-druid.yml`。建库脚本见 `sql/`。

## 目录说明

| 目录 | 内容 |
| --- | --- |
| `docs/`、`doc/` | 设计与接口文档 |
| `prototype/`、`design-artifacts/` | 原型与设计产物 |
| `archive/legacy-src/` | 改造前的旧源码，仅作对照，不参与构建 |
| `bin/` | 启动脚本 |

## 许可

本项目的自有代码采用 **Business Source License 1.1**（SPDX `BUSL-1.1`），为源码可见（source-available），**不属于 OSI 认证的开源许可证**。

| 项 | 内容 |
|---|---|
| 免费范围 | 个人学习、研究、教学、毕业设计；自有开发／测试／演示环境的生产性使用 |
| 商用范围 | 生产环境部署、商业运营、对外提供服务（含 SaaS、私有化交付、二次开发转售、替客户实施收费） |
| 商用前提 | 须事先取得作者书面商业授权并购买商业许可 |
| 变更许可 | Change Date 2030-12-31 或该版本首次发布满四年（取较早），届时转 GPL-2.0 |

## 来源与归属

本项目基于 RuoYi-Vue（MIT，Copyright (c) 2018 RuoYi）二次开发，RuoYi 原始代码继续适用其 MIT 许可，归属声明见 [NOTICE](NOTICE)。即时通讯模块为原创开发。

## 联系

QQ 747011882 ｜ 邮箱 747011882@qq.com
