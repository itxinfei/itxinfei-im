-- ============================================================
-- 心飞IM P2.2 增量：补建公告子表（点赞 / 已读 / 评论）
-- 背景：sql/im.sql 中这 3 张表仅有 ALTER 索引语句，缺少 CREATE TABLE，
--       导致公告分页、点赞、评论、已读接口报 Table doesn't exist。
-- 适用库：ry-vue
-- ============================================================

SET NAMES utf8mb4;

-- 公告点赞记录
CREATE TABLE IF NOT EXISTS `im_announcement_like` (
  `id`              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `announcement_id` BIGINT   NOT NULL COMMENT '公告ID',
  `user_id`         BIGINT   NOT NULL COMMENT '用户ID',
  `like_time`       DATETIME NULL DEFAULT NULL COMMENT '点赞时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_announcement` (`user_id`, `announcement_id`) USING BTREE,
  INDEX `idx_announcement_id` (`announcement_id`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告点赞记录';

-- 公告已读记录
CREATE TABLE IF NOT EXISTS `im_announcement_read` (
  `id`              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `announcement_id` BIGINT   NOT NULL COMMENT '公告ID',
  `user_id`         BIGINT   NOT NULL COMMENT '用户ID',
  `read_time`       DATETIME NULL DEFAULT NULL COMMENT '已读时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_announcement` (`user_id`, `announcement_id`) USING BTREE,
  INDEX `idx_announcement_id` (`announcement_id`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告已读记录';

-- 公告评论
CREATE TABLE IF NOT EXISTS `im_announcement_comment` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `announcement_id`  BIGINT        NOT NULL COMMENT '公告ID',
  `user_id`          BIGINT        NOT NULL COMMENT '用户ID',
  `content`          VARCHAR(1000) NOT NULL COMMENT '评论内容',
  `parent_id`        BIGINT        NULL DEFAULT 0 COMMENT '父评论ID，0表示根评论',
  `reply_to_user_id` BIGINT        NULL DEFAULT NULL COMMENT '被回复用户ID',
  `create_time`      DATETIME      NULL DEFAULT NULL COMMENT '创建时间',
  `is_deleted`       TINYINT       NULL DEFAULT 0 COMMENT '是否删除：0否 1是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_announcement_id` (`announcement_id`) USING BTREE,
  INDEX `idx_parent_id` (`parent_id`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告评论';
