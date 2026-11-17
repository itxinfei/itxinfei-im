-- ============================================================
-- 心飞IM P2.2 增量：修复数据库表结构漂移（实体 vs 库表）
-- 背景：历史 sql/im.sql 仅包含部分 ALTER 索引语句，列变更未落库，
--       导致实体字段（如 announcement_type / call_type）在库中不存在，
--       接口报 Unknown column。
-- 适用库：ry-vue
-- ============================================================

SET NAMES utf8mb4;

-- 1) im_announcement：type 重命名为 announcement_type（保留数据）
ALTER TABLE `im_announcement`
  CHANGE COLUMN `type` `announcement_type` varchar(20) NULL DEFAULT NULL COMMENT '公告类型';

-- 2) im_video_call：type 重命名为 call_type；补齐多人通话字段
ALTER TABLE `im_video_call`
  CHANGE COLUMN `type` `call_type` varchar(20) NULL DEFAULT NULL COMMENT '通话类型：VIDEO视频 VOICE语音',
  ADD COLUMN `conversation_id` bigint NULL DEFAULT NULL COMMENT '会话ID',
  ADD COLUMN `call_mode` varchar(20) NULL DEFAULT NULL COMMENT '通话模式：PRIVATE单聊 GROUP群组',
  ADD COLUMN `max_participants` int NULL DEFAULT NULL COMMENT '最大参与者数量',
  ADD COLUMN `current_participants` int NULL DEFAULT NULL COMMENT '当前参与者数量',
  ADD COLUMN `reject_reason` varchar(200) NULL DEFAULT NULL COMMENT '拒绝原因',
  ADD COLUMN `room_id` varchar(64) NULL DEFAULT NULL COMMENT 'WebRTC房间标识';

-- 3) im_video_meeting_participant：补齐参会状态字段
ALTER TABLE `im_video_meeting_participant`
  ADD COLUMN `status` varchar(20) NULL DEFAULT NULL COMMENT '参与状态：INVITED/ACCEPTED/JOINED/LEFT/REJECTED',
  ADD COLUMN `is_video_off` tinyint(1) NULL DEFAULT 0 COMMENT '是否关闭视频：0否 1是',
  ADD COLUMN `is_sharing` tinyint(1) NULL DEFAULT 0 COMMENT '是否正在共享屏幕：0否 1是',
  ADD COLUMN `device_type` varchar(20) NULL DEFAULT NULL COMMENT '设备类型',
  ADD COLUMN `ip_address` varchar(64) NULL DEFAULT NULL COMMENT 'IP地址';

-- 4) im_ding_message：补齐 DING 强提醒字段
ALTER TABLE `im_ding_message`
  ADD COLUMN `conversation_id` bigint NULL DEFAULT NULL COMMENT '会话ID',
  ADD COLUMN `target_users` text NULL COMMENT '目标用户ID列表（JSON）',
  ADD COLUMN `send_count` int NULL DEFAULT 0 COMMENT '发送人数';

-- 5) 建表：机器人消息日志
CREATE TABLE IF NOT EXISTS `im_bot_message_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `bot_id` bigint NULL DEFAULT NULL COMMENT '机器人ID',
  `rule_id` bigint NULL DEFAULT NULL COMMENT '触发规则ID',
  `group_id` bigint NULL DEFAULT NULL COMMENT '群组ID',
  `trigger_user_id` bigint NULL DEFAULT NULL COMMENT '触发用户ID',
  `trigger_message` text NULL COMMENT '触发的消息内容',
  `reply_message` text NULL COMMENT '机器人回复内容',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_bot_id` (`bot_id`) USING BTREE,
  INDEX `idx_group_id` (`group_id`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机器人消息日志';

-- 6) 建表：DING 已读记录
CREATE TABLE IF NOT EXISTS `im_ding_read` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '已读记录ID',
  `ding_id` bigint NOT NULL COMMENT 'DING消息ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `read_time` datetime NULL DEFAULT NULL COMMENT '已读时间',
  `device_type` varchar(20) NULL DEFAULT NULL COMMENT '设备类型：WEB/MOBILE/DESKTOP',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ding_user` (`ding_id`, `user_id`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'DING消息已读记录';
