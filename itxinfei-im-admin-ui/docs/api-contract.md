# 前端接口契约（itxinfei-im-admin-ui ⇄ itxinfei-im-admin）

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
| GET | `/system/user/importTemplate` | - | CSV 文件流（表头：姓名,部门,角色,手机号）；前端现在本地生成模板，要换成后端模板时改 `downloadTpl` |
| POST | `/system/user/import` | `{ rows: [{ name, dept, role, phone }] }` | `{ added, skipped }` |

手机号前端已脱敏展示（`138****2201`），后端可以传明文，脱敏在前端做。

**批量导入由前端解码 CSV**：页面读文件后逐行校验，把有问题的行标红并说明原因，只提交校验通过的行，所以后端拿到的是已清洗的数据，仍需按手机号去重（并发导入时可能撞号）。校验规则：

- 姓名必填，不超过 20 字；
- 手机号 `1[3-9]` 开头、共 11 位，且不能与库里已有用户重复（库里是脱敏号码，按「前 3 后 4」比对），同一文件内也不能重复；
- 部门写全路径 `技术中心 / IM 平台组` 或只写组名都认，认不出来就是「部门不存在」；
- 角色留空按「普通成员」；
- 首行是表头就跳过，没表头也照常当数据。


**部门字段只有一个来源**：左侧部门树和列表里的「部门」列都来自 `/system/dept/tree`。行里的 `dept` 是「中心 / 组」全路径文本（如 `技术中心 / IM 平台组`），由树的节点名称从上到下拼成；筛选时按所选部门及其全部下级名称匹配，接口侧也可以用 `deptId` 直接过滤，二者语义一致。

## 组织架构 `/org`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/system/dept/tree` | - | 部门树，节点 `{ id,name,head,staff,children[] }`；`head` 为部门主管姓名，`staff` 为含下级的在职人数 |
| GET | `/system/dept/{id}` | - | `{ id,name,leader,path[],members[],children[] }` |
| POST | `/system/dept` | `{ parentId, name, head }` | 变更后的整棵树 |
| PUT | `/system/dept` | `{ id, name, head }` | 变更后的整棵树 |
| DELETE | `/system/dept/{id}` | - | 变更后的整棵树 |
| GET | `/system/dept/{id}/staff` | - | 该部门直属成员 `{ id,name,post,phone,at,state }`，首页只给一页够看的量 |
| PUT | `/system/dept/member/post` | `{ deptId, memberId, post }` | `{ tree, staff }` |
| PUT | `/system/dept/leader` | `{ deptId, memberId }` | `{ tree, staff, prevHead }`（同部门只允许一个负责人） |

部门写的约束，前端已在 mock 里按同一套规则校验，后端要对齐：

- 同一上级下不允许重名，名称不超过 20 个字；
- 根部门不能删；
- 有下级部门的部门不能删，有成员的部门不能删（先调岗）；
- 改名要同步成员身上的部门文本，否则用户管理页按部门筛选会漏人。
- 岗位名称不超过 20 个字；部门负责人不能直接改岗位，要先「设为主管」换人，改完原负责人自动回到普通岗位。
- 设主管要保证一个部门只有一个负责人，前端拿到 `prevHead` 用来提示「原负责人 XXX 卸任」。

前端把「整棵树」当写接口的返回值，这样一次请求就能刷新树、指标和右侧详情，不用前端自己拼增量。

**批量导入部门不单独开局口**：前端把 CSV 逐行校验后，按行序逐条调 `POST /system/dept`（子部门排在父部门后面，父部门建好后用返回的树解析它的 id）。飞掉的行（缺名称、超长、上级不存在、同级重名、负责人不在通讯录）在前端就拦掉，不进请求。所以后端只要保证 `POST /system/dept` 在「同级重名」时返回明确 msg 即可，导入条数由前端统计。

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
| GET | `/im/group/{id}/members` | `pageNum,pageSize` | `{ total, members[] }`，成员字段 `id,name,dept,role,at`，`role` 为 `群主 \| 管理员 \| 成员` |
| POST | `/im/group/member/add` | `{ groupId, userIds[] }` | `{ total, members[] }`，已在群里的不重复计数 |
| POST | `/im/group/member/remove` | `{ groupId, userIds[] }` | `{ total, members[] }`（群主不可移出，后端判） |
| DELETE | `/im/group/{id}` | - | `null` |
| GET | `/im/group/export` | 同列表筛选 | CSV 文件流 |

加人和移出都是**一次提交一批 `userIds[]`**：前端候选区允许勾选多人，点一次按钮只发一个请求，不要按单个用户循环调接口。返回的 `members[]` 是全量名单，前端拿它整表覆盖，不用自己拼增量。

## 云盘与文件 `/files`

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| GET | `/im/cloudDrive/list` | `pageNum,pageSize,kw,type,owner` | `{ rows, total }` |
| GET | `/im/cloudDrive/{id}` | - | 详情 + `visits[]` + `lifecycle` |
| POST | `/im/cloudDrive/upload` | multipart：`file` + `where`（`personal` \| `group`）+ `groupId`（群组空间时必填） | 新文件行（同列表字段），单文件 ≤ 200 MB |
| DELETE | `/im/cloudDrive/{id}` | - | `null` |
| GET | `/im/cloudDrive/{id}/download` | - | 文件二进制流，直接回 `Content-Disposition`，不走 `{ code, msg, data }` 包装；已删除/已过期的文件回 4xx |
| POST | `/im/cloudDrive/share` | `{ id, days? }` | `{ url, expireAt }` |
| POST | `/im/cloudDrive/cleanExpired` | - | `{ cleaned }` |

上传返回的 `by`（上传人）和 `path`（存储路径）都由后端按**当前登录身份**填，前端不传也不猜。个人空间的路径是 `/user/{当前用户 id}/files/`，群组空间是 `/groups/{groupId}/files/`。前端拿到这一行直接进列表，不做二次覆盖。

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
| 读 + 写均已接接口 | 登录、概览、会话（新建/解散）、消息审计（标记风险）、DING（新建/撤回/催办）、群组（新建/解散/发公告）、云盘（删除/分享/清理过期）、邮件（重发）、用户（新增/编辑/启停/重置密码/批量导入）、角色（新建/启停）、在线（强制下线/全部下线）、组织架构（新建/改名/删部门 + 改岗位 + 设主管） |
| 只读接口 | 操作日志（写接口后端暂未提供） |
| 前端演示数据 | 群组成员列表（增删改在抽屉内本地生效）、云盘文件上传 |

13 个页面的读写都已走 `src/api`。开关 `VITE_USE_MOCK=true` 时命中 `src/api/mock.ts` 的内存 store（写操作会真实改内存数据，业务校验抛中文错误）；切到 `false` 后同一批函数直接打后端，前端页面代码不用再动。

尚未接入的：登录后的路由守卫与按钮级权限（`v-perm`），按当前约定暂缓。
