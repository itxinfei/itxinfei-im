# xfim · Xinfei IM

An IM plus collaboration server. Messaging and groups are the base; approvals, attendance, cloud drive, video meetings and work reports sit on top.

Plenty of open-source IM stops at "it can send messages". Real workplace communication doesn't work that way: a single message routinely needs to pull people into an approval, book a meeting room, drop in a file, and add a voice note. Spread that across five systems and everyone ends up posting spreadsheets in a group chat instead.

xfim starts from the opposite end — putting all of it in one context.

## Capabilities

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

## Architecture

```
xfim-admin        entry point, web layer
xfim-im           business core: 66 controllers, domain model, WebSocket
xfim-framework    security, interceptors, global config
xfim-system       system management
xfim-common       shared utilities
xfim-quartz       scheduled jobs
xfim-generator    code generation
```

Realtime messaging runs over WebSocket (`ImWebSocketEndpoint`); multiple instances broadcast through Redis pub/sub (`WebSocketRedisListenerConfig`). A single node handles a small team; scale out by adding nodes, no code change needed.

| Layer | Choice |
|---|---|
| JDK | 25 |
| Framework | Spring Boot 4.1.2 |
| Auth | Spring Security + JWT |
| ORM | MyBatis-Plus |
| Pool | Druid |
| Cache / broadcast | Redis |
| Scheduling | Quartz |
| Realtime | WebSocket |

## Running

```bash
mvn clean package -DskipTests
java -jar xfim-admin/target/xfim-admin.jar
```

Database and Redis are configured in `xfim-admin/src/main/resources/application.yml`; datasource details in `application-druid.yml`; schema scripts under `sql/`.

## Status

Backend interfaces and domain model are laid out. The frontend is still at the prototype stage — designs live in `prototype/` and `design-artifacts/`, and the UI is being built against them.

This is worth stating plainly: the repository contains a lot of tables and endpoints, which can read as "ready to ship". It isn't. The backend works; the interface is in progress.

## License

Original code is under **Business Source License 1.1** (SPDX `BUSL-1.1`) — source-available, not an OSI-approved open-source license.

| Item | Terms |
|---|---|
| Free use | Personal study, research, teaching, graduation projects; production use in your own dev/test/demo environments |
| Commercial use | Production deployment, commercial operation, providing services (SaaS, on-prem delivery, resale of derivatives, paid client implementation) |
| Condition | Prior written commercial authorization and a purchased commercial license |
| Change license | Change Date 2030-12-31, or four years after first release of this version (whichever earlier), then GPL-2.0 |

## Provenance

Built on RuoYi-Vue (MIT, Copyright (c) 2018 RuoYi). Package renamed from `com.ruoyi` to `com.itxinfei`, modules prefixed `xfim-`. RuoYi code retains its MIT license; see [NOTICE](NOTICE). The IM and collaboration modules are original work.

## Contact

QQ 747011882 · 747011882@qq.com
