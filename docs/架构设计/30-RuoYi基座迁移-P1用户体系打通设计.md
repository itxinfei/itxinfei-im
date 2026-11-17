# P1 用户体系打通设计（RuoYi 基座迁移）

> 目标：以若依 `sys_user` 为唯一用户表，`im_user` 字段全部并入 `sys_user`，删除 `im_user`。
> 关键原则：**保留原 `im_user.id` 作为 `sys_user.user_id`**，使 `im_*` 业务表的历史数据零回填、天然连贯。

---

## 一、字段映射

| im_user（旧） | sys_user（新） | 转换规则 |
|---|---|---|
| `id` | `user_id` | 直接沿用（**不重新生成**） |
| `username` | `user_name` | 直接 |
| `password` | `password` | 直接（均为 BCrypt `$2a$`，已实测兼容） |
| `nickname` | `nick_name` | 直接 |
| `avatar` | `avatar` | 直接 |
| `mobile` | `phonenumber` | 直接 |
| `email` | `email` | 直接 |
| `gender` (0保密/1男/2女) | `sex` ('0'男/'1'女/'2'未知) | `CASE gender WHEN 0 THEN '2' WHEN 1 THEN '0' WHEN 2 THEN '1' ELSE '2' END` |
| `status` (1正常/0禁用) | `status` ('0'正常/'1'停用) | `CASE status WHEN 1 THEN '0' ELSE '1' END` |
| `role` ('USER') | `sys_user_role` + `sys_role` | 映射到 `role_key='common'` |
| `signature` | **新增列** `signature` | 直接 |
| `department` | **新增列** `department` | 直接（文本保留，`dept_id` 置 NULL，部门模块后续对齐） |
| `position` | **新增列** `position` | 直接 |
| `last_online_time` | **新增列** `last_online_time` | 直接 |
| `birthday` | **新增列** `birthday` | 直接 |
| `user_status` | **新增列** `user_status` | 直接 |
| `status_update_time` | **新增列** `status_update_time` | 直接 |
| `create_time` / `update_time` | `create_time` / `update_time` | 直接 |
| — | `user_type` | 固定 `'00'` |
| — | `del_flag` | 固定 `'0'` |
| — | `create_by` / `update_by` | 固定 `'migration'` |

---

## 二、DDL：sys_user 扩展列

```sql
ALTER TABLE sys_user
  ADD COLUMN signature           varchar(200)  NULL COMMENT '个性签名',
  ADD COLUMN department          varchar(100)  NULL COMMENT '部门（文本，兼容IM）',
  ADD COLUMN position            varchar(100)  NULL COMMENT '职位',
  ADD COLUMN last_online_time    datetime      NULL COMMENT '最后在线时间',
  ADD COLUMN birthday            date          NULL COMMENT '生日',
  ADD COLUMN user_status         varchar(255)  NULL COMMENT '自定义状态文案',
  ADD COLUMN status_update_time  datetime      NULL COMMENT '状态更新时间';
```

> 幂等执行见迁移脚本中的存储过程判断（兼容 MySQL 5.7 / 8.0）。

---

## 三、迁移脚本（幂等，可重复执行）

文件：`sql/migration/20261117_p1_im_user_to_sys_user.sql`

要点：
1. 存储过程 `add_column_if_not_exists()` 判断 `information_schema.columns`，存在则跳过；
2. `INSERT ... ON DUPLICATE KEY UPDATE` 保证重复执行不产生脏数据；
3. 角色关联写入 `sys_user_role`（先清理该用户旧关联再插入）；
4. 迁移前后记录 `im_user` 行数与 `sys_user` 落库行数，输出校验；
5. **不删除 `im_user`**，验证通过后由独立脚本 `20261117_p2_backup_drop_im_user.sql` 先备份为 `im_user_bak_20261117` 再删除；
6. **重名保留**：`sys_user.user_name` 无唯一索引，若待迁移的 `im_user.username` 与现有 `sys_user.user_name` 重名，自动追加 `_legacy` 后缀（如旧库 admin → `admin_legacy`），保证用户保留且登录名不冲突；重名比较显式指定 `COLLATE utf8mb4_0900_ai_ci` 避免排序规则冲突。

```sql
-- 核心片段（完整脚本见文件）
INSERT INTO sys_user
  (user_id, user_name, nick_name, password, avatar, phonenumber, email,
   sex, status, signature, department, position, last_online_time,
   birthday, user_status, status_update_time,
   user_type, del_flag, create_by, update_by, create_time, update_time)
SELECT
  id,
  CASE WHEN EXISTS (SELECT 1 FROM sys_user s
                    WHERE s.user_name = username COLLATE utf8mb4_0900_ai_ci)
       THEN CONCAT(username, '_legacy') ELSE username END,
  nickname, password, IFNULL(avatar,''), IFNULL(mobile,''), IFNULL(email,''),
  CASE gender WHEN 0 THEN '2' WHEN 1 THEN '0' WHEN 2 THEN '1' ELSE '2' END,
  CASE status WHEN 1 THEN '0' ELSE '1' END,
  signature, department, position, last_online_time,
  birthday, user_status, status_update_time,
  '00', '0', 'migration', 'migration', create_time, update_time
FROM im_user
ON DUPLICATE KEY UPDATE
  nick_name = VALUES(nick_name), avatar = VALUES(avatar),
  phonenumber = VALUES(phonenumber), email = VALUES(email),
  sex = VALUES(sex), status = VALUES(status);
```

---

## 四、代码改造清单

### 4.1 实体与 Mapper
- `ImUser` 实体弃用 → 统一使用若依 `SysUser`（含新增扩展字段，需在 `SysUser` 补 7 个字段）
- `ImUserMapper` / `ImUserMapper.xml` 删除，查询改走 `SysUserMapper`
- 影响：`ImUserMapper`/`ImUserService` 被引用的 **35 个 Java 文件**、`im_user` 被引用的 **10 个 Mapper XML**

### 4.2 认证
- `ImAuthController` 登录/获取信息 → 复用若依 `TokenService` + `SecurityUtils.getUserId()`
- 旧 `com.ruoyi.im.util.JwtUtils`、`SecurityUtils`、`AuthenticationTokenFilter` 弃用
- WebSocket 握手鉴权改用若依 Token 校验

### 4.3 业务字段引用
- `nickname` → `nickName`、`mobile` → `phonenumber`、`gender` → `sex`、`role` → `roles`
- 自定义状态 `userStatus` / `statusUpdateTime` / `lastOnlineTime` 走新增扩展字段

### 4.4 数据库对象
- `im_user` 备份后删除（P1 验证通过再执行）
- `im_*` 业务表结构不变，`user_id` 语义即 `sys_user.user_id`

---

## 五、风险与回滚

| 风险 | 应对 |
|---|---|
| 字段语义差异（gender/status 取反）导致数据错乱 | 迁移脚本用显式 CASE；迁移后抽样校验 10 个用户 |
| `sys_user.user_id` 与若依自带 admin(1)/ry(2) 冲突 | im_user id 从 9 起，无冲突；脚本对已存在 user_id 走 UPDATE |
| 若依登录态与 IM WebSocket 不统一 | P1 先统一服务端会话，P2 改 WebSocket 握手 |
| 迁移误删 | `im_user` 先备份表，确认无误再删；备份表保留 30 天 |

**回滚**：`DROP` 扩展列风险高，采用反向脚本删除新增列 + 从 `im_user_bak_*` 还原。

---

## 六、验证方案

1. 迁移脚本执行两次，确认无报错、行数一致（幂等）
2. 校验：`sys_user` 中来自 im_user 的行数 = 71；抽样 `zhangsan` 的 `sex`/`status`/`signature`
3. 若依登录 `zhangsan/123456` 成功（BCrypt 兼容）
4. 启动 IM 业务（P2 后）验证会话/消息归属正确

---

## 七、实施顺序

1. `SysUser` 补 7 个扩展字段（实体 + 本地库 DDL）
2. 编写并执行幂等迁移脚本
3. 数据校验
4. 改造认证与用户查询代码（编译 + 单测）
5. 备份并删除 `im_user`
6. 提交
