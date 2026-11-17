-- =============================================================
-- P1-2 im_user 数据迁移到 sys_user（幂等，可重复执行）
-- 前提：先执行 20261117_p1_sys_user_extend.sql
-- 核心：sys_user.user_id = im_user.id（历史业务表 user_id 零回填）
-- =============================================================
SET NAMES utf8mb4;

-- 1. 用户主体迁移
INSERT INTO sys_user
    (user_id, user_name, nick_name, password, avatar, phonenumber, email,
     sex, status, signature, department, position, last_online_time,
     birthday, user_status, status_update_time,
     user_type, del_flag, create_by, update_by, create_time, update_time)
SELECT
    u.id,
    CASE WHEN EXISTS (SELECT 1 FROM sys_user s
                      WHERE s.user_name = u.username COLLATE utf8mb4_0900_ai_ci)
         THEN CONCAT(u.username, '_legacy')
         ELSE u.username END,
    u.nickname,
    u.password,
    IFNULL(u.avatar, ''),
    IFNULL(u.mobile, ''),
    IFNULL(u.email, ''),
    CASE u.gender WHEN 0 THEN '2' WHEN 1 THEN '0' WHEN 2 THEN '1' ELSE '2' END,
    CASE u.status WHEN 1 THEN '0' ELSE '1' END,
    u.signature,
    u.department,
    u.position,
    u.last_online_time,
    u.birthday,
    u.user_status,
    u.status_update_time,
    '00', '0', 'migration', 'migration', u.create_time, u.update_time
FROM im_user u
ON DUPLICATE KEY UPDATE
    nick_name = VALUES(nick_name),
    avatar = VALUES(avatar),
    phonenumber = VALUES(phonenumber),
    email = VALUES(email),
    sex = VALUES(sex),
    status = VALUES(status),
    signature = VALUES(signature),
    department = VALUES(department),
    position = VALUES(position),
    last_online_time = VALUES(last_online_time),
    birthday = VALUES(birthday),
    user_status = VALUES(user_status),
    status_update_time = VALUES(status_update_time);

-- 2. 角色关联（USER->common, ADMIN/SUPER_ADMIN->admin）
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id,
       CASE WHEN u.role = 'ADMIN' OR u.role = 'SUPER_ADMIN'
            THEN (SELECT role_id FROM sys_role WHERE role_key = 'admin' LIMIT 1)
            ELSE (SELECT role_id FROM sys_role WHERE role_key = 'common' LIMIT 1)
       END
FROM im_user u
WHERE (SELECT role_id FROM sys_role WHERE role_key = 'admin' LIMIT 1) IS NOT NULL
ON DUPLICATE KEY UPDATE user_id = VALUES(user_id);

-- 3. 校验输出
SELECT 'im_user 源行数' AS item, COUNT(*) AS cnt FROM im_user
UNION ALL
SELECT 'sys_user 来自im行数', COUNT(*) FROM sys_user s
    WHERE s.user_id IN (SELECT id FROM im_user);
