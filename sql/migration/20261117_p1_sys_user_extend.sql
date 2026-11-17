-- =============================================================
-- P1-1 sys_user 扩展 IM 字段（幂等，兼容 MySQL 5.7 / 8.0）
-- 执行：mysql -uroot -p ry-vue < 20261117_p1_sys_user_extend.sql
-- =============================================================
DROP PROCEDURE IF EXISTS p1_add_sys_user_col;
DELIMITER $$
CREATE PROCEDURE p1_add_sys_user_col()
BEGIN
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'signature') THEN
        ALTER TABLE sys_user ADD COLUMN signature varchar(200) NULL COMMENT '个性签名';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'department') THEN
        ALTER TABLE sys_user ADD COLUMN department varchar(100) NULL COMMENT '部门（文本，兼容IM历史数据）';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'position') THEN
        ALTER TABLE sys_user ADD COLUMN position varchar(100) NULL COMMENT '职位';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'last_online_time') THEN
        ALTER TABLE sys_user ADD COLUMN last_online_time datetime NULL COMMENT '最后在线时间';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'birthday') THEN
        ALTER TABLE sys_user ADD COLUMN birthday date NULL COMMENT '生日';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'user_status') THEN
        ALTER TABLE sys_user ADD COLUMN user_status varchar(255) NULL COMMENT '自定义状态文案';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'status_update_time') THEN
        ALTER TABLE sys_user ADD COLUMN status_update_time datetime NULL COMMENT '状态更新时间';
    END IF;
END$$
DELIMITER ;
CALL p1_add_sys_user_col();
DROP PROCEDURE IF EXISTS p1_add_sys_user_col;

-- 扩展列索引（在线状态常用查询）
DROP PROCEDURE IF EXISTS p1_add_sys_user_idx;
DELIMITER $$
CREATE PROCEDURE p1_add_sys_user_idx()
BEGIN
    IF NOT EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_last_online_time') THEN
        ALTER TABLE sys_user ADD INDEX idx_last_online_time(last_online_time);
    END IF;
END$$
DELIMITER ;
CALL p1_add_sys_user_idx();
DROP PROCEDURE IF EXISTS p1_add_sys_user_idx;
