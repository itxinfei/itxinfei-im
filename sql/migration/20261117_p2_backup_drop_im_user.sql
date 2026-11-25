-- =============================================================
-- P1-3 备份并删除 im_user（仅在 P2 迁移验证通过后执行）
-- 执行前确认：sys_user 已包含全部 im_user 数据且 IM 业务正常
-- =============================================================
SET NAMES utf8mb4;

-- 1. 备份（若已备份则跳过）
SET @bak_exists := (SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = DATABASE() AND table_name = 'im_user_bak_20261117');
SET @sql := IF(@bak_exists = 0,
    'CREATE TABLE im_user_bak_20261117 AS SELECT * FROM im_user',
    'SELECT ''备份表已存在，跳过'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 删除原表
DROP TABLE IF EXISTS im_user;

-- 3. 校验
SELECT COUNT(*) AS bak_rows FROM im_user_bak_20261117;
