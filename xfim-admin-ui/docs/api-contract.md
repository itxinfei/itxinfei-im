# 前端接口契约（xfim-admin-ui ⇄ xfim-admin）

前端已经按这份契约写好请求层、类型、mock 和页面调用点。后端把路径和字段照这个填，前端只需把 `VITE_USE_MOCK` 关掉，页面代码不用动。

## 全局约定

```jsonc
// 所有接口统一返回
{ "code": 200, "msg": "ok", "data": ... }

// 列表统一分页
{ "code": 200, "msg": "ok", "data": { "rows": [...], "total": 123 } }
```

| 项 | 约定 |
| --- | --- |
| 鉴权 | 请求头 `Authorization: Bearer <token>` |
| 未登录 | 返回 401，前端清 token 并跳 `/login` |
| 业务失败 | HTTP 200 但 `code !== 200`，前端弹 `msg` 原文，不吞掉 |
| 分页参数 | `pageNum` 从 1 开始，`pageSize` 默认 8（页面可切） |
| 时间 | 字符串 `YYYY-MM-DD HH:mm`，前端只做截断展示，不二次解析 |
| 导出 | 直接返回文件流（`application/octet-stream`），前端用 blob 下载 |
| 开发代理 | dev 下 `/api` → `http://127.0.0.1:8080`，见 `vite.config.ts` |

前端实现：`src/api/http.ts`（fetch 封装、超时 15s、401 跳转、错误提示）、`src/api/types.ts`（返回结构）、`src/api/index.ts`（按域导出函数）、`src/api/mock.ts`（假数据）。

## 登录

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| POST | `/login` | `{ username, password }` | `{ token, expiresIn }` |
| POST | `/logout` | - | `null` |
| GET | `/getInfo` | - | `{ name, roles: string[], perms: string[] }`，`perms` 用于按钮权限 |

## 概览 `/dashboard`

| 方法 | 路径 | 入参 | 返回要点 |
| --- | --- | --- | --- |
| GET | `/im/dashboard/overview` | `{ days?: 7 \| 30 \| 90 }` | `kpis[4]{title,value,delta,note,icon,tone}`、`trend{ days[], messages[], actives[] }`、`convTypes[4]{label,value,color}`、`dingTodo[]{id,title,from,to,level,status,at}`、`health[]{name,value,unit,tone}`、`actives[]{name,dept,at}` |

`tone` 只接受 `brand | violet | cyan | success | warn | danger`，前端按它映射颜色，不要传具体色值。

## 会话管理 `/conversations`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/conversation/list` | `pageNum,pageSize,name,type,status` | `{ rows, total }` |
| GET | `/im/conversation/{id}` | - | 会话详情 + `members[]` |
| PUT | `/im/conversation/dissolve` | `{ id }` | `null` |
| POST | `/im/conversation` | `{ name, members, external, type }` | 新建的会话对象（含 id） |
| GET | `/im/conversation/export` | `ids`（逗号分隔，空则全量） | 文件流 |

`type`：`group | single | external | bot`；`status`：`active | muted | archived`。

## 用户管理 `/users`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/system/user/list` | `pageNum,pageSize,deptId,status,kw` | `{ rows, total }`，行字段 `id,name,dept,role,phone,status,joined` |
| GET | `/system/user/{id}` | - | 详情，额外带 `devices[]` 与 `perms[]` |
| PUT | `/system/user` | `{ id,name,deptId,roleId,phone }` | `null` |
| PUT | `/system/user/status` | `{ id, status }`，`status`: `active \| disabled` | `null` |
| POST | `/system/user/resetPwd` | `{ id }` | `{ expireHours }` |
| GET | `/system/user/importTemplate` | - | CSV 文件流（表头：姓名,部门,角色,手机号） |
| POST | `/system/user/import` | `multipart/form-data`，字段 `file` | `{ success, failed, errors[] }` |

手机号前端已脱敏展示（`138****2201`），后端可以传明文，脱敏在前端做。

## 组织架构 `/org`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/system/dept/tree` | - | 部门树，节点 `{ id,name,count,children[] }` |
| GET | `/system/dept/{id}` | - | `{ id,name,leader,path[],members[],children[] }` |
| PUT | `/system/dept/member/post` | `{ userId, post }` | `null` |
| PUT | `/system/dept/leader` | `{ deptId, userId }` | `null`（同部门只允许一个 leader） |

## 角色权限 `/roles`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/system/role/list` | `pageNum,pageSize,kw,status,dataScope` | `{ rows, total }` |
| GET | `/system/role/{id}` | - | 详情 + `perms[]`（已勾选的权限码） |
| PUT | `/system/role/status` | `{ id, status }` | `null`（内置角色后端应拒绝） |
| POST | `/system/role` | `{ name,code,dataScope,perms[] }` | 新建的角色 |

## 消息审计 `/messages`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/message/list` | `pageNum,pageSize,kw,type,status` | `{ rows, total }`，行字段见 `src/api/types.ts` 的 `MessageRow` |
| GET | `/im/message/{id}` | - | `MessageRow` + `context[]`（同会话前后各 2 条，带 `self/cur` 标记）+ `meta` |
| POST | `/im/message/risk` | `{ id }` | `true` |
| GET | `/im/message/export` | `id` | 纯文本文件流 |

`kw` 需要后端同时匹配内容、发送人、会话名、消息 ID 四列——会话页的「进入管理」就是拿群名当 `kw` 跳过来的。

## DING 管理 `/ding`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/ding/list` | `pageNum,pageSize,kw,status,level` | `{ rows, total }` |
| GET | `/im/ding/{id}` | - | 详情 + `timeline[]` + `receivers[]` + `advice` |
| POST | `/im/ding` | `{ title, level, receivers[], channels[], escalate }` | 新建的 DING |
| POST | `/im/ding/nudge` | `{ id }` | `{ nudgeCount }` |
| POST | `/im/ding/revoke` | `{ id }` | `null`（已确认的不允许撤回，后端判） |
| GET | `/im/ding/export` | 同列表筛选 | 文件流 |

`level`：`P0 | P1 | P2`；`status`：`pending | confirmed | timeout | revoked`；`channels`：`app | sms | call`。

## 群组与公告 `/groups`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/group/list` | `pageNum,pageSize,kw,type,policy` | `{ rows, total }` |
| GET | `/im/group/{id}` | - | 详情 + `announcements[]`（每条带 `readCount`、`readRate`）+ `members[]` |
| POST | `/im/group` | `{ name,type,members,muteAll,desc }` | 新建的群 |
| POST | `/im/group/announcement` | `{ groupId,title,body,withDing }` | `{ notified }`，`notified` = 实际推送人数 |
| POST | `/im/group/member/add` | `{ groupId, userIds[] }` | `null` |
| POST | `/im/group/member/remove` | `{ groupId, userIds[] }` | `null`（群主不可移出，后端判） |
| DELETE | `/im/group/{id}` | - | `null` |
| GET | `/im/group/export` | 同列表筛选 | CSV 文件流 |

## 云盘与文件 `/files`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/cloudDrive/list` | `pageNum,pageSize,kw,type,owner` | `{ rows, total }` |
| GET | `/im/cloudDrive/{id}` | - | 详情 + `visits[]` + `lifecycle` |
| DELETE | `/im/cloudDrive/{id}` | - | `null` |
| POST | `/im/cloudDrive/share` | `{ id, days? }` | `{ url, expireAt }` |
| POST | `/im/cloudDrive/cleanExpired` | - | `{ cleaned }` |

## 邮件服务 `/mail`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/email/list` | `pageNum,pageSize,kw,status,source` | `{ rows, total }` |
| GET | `/im/email/{id}` | - | 详情 + `body` + `attachments[]` + `receivers[]` + `steps[]` |
| POST | `/im/email/resend` | `{ id }` | `null`（仅退信件可重发） |

## 在线用户 `/online`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/monitor/online/list` | `pageNum,pageSize,kw,terminal,abnormal` | `{ rows, total }` |
| GET | `/monitor/online/{tokenId}` | - | 会话详情 + `actions[]` |
| DELETE | `/monitor/online/{tokenId}` | - | `null` |
| DELETE | `/monitor/online/all` | - | `null` |

## 操作日志 `/logs`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/monitor/operlog/list` | `pageNum,pageSize,kw,success,module` | `{ rows, total }` |
| GET | `/monitor/operlog/{id}` | - | 详情 + `params` / `result`（后端存原始 JSON 字符串，前端负责缩进） |
| GET | `/monitor/operlog/export` | 同列表筛选 | CSV 文件流 |

## 前端已接 / 待接

| 状态 | 页面 |
| --- | --- |
| 已接（走 `src/api`） | 登录、消息审计 |
| 待接（仍是同步 mock，结构一致，改成 `await xxxApi.list()` 即可） | 概览、会话、用户、组织、角色、DING、群组、文件、邮件、在线、日志 |

接法统一三步：页面 `import { xxxApi } from '@/api'` → `onMounted` 里 `list.value = await xxxApi.list()` → 模板加 `loading / failed / empty` 三态（可抄 `Messages.vue`）。
