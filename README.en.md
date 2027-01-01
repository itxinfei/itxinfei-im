<p align="center"><img src="docs/brand/banner.png" alt="ITXINFEI IM" width="100%"/></p>

<h1 align="center">ITXINFEI IM</h1>

<p align="center">
  <b>An IM plus collaboration server: messaging, approvals, attendance, cloud drive and meetings in one context</b><br/>
  Built on RuoYi-Vue, backend Spring Boot 4.0.10 / JDK 25; the original IM and collaboration modules are released under the AGPL-3.0 dual license
</p>

<p align="center">
  <b>GitHub Pages</b>　
  <a href="https://itxinfei.github.io/itxinfei-im/"><b>🌐 Website</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/admin/"><b>🖥 Admin Console</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/app/"><b>📱 Mobile</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-im/demo/desktop/"><b>💻 Desktop</b></a>
</p>

<p align="center">
  <b>Cloudflare</b>　
  <a href="https://itxinfei-im.pages.dev/"><b>🌐 Website</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/admin/"><b>🖥 Admin Console</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/app/"><b>📱 Mobile</b></a> ·
  <a href="https://itxinfei-im.pages.dev/demo/desktop/"><b>💻 Desktop</b></a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-im" target="_blank">Gitee</a> ·
  <a href="https://github.com/itxinfei/itxinfei-im" target="_blank">GitHub</a> ·
  <a href="https://gitee.com/itxinfei/itxinfei-im/releases">Releases</a>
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

<p align="center">English · <a href="README.md">简体中文</a></p>

<p align="center"><sub>The demo sites use static mock data and are not connected to a real backend. Entry access code: <code>itxinfei</code> (same on Cloudflare and GitHub Pages); demo account <code>admin / 123456</code> is prefilled. The full backend must be deployed locally per Running. The desktop client is an Electron shell loading the web frontend. GitHub Pages is the backup mirror.</sub></p>

<p align="center">
  <a href="#what-it-is">What it is</a> ·
  <a href="#capabilities">Capabilities</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#demo-and-screenshots">Demo</a> ·
  <a href="#running">Running</a> ·
  <a href="#faq">FAQ</a> ·
  <a href="#license">License</a> ·
  <a href="#contact">Contact</a>
</p>

---

## What it is

An IM plus collaboration server. Messaging and groups are the base; approvals, attendance, cloud drive, video meetings and work reports sit on top.

Plenty of open-source IM stops at "it can send messages". Real workplace communication does not work that way: a single message routinely needs to pull people into an approval, book a meeting room, drop in a file, and add a voice note. Spread that across five systems and everyone ends up posting spreadsheets in a group chat instead.

itxinfei-im starts from the opposite end — putting all of it in one context. The backend currently ships around 66 controllers in the IM core module.

### 60 seconds: pain points → solutions

| Concern | How itxinfei-im solves it |
| --- | --- |
| Messaging, approval, attendance, drive and meetings scattered across five systems | One context: a message can launch an approval, book a meeting or attach a file |
| Team communication ends up as spreadsheets in a group chat | Approvals, reports and attendance complete inside the IM context |
| Realtime messaging is hard to scale across instances | WebSocket + Redis pub/sub broadcast; add nodes to scale horizontally |
| Self-hosting without per-connection licensing | Open-source server you deploy yourself, no connection-count fee |

## Capabilities

**Messaging**

1:1 and group chat, conversation membership, read receipts, quoting, edit history, favorites, markers, reactions, @mentions, sensitive-word filtering, global search, pinning.

**Groups**

Creation, announcements, group files, mute, bots (with webhook ingress), external contacts.

**Office**

Approvals (templates, nodes, form data, records), attendance (shifts, schedules, groups, holidays, stats), tasks, to-dos, work reports, calendar, announcements with comments and likes.

**Collaboration**

Cloud drive, documents, document co-editing, mail, meeting rooms, video meetings, video calls.

**Files and assistive**

Chunked upload, preview, URL metadata extraction, voice transcription, message translation, audit log, usage stats, backup, AI extension points.

**Foundation**

Users, roles, menus, dictionaries, departments, scheduled jobs and code generation from RuoYi-Vue.

## Architecture

```
itxinfei-im/
├── itxinfei-im-admin          entry point, web layer
├── itxinfei-im-im             business core: controllers, domain model, WebSocket
├── itxinfei-im-framework      security, interceptors, global config
├── itxinfei-im-system         system management
├── itxinfei-im-common         shared utilities
├── itxinfei-im-quartz         scheduled jobs
└── itxinfei-im-generator      code generation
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

> Version baseline frozen 2026-11-24: Spring Boot **4.0.10** / JDK 25. Do not roll back to 4.1.x or jump to 4.2.x without a formal upgrade.

## Key numbers

Structure statistics from the current mainline (excluding the archived `archive/legacy-src`), not load-test data:

- **7** backend Maven modules (admin / im / framework / system / common / quartz / generator)
- **881** Java source files
- **237** deduplicated `CREATE TABLE` statements
- **73** Vue/TSX frontend source files across the active web / admin / uniapp / electron projects

## Demo and screenshots

The online demo (`docs/demo/`) uses static mock data and is not connected to a real backend. Four ends are available on both GitHub Pages and Cloudflare:

- Website: <https://itxinfei.github.io/itxinfei-im/>
- Admin console: `/demo/admin/`
- Mobile: `/demo/app/`
- Desktop: `/demo/desktop/`

Entry access code `itxinfei`; demo account `admin / 123456` is prefilled.

<div align="center">
<img src="docs/screenshots/demo-admin-01.png" alt="Admin console · dashboard" width="100%">
</div>

<p align="center"><sub>Admin console · dashboard</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-02.png" alt="Admin console · user management" width="100%">
</div>

<p align="center"><sub>Admin console · user management</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-03.png" alt="Admin console · group management" width="100%">
</div>

<p align="center"><sub>Admin console · group management</sub></p>

<div align="center">
<img src="docs/screenshots/demo-admin-04.png" alt="Admin console · content safety" width="100%">
</div>

<p align="center"><sub>Admin console · content safety</sub></p>

<div align="center">
<img src="docs/site/shots/admin.png" alt="Configuration center" width="100%">
</div>

<p align="center"><sub>Configuration center</sub></p>

<div align="center">
<img src="docs/site/shots/workbench.png" alt="Workbench" width="100%">
</div>

<p align="center"><sub>Workbench</sub></p>

<div align="center">
<img src="docs/site/shots/calendar.png" alt="Calendar" width="100%">
</div>

<p align="center"><sub>Calendar</sub></p>

## Running

Requirements: JDK 25, MySQL 8, Redis.

```bash
mvn clean package -DskipTests
java -jar itxinfei-im-admin/target/itxinfei-im-admin.jar
```

Database and Redis are configured in `itxinfei-im-admin/src/main/resources/application.yml`; datasource details in `application-druid.yml`; schema scripts under `sql/`.

Frontend projects (all Node 24.16.0):

```bash
cd itxinfei-im-admin-ui && npm install && npm run dev   # admin console
cd itxinfei-im-web && npm install && npm run dev         # web client
cd itxinfei-im-uniapp && npm install                      # uni-app mobile
```

## Directory layout

| Path | Contents |
|---|---|
| `docs/`, `doc/`, `prototype/`, `design-artifacts/` | Requirements, API and prototype materials, kept locally and not tracked |
| `archive/legacy-src/` | Pre-refactor legacy source, reference only, not part of the build |
| `electron/` | PC client shell loading `itxinfei-im-web/dist` |

## Status

Backend interfaces and domain model are laid out. The frontend is still at the prototype stage — designs live in the local `prototype/` and `design-artifacts/` folders (not tracked), and the UI is being built against them.

This is worth stating plainly: the repository contains a lot of tables and endpoints, which can read as "ready to ship". It isn't. The backend works; the interface is in progress.

## FAQ

**1. Startup exits with a datasource initialization failure.** The database is likely missing. Run the scripts under `sql/`, then verify the host, database name and credentials in `application-druid.yml`. MySQL 8 connection strings need a timezone parameter or startup fails on `serverTimezone`.

**2. Login returns 200 but no token.** Redis is not running. Auth state is cached in Redis; when unavailable it fails silently and the login response carries no token.

**3. WebSocket connects then drops.** Check the reverse proxy upgrade headers (`Upgrade` / `Connection`) and CORS. It works directly against the backend port but fails through Nginx — usually the former.

**4. A message sent on node A is not received on node B.** Redis pub/sub is not effective. `WebSocketRedisListenerConfig` relies on Redis pub/sub; all instances must connect to the same Redis and use the same channel name.

**5. JDK version.** JDK 25 is required; lower versions fail at compile time with a class-file version mismatch.

## Roadmap

- **M1 (current)**: backend capabilities laid out; domain model and APIs taking shape
- **M2**: prototype UI turned into a real interface; main flows for 1:1/group chat, approval and attendance
- **M3**: multi-end access (mini-program, desktop), message roaming and offline push
- **M4**: audio/video enhancement and AI features

No fixed dates. This is a side project; scheduling follows available spare time, and hard-coded dates would only become empty promises.

## Boundary

- The online demo uses mock data; audio/video meetings and cloud drive depend on external services and configuration, and the repository contains no real secrets.
- No load-test report or performance figures are provided; the numbers above are structure statistics, not concurrency or capacity data.
- This is a side project with no delivery-date commitment (see Roadmap).
- Intended for learning and secondary development; a security audit is required before production deployment.

## Contributing

Issues and PRs are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md) and [CHANGELOG.md](CHANGELOG.md).

## License

Original code is under **AGPL-3.0** (OSI-approved). It is dual-licensed:

| Item | Terms |
|---|---|
| Free use | Personal study, research, teaching, graduation projects; internal company use; any use that publishes modified source |
| Obligation | When providing the service over a network, make the complete modified source available per AGPL-3.0 Section 13 |
| Commercial license | Closed-source use (private delivery, resale of derivatives, closed-source SaaS) requires a purchased commercial license, see [LICENSE-COMMERCIAL.md](LICENSE-COMMERCIAL.md) |
| Change note | Changed from BUSL-1.1 to AGPL-3.0 on 2026-12-02; previously released versions remain under BUSL-1.1 |

## Provenance

Built on RuoYi-Vue (MIT, Copyright (c) 2018 RuoYi). Package renamed from `com.ruoyi` to `com.itxinfei`, modules prefixed `itxinfei-im-`. RuoYi code retains its MIT license; see [NOTICE](NOTICE). The IM and collaboration modules are original work under AGPL-3.0; the AGPL obligations do not extend retroactively to the MIT-licensed RuoYi portions.

## Contact

Questions, bug reports, cooperation and closed-source commercial licensing — reach me directly:

- Email: [itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ: 747011882 · QQ group: [661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- Personal homepage: [https://itxinfei.github.io](https://itxinfei.github.io) (scan to visit)
  <img src="wechat-qr.jpg" alt="ITXINFEI personal homepage QR code" width="160">
- Gitee: [gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub: [github.com/itxinfei](https://github.com/itxinfei)
