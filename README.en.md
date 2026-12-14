# itxinfei-im · Xinfei IM

[简体中文](README.md) · **English**

<p>
  <a href="https://gitee.com/itxinfei/itxinfei-im/stargazers"><img src="https://gitee.com/itxinfei/itxinfei-im/badge/star.svg?theme=gvp" alt="star"></a>
  <a href="https://gitee.com/itxinfei/itxinfei-im/members"><img src="https://gitee.com/itxinfei/itxinfei-im/badge/fork.svg?theme=gvp" alt="fork"></a>
  <img src="https://img.shields.io/badge/license-AGPL--3.0-blue" alt="License">
  <img src="https://img.shields.io/badge/status-backend%20ready%20%2F%20UI%20prototype-yellow" alt="Status">
  <img src="https://img.shields.io/badge/business-IM%20%7C%20collaboration-important" alt="Business">
  <br>
  <img src="https://img.shields.io/badge/JDK-25%20LTS-orange?logo=openjdk&logoColor=white" alt="JDK">
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0.10-brightgreen?logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/MyBatis--Plus-3.5-blue" alt="MyBatis-Plus">
  <img src="https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white" alt="Redis">
  <img src="https://img.shields.io/badge/WebSocket-realtime-010101?logo=websocket&logoColor=white" alt="WebSocket">
</p>

An IM plus collaboration server. Messaging and groups are the base; approvals, attendance, cloud drive, video meetings and work reports sit on top.

Plenty of open-source IM stops at "it can send messages". Real workplace communication doesn't work that way: a single message routinely needs to pull people into an approval, book a meeting room, drop in a file, and add a voice note. Spread that across five systems and everyone ends up posting spreadsheets in a group chat instead.

itxinfei-im starts from the opposite end — putting all of it in one context.

## 1. Capabilities

66 controllers currently, grouped by scenario:

**Messaging**

1:1 and group chat, conversation membership, read receipts, quoting, edit history, favorites, markers, reactions, @mentions, sensitive-word filtering, global search, pinning

**Groups**

Creation, announcements, group files, mute, bots (with webhook ingress), external contacts

**Office**

Approvals (templates, nodes, form data, records), attendance (shifts, schedules, groups, holidays, stats), tasks, to-dos, work reports, calendar, announcements with comments and likes

**Collaboration**

Cloud drive, documents, document co-editing, mail, meeting rooms, video meetings, video calls

**Files**

Chunked upload, preview, URL metadata extraction

**Assistive**

AI features, voice transcription, message translation, health checks, audit log, usage stats, backup, system config

**Foundation**

Users, roles, menus, dictionaries, departments, scheduled jobs and code generation from RuoYi-Vue

## 2. Architecture

```
itxinfei-im-admin        entry point, web layer
itxinfei-im-im           business core: 66 controllers, domain model, WebSocket
itxinfei-im-framework    security, interceptors, global config
itxinfei-im-system       system management
itxinfei-im-common       shared utilities
itxinfei-im-quartz       scheduled jobs
itxinfei-im-generator    code generation
```

Realtime messaging runs over WebSocket (`ImWebSocketEndpoint`); multiple instances broadcast through Redis pub/sub (`WebSocketRedisListenerConfig`). A single node handles a small team; scale out by adding nodes, no code change needed.

| Layer | Choice |
|---|---|
| JDK | 25 |
| Framework | Spring Boot 4.0.10 |
| Auth | Spring Security + JWT |
| ORM | MyBatis-Plus |
| Pool | Druid |
| Cache / broadcast | Redis |
| Scheduling | Quartz |
| Realtime | WebSocket |

## 3. Running

```bash
mvn clean package -DskipTests
java -jar itxinfei-im-admin/target/itxinfei-im-admin.jar
```

Database and Redis are configured in `itxinfei-im-admin/src/main/resources/application.yml`; datasource details in `application-druid.yml`; schema scripts under `sql/`.

## 4. Status

Backend interfaces and domain model are laid out. The frontend is still at the prototype stage — designs live in the local `prototype/` and `design-artifacts/` folders (not tracked), and the UI is being built against them.

This is worth stating plainly: the repository contains a lot of tables and endpoints, which can read as "ready to ship". It isn't. The backend works; the interface is in progress.

## 5. License

Original code is under **AGPL-3.0** (OSI-approved). It is dual-licensed: free to use, modify and distribute, including commercially, provided the AGPL obligations are met; a commercial license is available for closed-source use.

| Item | Terms |
|---|---|
| Free use | Personal study, research, teaching, graduation projects; internal company use; any use that publishes modified source |
| Obligation | When providing the service over a network, make the complete modified source available per Section 13 |
| Commercial license | Closed-source use (private delivery, resale of derivatives, closed-source SaaS) requires a purchased commercial license, see LICENSE-COMMERCIAL.md |
| Change note | Changed from BUSL-1.1 to AGPL-3.0 on 2026-12-02; previously released versions remain under BUSL-1.1 |

## 6. Provenance

Built on RuoYi-Vue (MIT, Copyright (c) 2018 RuoYi). Package renamed from `com.ruoyi` to `com.itxinfei`, modules prefixed `itxinfei-im-`. RuoYi code retains its MIT license; see [NOTICE](NOTICE). The IM and collaboration modules are original work.

## 7. Contact

QQ 747011882 · itxinfei@gmail.com

## Contact

Questions, bug reports, cooperation and commercial licensing — reach me directly:

- Email: [itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ: 747011882 · QQ group: [661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- WeChat official account: 心飞为你飞 · scan to follow
  <img src="wechat-qr.jpg" alt="Xinfei WeChat official account QR code" width="160">
- Gitee: [gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub: [github.com/itxinfei](https://github.com/itxinfei)
