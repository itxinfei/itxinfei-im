-- ============================================================
-- 心飞 IM 建库脚本（结构 + 初始化字典）
--
-- 内容：123 张表结构、索引，以及权限/角色/字典/系统配置等初始化数据
-- 不含：用户、好友、消息、群组、审批等业务数据
-- 默认管理员：admin / 123456（BCrypt），首次登录后请立即修改
-- 需要带演示数据的版本请向作者索取
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `im_ai_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_ai_config` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `provider` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '供应商：qwen/openai/ernie/spark/anthropic',
  `model_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模型名称',
  `display_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '显示名称',
  `api_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'API Key',
  `api_secret` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'API Secret（部分需要）',
  `api_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'API 地址（代理用）',
  `app_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'APP ID（讯飞需要）',
  `is_enabled` tinyint DEFAULT '1' COMMENT '是否启用：0-禁用 1-启用',
  `is_default` tinyint DEFAULT '0' COMMENT '是否默认模型：0-否 1-是',
  `sort_order` int DEFAULT '0' COMMENT '排序号',
  `status` tinyint DEFAULT '1' COMMENT '状态：0-禁用 1-正常',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` tinyint DEFAULT '0' COMMENT '删除标志：0-存在 1-删除',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_provider` (`provider`) USING BTREE,
  KEY `idx_is_enabled` (`is_enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='AI大模型配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_ai_conversation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_ai_conversation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conversation_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '对话会话ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '对话标题',
  `model_id` bigint DEFAULT NULL COMMENT '使用的模型ID',
  `last_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '最后一条消息预览',
  `model_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '使用的模型',
  `message_count` int DEFAULT '0' COMMENT '消息数量',
  `last_active_time` datetime DEFAULT NULL COMMENT '最后活跃时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` int DEFAULT '0' COMMENT '删除标志：0-存在 1-删除',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_last_active_time` (`last_active_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2027633964937060355 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='AI对话历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_announcement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_announcement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告内容',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT '公告类型',
  `priority` int DEFAULT '0' COMMENT '优先级',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'DRAFT' COMMENT '状态（DRAFT草稿 PUBLISHED已发布 EXPIRED已过期 WITHDRAWN已撤回）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `publisher_id` bigint DEFAULT NULL COMMENT '发布人ID',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `expiry_time` datetime DEFAULT NULL COMMENT '过期时间',
  `department_id` bigint DEFAULT NULL COMMENT '部门ID',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '目标范围',
  `target_ids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '目标ID列表',
  `attachments` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '附件',
  `is_pinned` tinyint(1) DEFAULT '0' COMMENT '是否置顶',
  `allow_comment` tinyint(1) DEFAULT '1' COMMENT '是否允许评论',
  `view_count` int DEFAULT '0' COMMENT '阅读次数',
  `like_count` int DEFAULT '0' COMMENT '点赞数',
  `comment_count` int DEFAULT '0' COMMENT '评论数',
  `read_count` int DEFAULT '0' COMMENT '已读人数',
  `total_target_count` int DEFAULT '0' COMMENT '目标总人数',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_status_time` (`status`,`publish_time`) USING BTREE,
  KEY `idx_publisher` (`publisher_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=145 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='系统公告表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_app_shortcut`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_app_shortcut` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `app_id` bigint NOT NULL COMMENT '应用ID',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否固定: 0否 1是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_app` (`user_id`,`app_id`) USING BTREE,
  KEY `idx_user` (`user_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='应用快捷方式表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_app_usage`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_app_usage` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `app_id` bigint NOT NULL,
  `usage_time` datetime NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_usage` (`user_id`,`usage_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_application`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_application` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '应用ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '应用名称',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '应用编码',
  `icon` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '应用图标',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分类: OFFICE办公 DATA数据 TOOLS工具 CUSTOM自定义',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '应用描述',
  `app_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '类型: ROUTE路由 IFRAME内嵌 LINK链接',
  `app_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '应用地址',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否系统应用: 0否 1是',
  `is_visible` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否可见: 0否 1是',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `permissions` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '权限(JSON)',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_code` (`code`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='应用表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `template_id` bigint NOT NULL COMMENT '模板ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '申请标题',
  `applicant_id` bigint NOT NULL COMMENT '申请人ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING待审批 APPROVED已通过 REJECTED已拒绝 CANCELLED已取消',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前审批节点ID',
  `form_data` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '表单数据(JSON)',
  `attachments` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件(JSON)',
  `apply_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_applicant` (`applicant_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_template` (`template_id`) USING BTREE,
  KEY `idx_applicant_status` (`applicant_id`,`status`,`apply_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=121 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_cc`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_cc` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '抄送ID',
  `approval_id` bigint NOT NULL COMMENT '审批ID',
  `user_id` bigint NOT NULL COMMENT '被抄送人ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'CC' COMMENT '抄送类型',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_approval_id` (`approval_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批抄送表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `approval_id` bigint NOT NULL COMMENT '审批ID',
  `node_id` bigint DEFAULT NULL COMMENT '节点ID',
  `user_id` bigint NOT NULL COMMENT '评论人ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '评论内容',
  `parent_id` bigint DEFAULT NULL COMMENT '父评论ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_approval_id` (`approval_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_form_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_form_data` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `approval_id` bigint NOT NULL COMMENT '申请ID',
  `field_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '字段键',
  `field_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '字段值',
  `field_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '字段类型',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_approval` (`approval_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批表单数据表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  `template_id` bigint NOT NULL COMMENT '模板ID',
  `node_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '节点键',
  `node_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '节点名称',
  `node_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '节点类型: APPROVE审批 CC抄送 CONDITION条件 PARALLEL并行',
  `approvers` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '审批人(JSON)',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_template` (`template_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=166 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批节点表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `approval_id` bigint NOT NULL COMMENT '申请ID',
  `node_id` bigint NOT NULL COMMENT '节点ID',
  `approver_id` bigint NOT NULL COMMENT '审批人ID',
  `action` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '操作: APPROVE同意 REJECT拒绝 TRANSFER转办 ADD_SIGN加签',
  `comment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批意见',
  `attachments` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件(JSON)',
  `action_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_approval` (`approval_id`) USING BTREE,
  KEY `idx_approver` (`approver_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=171 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板名称',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板编码',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '类别: 请假/报销/出差/其他',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '描述',
  `form_schema` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '表单配置(JSON)',
  `flow_config` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '流程配置(JSON)',
  `icon` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '图标',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否系统模板: 0否 1是',
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE有效 DISABLED禁用',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_code` (`code`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=32 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批模板表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_approval_urge`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_approval_urge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '催办ID',
  `approval_id` bigint NOT NULL COMMENT '审批ID',
  `user_id` bigint NOT NULL COMMENT '催办人ID',
  `target_user_id` bigint NOT NULL COMMENT '被催办人ID',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '催办内容',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_approval_id` (`approval_id`) USING BTREE,
  KEY `idx_target_user_id` (`target_user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审批催办表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '打卡ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `attendance_date` date NOT NULL COMMENT '打卡日期',
  `check_in_time` datetime DEFAULT NULL COMMENT '上班打卡时间',
  `check_out_time` datetime DEFAULT NULL COMMENT '下班打卡时间',
  `check_in_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'NORMAL' COMMENT '上班打卡状态（NORMAL正常 LATE迟到 ABSENT缺卡）',
  `check_out_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'NORMAL' COMMENT '下班打卡状态（NORMAL正常 EARLY早退 ABSENT缺卡）',
  `work_minutes` int DEFAULT NULL COMMENT '工作时长（分钟）',
  `attendance_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'WORK' COMMENT '打卡类型（WORK工作日 OVERTIME加班 WEEKEND周末）',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `check_in_location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上班打卡位置（JSON格式）',
  `check_out_location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '下班打卡位置（JSON格式）',
  `device_info` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '设备信息',
  `approve_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审批状态（PENDING待审批 APPROVED已通过 REJECTED已拒绝）',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_comment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审批意见',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_date` (`user_id`,`attendance_date`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_attendance_date` (`attendance_date`) USING BTREE,
  KEY `idx_approve_status` (`approve_status`) USING BTREE,
  KEY `idx_user_date_status` (`user_id`,`attendance_date`,`approve_status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=73 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='考勤记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '考勤组ID',
  `group_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '考勤组名称',
  `manager_id` bigint NOT NULL COMMENT '考勤组负责人ID',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '考勤组描述',
  `attendance_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '考勤类型：FIXED固定班次, FLEXIBLE弹性班次, FREE自由打卡',
  `check_method` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '打卡方式：FACE人脸, LOCATION地理位置, WIFI Wi-Fi, MIXED混合',
  `work_start_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '上班时间（HH:mm:ss）',
  `work_end_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '下班时间（HH:mm:ss）',
  `check_in_before` int DEFAULT NULL COMMENT '打卡有效开始时间（上班前多少分钟有效）',
  `late_tolerance` int DEFAULT NULL COMMENT '晚到容忍时间（分钟）',
  `early_tolerance` int DEFAULT NULL COMMENT '早退容忍时间（分钟）',
  `work_days` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '工作日配置（JSON：1-7表示周一到周日）',
  `need_check_in` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否需要打卡',
  `allow_remote` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否允许外勤打卡',
  `check_range` int DEFAULT NULL COMMENT '打卡有效范围（米）',
  `check_location` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '打卡地点（JSON格式：经纬度、地址）',
  `wifi_ssid` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Wi-Fi名称（当打卡方式包含WIFI时）',
  `auto_attendance` tinyint(1) NOT NULL DEFAULT '0' COMMENT '自动考勤',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE启用, DISABLED禁用',
  `creator_id` bigint NOT NULL COMMENT '创建人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_manager_id` (`manager_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='考勤组表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_group_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_group_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '成员ID',
  `group_id` bigint NOT NULL COMMENT '考勤组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户名称（冗余）',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MEMBER' COMMENT '成员角色：ADMIN管理员, MEMBER普通成员',
  `join_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入组时间',
  `leave_time` datetime DEFAULT NULL COMMENT '离组时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE在职, LEFT已离组',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='考勤组成员表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_holiday`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_holiday` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '假期ID',
  `holiday_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '假期名称',
  `holiday_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '假期类型：LEGAL法定假期, ADJUSTMENT调休, CUSTOM自定义',
  `start_date` date NOT NULL COMMENT '开始日期',
  `end_date` date NOT NULL COMMENT '结束日期',
  `days` int NOT NULL COMMENT '天数',
  `is_workday` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否需要上班（调休时为true）',
  `year` int NOT NULL COMMENT '年份',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_year` (`year`) USING BTREE,
  KEY `idx_date_range` (`start_date`,`end_date`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='考勤假期表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '排班ID',
  `group_id` bigint NOT NULL COMMENT '考勤组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `shift_id` bigint DEFAULT NULL COMMENT '班次ID',
  `schedule_date` date NOT NULL COMMENT '排班日期',
  `schedule_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '排班类型：WORK工作日, REST休息日, HOLIDAY法定假日',
  `need_check_in` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否需要打卡',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_date` (`user_id`,`schedule_date`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_schedule_date` (`schedule_date`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='考勤排班表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_shift`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_shift` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '班次ID',
  `group_id` bigint NOT NULL COMMENT '考勤组ID',
  `shift_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '班次名称',
  `shift_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '班次类型：NORMAL正常班, NIGHT夜班, FLEXIBLE弹性班',
  `work_start_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '上班时间（HH:mm:ss）',
  `work_end_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '下班时间（HH:mm:ss）',
  `check_in_before` int DEFAULT NULL COMMENT '打卡有效开始时间（上班前多少分钟）',
  `check_out_after` int DEFAULT NULL COMMENT '打卡有效结束时间（下班后多少分钟）',
  `late_tolerance` int DEFAULT NULL COMMENT '晚到容忍时间（分钟）',
  `early_tolerance` int DEFAULT NULL COMMENT '早退容忍时间（分钟）',
  `break_start_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '休息开始时间（HH:mm:ss）',
  `break_end_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '休息结束时间（HH:mm:ss）',
  `work_minutes` int DEFAULT NULL COMMENT '工作时长（分钟）',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '颜色标识',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序号',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE启用, DISABLED禁用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='考勤班次表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_attendance_statistics`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_attendance_statistics` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '统计ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `statistics_month` char(7) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '统计年月（yyyy-MM）',
  `attendance_days` int DEFAULT '0' COMMENT '出勤天数',
  `leave_days` int DEFAULT '0' COMMENT '请假天数',
  `overtime_days` int DEFAULT '0' COMMENT '加班天数',
  `late_count` int DEFAULT '0' COMMENT '迟到次数',
  `early_count` int DEFAULT '0' COMMENT '早退次数',
  `absent_count` int DEFAULT '0' COMMENT '缺卡次数',
  `actual_work_hours` decimal(10,2) DEFAULT '0.00' COMMENT '实际工作时长（小时）',
  `standard_work_hours` decimal(10,2) DEFAULT '0.00' COMMENT '标准工作时长（小时）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_month` (`user_id`,`statistics_month`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_statistics_month` (`statistics_month`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='考勤统计表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_audit_export_request`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_audit_export_request` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '请求ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `export_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '导出类型: MESSAGE消息 FILE文件 USER用户',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '导出原因',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING待审批 APPROVED已批准 REJECTED已拒绝 EXPIRED已过期',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approved_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approval_remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批备注',
  `export_file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '导出文件路径',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_approver_id` (`approver_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1120 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审计导出请求表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_audit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint DEFAULT NULL COMMENT '操作用户ID',
  `operation_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '操作类型: LOGIN登录 LOGOUT登出 SEND_MESSAGE发送消息 DELETE_MESSAGE删除消息 CREATE_GROUP创建群组 JOIN_GROUP加入群组 LEAVE_GROUP退出群组 ADD_FRIEND添加好友 DELETE_FRIEND删除好友等',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '目标类型: USER用户 MESSAGE消息 GROUP群组 CONVERSATION会话 FRIEND好友',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID',
  `operation_result` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SUCCESS' COMMENT '操作结果: SUCCESS成功 FAILED失败',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误信息',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'IP地址',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户代理',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_operation_type` (`operation_type`) USING BTREE,
  KEY `idx_target_type` (`target_type`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_operation_result` (`operation_result`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=12216 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='审计日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_backup`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_backup` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '备份ID',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '备份文件名',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备份描述',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件路径',
  `file_size` bigint NOT NULL COMMENT '文件大小',
  `backup_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '备份类型',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '状态',
  `creator_id` bigint DEFAULT NULL COMMENT '备份人ID',
  `creator_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备份人名称',
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '错误信息（失败时记录）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_backup_type` (`backup_type`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_creator_id` (`creator_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=121 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='数据备份表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_chat_background`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_chat_background` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `conversation_id` bigint DEFAULT NULL COMMENT '会话ID（NULL表示全局背景）',
  `background_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'default' COMMENT '背景类型：default默认 color纯色 image图片',
  `background_value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '背景值（颜色值或图片URL）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_conversation` (`user_id`,`conversation_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='聊天背景设置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_cloud_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_cloud_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `file_asset_id` bigint DEFAULT NULL COMMENT '关联的文件资产ID',
  `folder_id` bigint NOT NULL COMMENT '所在文件夹ID',
  `file_name` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件名称（可包含后缀）',
  `file_size` bigint NOT NULL DEFAULT '0' COMMENT '文件大小（字节）',
  `file_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件类型：document文档, image图片, video视频, audio音频, archive压缩包, other其他',
  `file_ext` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件扩展名',
  `mime_type` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'MIME类型',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `uploader_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '上传者名称（冗余）',
  `tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件标签（逗号分隔）',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '文件描述',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `preview_count` int NOT NULL DEFAULT '0' COMMENT '预览权次数',
  `access_permission` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PRIVATE' COMMENT '访问权限：PRIVATE私有, DEPARTMENT部门可见, PUBLIC公开',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已删除',
  `delete_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_folder_id` (`folder_id`) USING BTREE,
  KEY `idx_uploader_id` (`uploader_id`) USING BTREE,
  KEY `idx_file_type` (`file_type`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_folder_active` (`folder_id`,`is_deleted`) USING BTREE,
  KEY `idx_uploader_active` (`uploader_id`,`is_deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='企业云盘文件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_cloud_file_share`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_cloud_file_share` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分享ID',
  `share_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分享类型：FILE文件, FOLDER文件夹',
  `resource_id` bigint NOT NULL COMMENT '文件或文件夹ID',
  `sharer_id` bigint NOT NULL COMMENT '分享者ID',
  `share_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分享码（唯一）',
  `share_link` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '分享链接',
  `access_password` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '访问密码',
  `expire_days` int NOT NULL DEFAULT '0' COMMENT '有效期天数，0表示永久',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `allow_download` tinyint(1) NOT NULL DEFAULT '1' COMMENT '允许下载：true允许, false禁止',
  `allow_preview` tinyint(1) NOT NULL DEFAULT '1' COMMENT '允许预览：true允许, false禁止',
  `view_count` int NOT NULL DEFAULT '0' COMMENT '访问次数',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE有效, EXPIRED已过期, CANCELLED已取消',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_share_code` (`share_code`) USING BTREE,
  KEY `idx_sharer_id` (`sharer_id`) USING BTREE,
  KEY `idx_resource` (`share_type`,`resource_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_share_code` (`share_code`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='企业云盘文件分享表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_cloud_file_version`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_cloud_file_version` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '版本ID',
  `cloud_file_id` bigint NOT NULL COMMENT '云盘文件ID',
  `file_asset_id` bigint NOT NULL COMMENT '文件资产ID',
  `version_number` int NOT NULL COMMENT '版本号',
  `version_note` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '版本说明',
  `file_size` bigint NOT NULL COMMENT '文件大小',
  `operator_id` bigint NOT NULL COMMENT '操作者ID',
  `operator_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作者名称（冗余）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_cloud_file_id` (`cloud_file_id`) USING BTREE,
  KEY `idx_version_number` (`cloud_file_id`,`version_number`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='企业云盘文件版本表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_cloud_folder`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_cloud_folder` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件夹ID',
  `folder_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件夹名称',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父文件夹ID，0表示根目录',
  `owner_id` bigint NOT NULL COMMENT '所有者ID',
  `owner_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '所有者类型：USER个人, DEPARTMENT部门, COMPANY公司',
  `department_id` bigint DEFAULT NULL COMMENT '部门ID（当owner_type为DEPARTMENT时）',
  `folder_path` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件夹路径',
  `level` int NOT NULL DEFAULT '0' COMMENT '层级深度',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序号',
  `access_permission` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PRIVATE' COMMENT '访问权限：PRIVATE私有, DEPARTMENT部门可见, PUBLIC公开',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已删除',
  `delete_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE,
  KEY `idx_owner_id` (`owner_id`,`owner_type`) USING BTREE,
  KEY `idx_department_id` (`department_id`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_parent_owner` (`parent_id`,`owner_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='企业云盘文件夹表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_conversation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_conversation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '类型: PRIVATE私聊 GROUP群聊',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID(私聊时为对方用户ID,群聊时为群组ID)',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会话名称',
  `avatar` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会话头像',
  `last_message_id` bigint DEFAULT NULL COMMENT '最后一条消息ID',
  `last_message_time` datetime DEFAULT NULL COMMENT '最后消息时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `is_sensitive` tinyint DEFAULT '0' COMMENT '是否敏感会话：0=否, 1=是',
  `sensitive_level` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'NORMAL' COMMENT '敏感级别：NORMAL=普通, CONFIDENTIAL=机密, SECRET=绝密',
  `no_forward` tinyint DEFAULT '0' COMMENT '禁止转发：0=允许, 1=禁止',
  `no_copy` tinyint DEFAULT '0' COMMENT '禁止复制：0=允许, 1=禁止',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_type` (`type`) USING BTREE,
  KEY `idx_target_id` (`target_id`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_type_target` (`type`,`target_id`) USING BTREE,
  KEY `idx_last_message_time` (`last_message_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=86 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会话表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_conversation_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_conversation_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '成员ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '群昵称',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MEMBER' COMMENT '角色: OWNER所有者 MEMBER成员',
  `unread_count` int NOT NULL DEFAULT '0' COMMENT '未读数',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶: 0否 1是',
  `pinned_time` datetime DEFAULT NULL COMMENT '置顶时间',
  `is_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否免打扰: 0否 1是',
  `last_read_message_id` bigint DEFAULT NULL COMMENT '最后已读消息ID',
  `last_read_time` datetime DEFAULT NULL COMMENT '最后已读时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_archived` tinyint DEFAULT '0' COMMENT '是否归档：0=否, 1=是',
  `draft_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '草稿内容',
  `draft_time` datetime DEFAULT NULL COMMENT '草稿保存时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_conversation_user` (`conversation_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_unread_count` (`unread_count`) USING BTREE,
  KEY `idx_is_pinned` (`is_pinned`) USING BTREE,
  KEY `idx_is_muted` (`is_muted`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_update_time` (`update_time`) USING BTREE,
  KEY `idx_user_archived` (`user_id`,`is_archived`,`is_deleted`) USING BTREE,
  KEY `idx_user_active` (`user_id`,`is_deleted`,`is_pinned`) USING BTREE,
  KEY `idx_conv_unread` (`conversation_id`,`is_deleted`,`unread_count`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=670 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会话成员表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_conversation_setting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_conversation_setting` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶: 0否 1是',
  `pinned_time` datetime DEFAULT NULL COMMENT '置顶时间',
  `is_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否免打扰: 0否 1是',
  `is_archived` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否归档: 0否 1是',
  `draft_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '草稿内容',
  `draft_time` datetime DEFAULT NULL COMMENT '草稿保存时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_conversation_user` (`conversation_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_is_pinned` (`is_pinned`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会话用户设置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_conversation_sync_point`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_conversation_sync_point` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `device_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备ID',
  `last_sync_time` bigint unsigned NOT NULL DEFAULT '0' COMMENT '最后同步时间戳(毫秒)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_device` (`user_id`,`device_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_update_time` (`update_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='IM会话同步点表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_department`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_department` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '部门名称',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父部门ID，根部门为0',
  `ancestors` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '祖级列表，逗号分隔，如：0,1,2',
  `order_num` int NOT NULL DEFAULT '0' COMMENT '显示顺序，数字越小越靠前',
  `leader_id` bigint DEFAULT NULL COMMENT '负责人用户ID',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `status` tinyint(1) NOT NULL DEFAULT '0' COMMENT '部门状态: 0=正常, 1=停用',
  `del_flag` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标志: 0=存在, 1=删除',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部门描述',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=201 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_department_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_department_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '关系ID',
  `department_id` bigint NOT NULL COMMENT '部门ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `is_primary` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否为主部门: 0=否, 1=是',
  `position` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '职位名称',
  `join_time` datetime DEFAULT NULL COMMENT '入职时间',
  `leave_time` datetime DEFAULT NULL COMMENT '离职时间',
  `status` tinyint(1) NOT NULL DEFAULT '0' COMMENT '状态: 0=在职, 1=离职',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_department_id` (`department_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_is_primary` (`is_primary`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=201 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='部门成员关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_ding_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_ding_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'DING ID',
  `sender_id` bigint NOT NULL COMMENT '发送者ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'DING内容',
  `ding_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'APP' COMMENT 'DING类型（APP应用 SMS短信 PHONE电话）',
  `priority` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'NORMAL' COMMENT '优先级：URGENT紧急/NORMAL普通',
  `is_urgent` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否紧急（0否 1是）',
  `schedule_time` datetime DEFAULT NULL COMMENT '定时发送时间（为空则立即发送）',
  `send_time` datetime NOT NULL COMMENT '实际发送时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'DRAFT' COMMENT '状态（DRAFT草稿 SENDING发送中 SENT已发送 CANCELLED已取消 FAILED失败）',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `receipt_required` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否需要回执（0否 1是）',
  `total_count` int NOT NULL DEFAULT '0' COMMENT '总接收人数',
  `read_count` int NOT NULL DEFAULT '0' COMMENT '已读人数',
  `confirmed_count` int NOT NULL DEFAULT '0' COMMENT '已确认人数',
  `attachment` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件URL',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_sender_id` (`sender_id`) USING BTREE,
  KEY `idx_send_time` (`send_time`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_schedule_time` (`schedule_time`) USING BTREE,
  KEY `idx_priority` (`priority`) USING BTREE,
  KEY `idx_expire_time` (`expire_time`) USING BTREE,
  KEY `idx_sender` (`sender_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=81 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='钉钉消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_ding_receipt`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_ding_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '回执ID',
  `ding_id` bigint NOT NULL COMMENT 'DING ID',
  `receiver_id` bigint NOT NULL COMMENT '接收者ID',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `confirmed` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否确认（0未确认 1已确认）',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_ding_receiver` (`ding_id`,`receiver_id`) USING BTREE,
  KEY `idx_receiver_id` (`receiver_id`) USING BTREE,
  KEY `idx_read_time` (`read_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='DING回执表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_ding_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_ding_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板名称',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板内容',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分类（MEETING会议 WORK工作 NOTICE通知 REMIND提醒）',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否系统模板（0否 1是）',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态（ACTIVE启用 DISABLED停用）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='DING模板表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文档ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文档标题',
  `doc_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'doc' COMMENT '文档类型（doc=文档, sheet=表格, mind=思维导图）',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '文档内容（HTML/JSON格式）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'draft' COMMENT '文档状态（draft=草稿, published=已发布, archived=已归档）',
  `owner_id` bigint NOT NULL COMMENT '所有者ID',
  `folder_id` bigint DEFAULT NULL COMMENT '所属文件夹ID',
  `is_starred` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否收藏',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除（回收站）',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `auto_delete_days` int DEFAULT NULL COMMENT '自动删除天数（回收站）',
  `last_modified_by` bigint DEFAULT NULL COMMENT '最后修改者ID',
  `last_modified_time` datetime DEFAULT NULL COMMENT '最后修改时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `version` int NOT NULL DEFAULT '1' COMMENT '版本号',
  `parent_id` bigint DEFAULT NULL COMMENT '父文档ID（用于文档关联）',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_owner_id` (`owner_id`) USING BTREE,
  KEY `idx_folder_id` (`folder_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='在线文档表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document_collaborator`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document_collaborator` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '协作者ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户名称（冗余）',
  `user_avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户头像（冗余）',
  `permission` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '协作权限：EDIT编辑, COMMENT评论, VIEW查看',
  `inviter_id` bigint DEFAULT NULL COMMENT '邀请者ID',
  `join_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `last_active_time` datetime DEFAULT NULL COMMENT '最后活跃时间',
  `online_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'OFFLINE' COMMENT '在线状态：ONLINE在线, OFFLINE离线',
  `cursor_position` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '光标位置（JSON格式）',
  `selection_range` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '当前选择范围（JSON格式）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_document_user` (`document_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_online_status` (`online_status`) USING BTREE,
  KEY `idx_document_user` (`document_id`,`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文档协作者表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `user_id` bigint NOT NULL COMMENT '评论者ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '评论内容',
  `parent_id` bigint DEFAULT NULL COMMENT '父评论ID（用于回复）',
  `selected_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '选中的文本（用于高亮评论）',
  `selection_offset` int DEFAULT NULL COMMENT '选中文本的偏移量',
  `is_resolved` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已解决',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_document_id` (`document_id`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文档评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document_operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document_operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `user_id` bigint NOT NULL COMMENT '操作用户ID',
  `user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户名称（冗余）',
  `operation_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '操作类型：INSERT插入, DELETE删除, UPDATE修改, FORMAT格式化',
  `position` int DEFAULT NULL COMMENT '操作位置（偏移量）',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '操作内容（被删除/插入的内容）',
  `content_length` int DEFAULT NULL COMMENT '内容长度',
  `before_version` int DEFAULT NULL COMMENT '操作前的版本号',
  `after_version` int DEFAULT NULL COMMENT '操作后的版本号',
  `change_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '变更摘要',
  `operation_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'IP地址',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户代理',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_document_id` (`document_id`) USING BTREE,
  KEY `idx_operation_time` (`operation_time`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文档操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document_share`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document_share` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分享ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `shared_to_user_id` bigint NOT NULL COMMENT '分享给的用户ID',
  `shared_by_user_id` bigint NOT NULL COMMENT '分享者ID',
  `permission` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '权限（view=查看, edit=编辑, admin=管理）',
  `is_expired` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否过期',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_document_id` (`document_id`) USING BTREE,
  KEY `idx_shared_to` (`shared_to_user_id`) USING BTREE,
  KEY `idx_shared_by` (`shared_by_user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文档分享表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_document_version`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_document_version` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '版本ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `version` int NOT NULL COMMENT '版本号',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '文档内容',
  `title_snapshot` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文档标题快照',
  `modified_by` bigint NOT NULL COMMENT '修改者ID',
  `modified_by_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '修改者名称',
  `change_description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '修改说明',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小（字节）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_document_id` (`document_id`) USING BTREE,
  KEY `idx_version` (`document_id`,`version`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文档版本表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_e2e_key`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_e2e_key` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `public_key` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公钥',
  `key_version` int DEFAULT '1' COMMENT '密钥版本',
  `key_algorithm` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'RSA' COMMENT '密钥算法',
  `key_size` int DEFAULT '2048' COMMENT '密钥长度',
  `is_active` tinyint DEFAULT '1' COMMENT '是否激活',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_version` (`user_id`,`key_version`) USING BTREE,
  KEY `idx_user_active` (`user_id`,`is_active`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='端到端加密密钥表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_email`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_email` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `sender_id` bigint DEFAULT NULL COMMENT '发送者ID',
  `sender_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发送者名称',
  `sender_email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发送者邮箱',
  `receiver_id` bigint DEFAULT NULL COMMENT '接收者ID',
  `cc_ids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '抄送ID列表(JSON)',
  `bcc_ids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '密送ID列表(JSON)',
  `reply_to_email_id` bigint DEFAULT NULL COMMENT '回复的原邮件ID',
  `forward_from_email_id` bigint DEFAULT NULL COMMENT '转发的原邮件ID',
  `subject` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮件主题',
  `html_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '邮件内容（HTML格式）',
  `text_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '纯文本内容',
  `is_read` tinyint(1) DEFAULT '0' COMMENT '是否已读',
  `is_deleted` tinyint(1) DEFAULT '0' COMMENT '是否已删除（软删除）',
  `is_starred` tinyint(1) DEFAULT '0' COMMENT '是否星标',
  `folder` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'INBOX' COMMENT '邮件文件夹：INBOX/SENT/DRAFTS/SPAM/TRASH',
  `draft_status` tinyint(1) DEFAULT '0' COMMENT '草稿状态: 0-非草稿, 1-草稿中, 2-已发送',
  `draft_saved_at` datetime DEFAULT NULL COMMENT '草稿最后保存时间',
  `draft_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '草稿临时内容（JSON格式）',
  `attachment_count` int DEFAULT '0' COMMENT '附件数量',
  `send_time` datetime DEFAULT NULL COMMENT '发送时间',
  `receive_time` datetime DEFAULT NULL COMMENT '接收时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_receiver_id` (`receiver_id`) USING BTREE,
  KEY `idx_sender_id` (`sender_id`) USING BTREE,
  KEY `idx_folder` (`folder`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_receiver_folder` (`receiver_id`,`folder`) USING BTREE,
  KEY `idx_receiver_read_deleted` (`receiver_id`,`is_read`,`is_deleted`) USING BTREE,
  KEY `idx_draft_status` (`draft_status`) USING BTREE,
  KEY `idx_sender_draft` (`sender_id`,`draft_status`) USING BTREE,
  KEY `idx_sender` (`sender_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=230 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='邮件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_email_attachment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_email_attachment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `email_id` bigint DEFAULT NULL COMMENT '邮件ID',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件名',
  `file_size` bigint DEFAULT '0' COMMENT '文件大小(字节)',
  `file_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件类型(MIME)',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件存储路径',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件访问URL',
  `upload_time` datetime DEFAULT NULL COMMENT '上传时间',
  `uploader_id` bigint DEFAULT NULL COMMENT '上传者ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_email_id` (`email_id`) USING BTREE,
  KEY `idx_uploader_id` (`uploader_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='邮件附件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_email_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_email_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `template_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板名称',
  `template_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板编码',
  `subject` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板主题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模板内容（支持变量替换）',
  `template_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT '模板类型: SYSTEM-系统模板, USER-用户自定义',
  `scope` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ALL' COMMENT '适用范围: ALL-全部, INTERNAL-内部, EXTERNAL-外部',
  `variables` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '变量说明（JSON格式）',
  `is_enabled` int NOT NULL DEFAULT '1' COMMENT '是否启用: 0-禁用, 1-启用',
  `usage_count` int NOT NULL DEFAULT '0' COMMENT '使用次数',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '分类',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_template_code` (`template_code`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_template_type` (`template_type`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='邮件模板表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_emoji`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_emoji` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '表情ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '表情名称',
  `category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '表情分类',
  `url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '表情图片URL',
  `shortcut` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '快捷方式',
  `width` int DEFAULT NULL COMMENT '表情宽度',
  `height` int DEFAULT NULL COMMENT '表情高度',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否系统表情: 0否 1是',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态: 0禁用 1启用',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=99 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='表情包表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_external_contact`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_external_contact` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '联系人ID',
  `user_id` bigint NOT NULL COMMENT '所属用户ID',
  `group_id` bigint DEFAULT NULL COMMENT '分组ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '联系人姓名',
  `company` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '公司名称',
  `position` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '职位',
  `mobile` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `wechat` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '微信号',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '地址',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `tags` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '标签（多个标签用逗号分隔）',
  `avatar` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '头像',
  `is_starred` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否星标（0否 1是）',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MANUAL' COMMENT '来源（MANUAL手动 IMPORT导入 SHARE分享）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_mobile` (`mobile`) USING BTREE,
  KEY `idx_email` (`email`) USING BTREE,
  KEY `idx_is_starred` (`is_starred`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='外部联系人表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_external_contact_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_external_contact_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分组名称',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_sort_order` (`sort_order`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='外部联系人分组表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_file_asset`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_file_asset` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件名',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件路径',
  `file_size` bigint NOT NULL COMMENT '文件大小(字节)',
  `file_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件类型',
  `file_ext` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件扩展名',
  `md5` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件MD5值',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `download_expire_time` datetime DEFAULT NULL COMMENT '下载过期时间',
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE正常 DELETED已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_uploader_id` (`uploader_id`) USING BTREE,
  KEY `idx_md5` (`md5`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1111 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文件资源表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_file_chunk_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_file_chunk_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `upload_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '上传ID',
  `chunk_number` int NOT NULL COMMENT '分片序号（从1开始）',
  `chunk_size` int NOT NULL COMMENT '分片大小（字节）',
  `chunk_md5` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '分片MD5值',
  `chunk_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '分片文件存储路径',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待上传、UPLOADING上传中、COMPLETED已完成',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT '重试次数',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误信息',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_upload_chunk` (`upload_id`,`chunk_number`) USING BTREE,
  KEY `idx_upload_id` (`upload_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='分片文件详情表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_file_chunk_upload`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_file_chunk_upload` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `upload_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '上传ID（唯一标识一次上传任务）',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '原始文件名',
  `file_size` bigint NOT NULL COMMENT '文件大小（字节）',
  `file_md5` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件MD5值',
  `chunk_size` int NOT NULL COMMENT '分片大小（字节）',
  `total_chunks` int NOT NULL COMMENT '总分片数',
  `uploaded_chunks` int NOT NULL DEFAULT '0' COMMENT '已上传分片数',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'UPLOADING' COMMENT '状态：UPLOADING上传中、PAUSED已暂停、COMPLETED已完成、CANCELLED已取消',
  `user_id` bigint NOT NULL COMMENT '上传用户ID',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '最终文件路径',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '最终文件URL',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误信息',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_upload_id` (`upload_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_md5` (`file_md5`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='分片上传记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_file_share`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_file_share` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分享ID',
  `file_id` bigint NOT NULL COMMENT '文件ID',
  `sharer_id` bigint NOT NULL COMMENT '分享者ID',
  `receiver_ids` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '接收者ID，多个接收者用逗号分隔',
  `permission` int NOT NULL DEFAULT '1' COMMENT '分享权限: 1=公开, 2=指定人可见, 3=密码保护',
  `access_password` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '访问密码',
  `allow_download` tinyint(1) NOT NULL DEFAULT '1' COMMENT '允许下载: 0=否, 1=是',
  `allow_preview` tinyint(1) NOT NULL DEFAULT '1' COMMENT '允许预览: 0=否, 1=是',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `access_count` int NOT NULL DEFAULT '0' COMMENT '访问次数',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_file_id` (`file_id`) USING BTREE,
  KEY `idx_sharer_id` (`sharer_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='文件分享记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_forward_audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_forward_audit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `message_id` bigint NOT NULL COMMENT '原消息ID',
  `original_conversation_id` bigint NOT NULL COMMENT '原会话ID',
  `target_conversation_id` bigint NOT NULL COMMENT '目标会话ID',
  `forward_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '转发类型：SINGLE=逐条, COMBINE=合并',
  `operator_id` bigint NOT NULL COMMENT '操作人ID',
  `operator_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作人姓名',
  `operator_ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作人IP',
  `forward_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '转发时间',
  `content_preview` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '内容预览',
  `result` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'SUCCESS' COMMENT '结果：SUCCESS=成功, DENIED=拒绝, FAILED=失败',
  `deny_reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '拒绝原因',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_operator_id` (`operator_id`) USING BTREE,
  KEY `idx_forward_time` (`forward_time`) USING BTREE,
  KEY `idx_original_conversation` (`original_conversation_id`) USING BTREE,
  KEY `idx_target_conversation` (`target_conversation_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='消息转发审计日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_friend`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_friend` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '关系ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `friend_id` bigint NOT NULL COMMENT '好友ID',
  `remark` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注名',
  `group_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '分组名',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '好友标签，多个标签用逗号分隔',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_friend` (`user_id`,`friend_id`) USING BTREE,
  KEY `idx_friend_id` (`friend_id`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_user_active` (`user_id`,`is_deleted`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2622 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='好友关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_friend_request`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_friend_request` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `from_user_id` bigint NOT NULL COMMENT '申请人ID',
  `to_user_id` bigint NOT NULL COMMENT '接收人ID',
  `message` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请消息',
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING待处理 APPROVED已同意 REJECTED已拒绝',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `handled_time` datetime DEFAULT NULL COMMENT '处理时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_from_user` (`from_user_id`) USING BTREE,
  KEY `idx_to_user` (`to_user_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_to_status_time` (`to_user_id`,`status`,`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=328 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='好友申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '群组ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '群名称',
  `avatar` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '群头像',
  `owner_id` bigint NOT NULL COMMENT '群主ID',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '群描述',
  `max_members` int NOT NULL DEFAULT '500' COMMENT '最大成员数',
  `all_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '全员禁言: 0否 1是',
  `qrcode_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '群二维码URL',
  `qrcode_expire_time` datetime DEFAULT NULL COMMENT '群二维码过期时间',
  `allow_upload` tinyint(1) NOT NULL DEFAULT '1' COMMENT '允许成员上传文件：0=否, 1=是',
  `show_member_list` tinyint(1) NOT NULL DEFAULT '1' COMMENT '显示成员列表（非群成员可见）：0=否, 1=是',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_owner_id` (`owner_id`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=50 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_announcement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_announcement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `sender_id` bigint NOT NULL COMMENT '发送者ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告内容',
  `type` int NOT NULL DEFAULT '1' COMMENT '公告类型: 1=普通公告, 2=系统公告, 3=活动通知',
  `attachment_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件URL（图片、文件等）',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶: 0=否, 1=是',
  `status` int NOT NULL DEFAULT '1' COMMENT '状态: 1=正常, 0=已撤回',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组公告表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_announcement_read`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_announcement_read` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `group_id` bigint unsigned NOT NULL COMMENT '群组ID',
  `announcement_id` bigint unsigned NOT NULL COMMENT '公告ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `read_time` datetime NOT NULL COMMENT '已读时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_announcement_user` (`announcement_id`,`user_id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群公告已读状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_blacklist`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_blacklist` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `user_id` bigint NOT NULL COMMENT '被禁言/被拉黑用户ID',
  `operator_id` bigint NOT NULL COMMENT '操作者ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MUTE' COMMENT '类型: MUTE禁言 BLACKLIST拉黑',
  `reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '原因',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间(为空则永久)',
  `is_active` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否有效: 0否 1是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_group_user_type` (`group_id`,`user_id`,`type`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_is_active` (`is_active`) USING BTREE,
  KEY `idx_expire_time` (`expire_time`) USING BTREE,
  KEY `fk_group_blacklist_operator` (`operator_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组禁言/黑名单表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_bot`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_bot` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '机器人ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `bot_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '机器人名称',
  `bot_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SERVICE' COMMENT '机器人类型：SERVICE客服/NOTIFY通知/MANAGE管理',
  `avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '机器人头像',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '机器人描述',
  `is_enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用：0禁用/1启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_bot_type` (`bot_type`) USING BTREE,
  KEY `idx_is_enabled` (`is_enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群机器人表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_bot_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_bot_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `bot_id` bigint NOT NULL COMMENT '机器人ID',
  `rule_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '规则名称',
  `trigger_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'KEYWORD' COMMENT '触发类型：KEYWORD关键词/COMMAND命令/TIMER定时/REGEX正则',
  `trigger_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '触发内容',
  `reply_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'TEXT' COMMENT '回复类型：TEXT文本/IMAGE图片/CARD卡片/NEWS新闻',
  `reply_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '回复内容',
  `priority` int NOT NULL DEFAULT '0' COMMENT '优先级（数字越大优先级越高）',
  `is_enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用：0禁用/1启用',
  `match_mode` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'CONTAINS' COMMENT '匹配模式：EXACT精确/CONTAINS包含/STARTS_WITH开头/REGEX正则',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_bot_id` (`bot_id`) USING BTREE,
  KEY `idx_trigger_type` (`trigger_type`) USING BTREE,
  KEY `idx_priority` (`priority`) USING BTREE,
  KEY `idx_is_enabled` (`is_enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群机器人规则表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `file_id` bigint NOT NULL COMMENT '文件资产ID（关联im_file_asset）',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件名称',
  `file_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件类型：image/video/audio/document/other',
  `file_size` bigint NOT NULL COMMENT '文件大小（字节）',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'default' COMMENT '文件分类：default/document/image/video/audio',
  `permission` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ALL' COMMENT '下载权限：ALL=所有人, ADMIN=仅管理员',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `uploader_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '上传者名称',
  `download_count` int NOT NULL DEFAULT '0' COMMENT '下载次数',
  `status` int NOT NULL DEFAULT '1' COMMENT '状态：1=正常, 0=已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组文件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `operator_id` bigint NOT NULL COMMENT '操作者ID',
  `operator_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作者名称',
  `operation_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '操作类型: ADD_MEMBER添加成员, REMOVE_MEMBER移除成员, CHANGE_ROLE修改角色, MUTE_MEMBER禁言成员, UNMUTE_MEMBER解除禁言, DISMISS_GROUP解散群组, CHANGE_OWNER转让群主, UPDATE_INFO修改群信息',
  `operation_desc` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作描述',
  `target_user_id` bigint DEFAULT NULL COMMENT '目标用户ID（操作对象）',
  `target_user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '目标用户名称',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE,
  KEY `idx_operator_id` (`operator_id`) USING BTREE,
  KEY `idx_operation_type` (`operation_type`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组管理日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '成员ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '群昵称',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MEMBER' COMMENT '角色: OWNER群主 ADMIN管理员 MEMBER普通成员',
  `is_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否禁言: 0否 1是',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  `deleted_time` datetime DEFAULT NULL COMMENT '退群时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_group_user` (`group_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_role` (`role`) USING BTREE,
  KEY `idx_is_muted` (`is_muted`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_group_active` (`group_id`,`is_deleted`) USING BTREE,
  KEY `idx_group_role` (`group_id`,`is_deleted`,`role`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=397 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群成员表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_group_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_group_permission` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `group_id` bigint unsigned NOT NULL COMMENT '群组ID',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色: OWNER-群主, ADMIN-管理员, MEMBER-普通成员',
  `can_invite` tinyint(1) NOT NULL DEFAULT '0' COMMENT '邀请成员权限: 0=禁止, 1=允许',
  `can_remove` tinyint(1) NOT NULL DEFAULT '0' COMMENT '移除成员权限: 0=禁止, 1=允许',
  `can_mute` tinyint(1) NOT NULL DEFAULT '0' COMMENT '禁言成员权限: 0=禁止, 1=允许',
  `can_announce` tinyint(1) NOT NULL DEFAULT '0' COMMENT '发布公告权限: 0=禁止, 1=允许',
  `can_upload` tinyint(1) NOT NULL DEFAULT '0' COMMENT '上传文件权限: 0=禁止, 1=允许',
  `can_edit_group` tinyint(1) NOT NULL DEFAULT '0' COMMENT '修改群信息权限: 0=禁止, 1=允许',
  `can_kick` tinyint(1) NOT NULL DEFAULT '0' COMMENT '踢人权限: 0=禁止, 1=允许',
  `can_set_admin` tinyint(1) NOT NULL DEFAULT '0' COMMENT '设置管理员权限: 0=禁止, 1=允许',
  `can_disband` tinyint(1) NOT NULL DEFAULT '0' COMMENT '解散群组权限: 0=禁止, 1=允许',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_group_role` (`group_id`,`role`) USING BTREE,
  KEY `idx_group_id` (`group_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='群组权限配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_meeting_booking`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_meeting_booking` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '预订ID',
  `room_id` bigint NOT NULL COMMENT '会议室ID',
  `booking_user_id` bigint NOT NULL COMMENT '预订人ID',
  `meeting_title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议主题',
  `meeting_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'REGULAR' COMMENT '会议类型：REGULAR常规 TRAINING培训 INTERVIEW面试 CLIENT客户',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `attendee_count` int NOT NULL DEFAULT '0' COMMENT '参会人数',
  `attendees` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '参会人员ID列表（JSON格式）',
  `agenda` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '会议议程',
  `resources` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '所需资源（JSON格式）',
  `refreshments` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否需要茶水',
  `recording` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否需要录像',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待确认 CONFIRMED已确认 CANCELLED已取消 COMPLETED已完成',
  `check_in_time` datetime DEFAULT NULL COMMENT '签到时间',
  `check_out_time` datetime DEFAULT NULL COMMENT '签退时间',
  `reminder_sent` tinyint(1) NOT NULL DEFAULT '0' COMMENT '提醒是否已发送',
  `feedback` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '会议反馈',
  `rating` int DEFAULT NULL COMMENT '评分（1-5分）',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_room_id` (`room_id`) USING BTREE,
  KEY `idx_booking_user_id` (`booking_user_id`) USING BTREE,
  KEY `idx_start_time` (`start_time`) USING BTREE,
  KEY `idx_end_time` (`end_time`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_room_time` (`room_id`,`start_time`,`end_time`) USING BTREE,
  KEY `idx_user_bookings` (`booking_user_id`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会议室预订表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_meeting_room`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_meeting_room` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会议室ID',
  `room_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议室名称',
  `room_number` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议室编号',
  `department_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '位置',
  `floor` int DEFAULT NULL COMMENT '楼层',
  `capacity` int NOT NULL DEFAULT '0' COMMENT '容纳人数',
  `has_projector` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否有投影仪',
  `has_whiteboard` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否有白板',
  `has_video_conf` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否支持视频会议',
  `has_phone` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否有电话',
  `facilities` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '设施列表（JSON格式）',
  `photos` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '会议室图片（JSON格式）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE可用 MAINTENANCE维护中 DISABLED停用',
  `is_bookable` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否可预订',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '描述',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_room_number` (`room_number`) USING BTREE,
  KEY `idx_department_id` (`department_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会议室表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `client_msg_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '客户端消息ID(用于去重和状态追踪)',
  `send_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '发送状态: PENDING待发送 SENDING发送中 SENT已发送 DELIVERED已送达 FAILED发送失败',
  `send_retry_count` int NOT NULL DEFAULT '0' COMMENT '发送重试次数',
  `send_error_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发送错误码',
  `send_error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发送错误信息',
  `delivered_time` datetime DEFAULT NULL COMMENT '送达时间',
  `seq` bigint DEFAULT NULL COMMENT '会话序列号(用于消息排序)',
  `voice_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '语音转文字结果',
  `at_user_ids` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '@提醒用户ID列表(JSON数组)',
  `reply_snapshot` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '被回复消息的内容快照',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `sender_id` bigint NOT NULL COMMENT '发送者ID',
  `message_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '消息类型: TEXT文本 IMAGE图片 VIDEO视频 AUDIO音频 FILE文件',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '消息内容',
  `reply_to_message_id` bigint DEFAULT NULL COMMENT '回复的消息ID',
  `forward_from_message_id` bigint DEFAULT NULL COMMENT '转发来源消息ID',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件URL',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件名',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小(字节)',
  `sensitive_level` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'NORMAL' COMMENT '敏感级别: NORMAL普通 SENSITIVE敏感 HIGH高级',
  `is_revoked` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否撤回: 0否 1是',
  `is_edited` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已编辑(0否 1是)',
  `edited_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '编辑后的内容',
  `edit_count` int NOT NULL DEFAULT '0' COMMENT '编辑次数',
  `edit_time` datetime DEFAULT NULL COMMENT '最后编辑时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除(0否 1是)',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `revoked_time` datetime DEFAULT NULL COMMENT '撤回时间',
  `revoker_id` bigint DEFAULT NULL COMMENT '撤回者ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_encrypted` tinyint DEFAULT '0' COMMENT 'E2E encrypted flag',
  `version` int NOT NULL DEFAULT '0' COMMENT '版本号（乐观锁）',
  `encryption_key_version` int DEFAULT NULL COMMENT 'Encryption key version',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_sender_id` (`sender_id`) USING BTREE,
  KEY `idx_message_type` (`message_type`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_is_revoked` (`is_revoked`) USING BTREE,
  KEY `idx_conversation_time` (`conversation_id`,`create_time`) USING BTREE,
  KEY `idx_is_edited` (`is_edited`) USING BTREE,
  KEY `idx_is_deleted` (`is_deleted`) USING BTREE,
  KEY `idx_client_msg_id` (`client_msg_id`) USING BTREE,
  KEY `idx_send_status` (`send_status`) USING BTREE,
  KEY `idx_message_content_prefix` (`content`(255)) USING BTREE,
  KEY `idx_message_create_time` (`create_time`) USING BTREE,
  KEY `idx_message_sender_time` (`sender_id`,`create_time`) USING BTREE,
  KEY `idx_message_conversation_time` (`conversation_id`,`create_time`) USING BTREE,
  KEY `idx_reply_to` (`reply_to_message_id`) USING BTREE,
  KEY `idx_forward_from` (`forward_from_message_id`) USING BTREE,
  KEY `idx_sensitive_level` (`sensitive_level`) USING BTREE,
  KEY `idx_conv_time_type` (`conversation_id`,`create_time`,`message_type`) USING BTREE,
  KEY `idx_conv_seq` (`conversation_id`,`seq`) USING BTREE,
  FULLTEXT KEY `ft_content_cn` (`content`) /*!50100 WITH PARSER `ngram` */ 
) ENGINE=InnoDB AUTO_INCREMENT=4132 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_ack`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_ack` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `message_id` bigint unsigned NOT NULL COMMENT '消息ID',
  `conversation_id` bigint unsigned NOT NULL COMMENT '会话ID',
  `client_msg_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '客户端消息ID',
  `ack_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'deliver' COMMENT 'ACK类型: deliver-送达, receive-接收, read-已读',
  `device_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备ID',
  `ack_timestamp` bigint unsigned NOT NULL COMMENT 'ACK时间戳(毫秒)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_message` (`user_id`,`message_id`) USING BTREE,
  KEY `idx_conversation` (`conversation_id`) USING BTREE,
  KEY `idx_client_msg` (`client_msg_id`) USING BTREE,
  KEY `idx_ack_timestamp` (`ack_timestamp`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='IM消息确认表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_edit_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_edit_history` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '历史ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `old_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '编辑前的内容',
  `new_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '编辑后的内容',
  `editor_id` bigint NOT NULL COMMENT '编辑人ID',
  `edit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_editor_id` (`editor_id`) USING BTREE,
  KEY `idx_edit_time` (`edit_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=181 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息编辑历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '收藏备注',
  `tags` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '标签（多个标签用逗号分隔）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_message` (`user_id`,`message_id`) USING BTREE COMMENT '同一用户对同一消息只能收藏一次',
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `fk_favorite_message` (`message_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息收藏表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_marker`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_marker` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '标记ID',
  `message_id` bigint DEFAULT NULL COMMENT '消息ID',
  `conversation_id` bigint DEFAULT NULL COMMENT '会话ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `marker_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'TODO' COMMENT '标记类型：FLAG标记, TODO待办, IMPORTANT重要',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '标记颜色',
  `remind_time` datetime DEFAULT NULL COMMENT '提醒时间',
  `todo_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'PENDING' COMMENT '待办状态：PENDING待办, DONE已完成',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `done_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_marker_type` (`marker_type`) USING BTREE,
  KEY `idx_user_type` (`user_id`,`marker_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息标记表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_mention`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_mention` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `mentioned_user_id` bigint NOT NULL COMMENT '被@的用户ID',
  `mentioned_by` bigint NOT NULL COMMENT '@操作者ID',
  `mention_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'USER' COMMENT '提及类型：USER用户、ALL所有人',
  `is_read` tinyint(1) DEFAULT '0' COMMENT '是否已读：0未读、1已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_mentioned_user_id` (`mentioned_user_id`) USING BTREE,
  KEY `idx_mentioned_by` (`mentioned_by`) USING BTREE,
  KEY `idx_user_read` (`mentioned_user_id`,`is_read`,`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=121 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息@提及记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_reaction`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_reaction` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '回应ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `reaction_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '回应类型: LIKE点赞 DISLIKE踩 HEART喜欢 LAUGH大笑 CRY哭泣 SURPRISE惊讶',
  `emoji` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'emoji表情',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_message_user_reaction` (`message_id`,`user_id`,`reaction_type`) USING BTREE,
  UNIQUE KEY `uk_msg_user_emoji` (`message_id`,`user_id`,`emoji`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_reaction_type` (`reaction_type`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1020 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息表情回应表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_read`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_read` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '已读ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `read_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '已读时间',
  `read_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'READ' COMMENT '已读类型: READ已读 RECEIPT回执',
  `device_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备类型: WEB MOBILE PC',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_message_user` (`message_id`,`user_id`) USING BTREE,
  KEY `idx_user_read_time` (`user_id`,`read_time`) USING BTREE,
  KEY `idx_conversation_user` (`conversation_id`,`user_id`) USING BTREE,
  KEY `idx_conv_msg` (`conversation_id`,`message_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2037 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息已读状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_read_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_read_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `user_id` bigint NOT NULL COMMENT '已读用户ID',
  `read_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '已读时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_message_user` (`message_id`,`user_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息已读详情表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_read_receipt`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_read_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '回执ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `read_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '已读时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_message_user` (`message_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_read_time` (`read_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息已读回执表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_message_recall_notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_message_recall_notice` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `message_id` bigint NOT NULL COMMENT '原消息ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `recaller_id` bigint NOT NULL COMMENT '撤回者ID',
  `recall_time` datetime NOT NULL COMMENT '撤回时间',
  `notify_sent` tinyint(1) NOT NULL DEFAULT '0' COMMENT '通知是否已发送: 0否 1是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='消息撤回通知表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_notification_setting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_notification_setting` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '设置ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用通知',
  `desktop_notification` tinyint(1) NOT NULL DEFAULT '1' COMMENT '桌面通知',
  `sound_enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '声音提醒',
  `sound_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'default' COMMENT '声音类型：default/silent/custom',
  `custom_sound_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '自定义声音URL',
  `show_preview` tinyint(1) NOT NULL DEFAULT '1' COMMENT '显示消息预览',
  `dnd_enabled` tinyint(1) NOT NULL DEFAULT '0' COMMENT '免打扰模式',
  `dnd_start_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '22:00' COMMENT '免打扰开始时间',
  `dnd_end_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT '08:00' COMMENT '免打扰结束时间',
  `mention_only` tinyint(1) NOT NULL DEFAULT '0' COMMENT '仅接收@提及',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_notification` (`user_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户通知设置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_nudge`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_nudge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '拍一拍记录ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `nudger_id` bigint NOT NULL COMMENT '发起者用户ID',
  `nudged_user_id` bigint NOT NULL COMMENT '被拍用户ID',
  `nudge_count` int NOT NULL DEFAULT '1' COMMENT '连续拍拍次数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_conversation` (`conversation_id`) USING BTREE,
  KEY `idx_nudger` (`nudger_id`) USING BTREE,
  KEY `idx_nudged` (`nudged_user_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=41 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='拍一拍互动记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_nudge_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_nudge_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `nudge_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否允许被拍：0否 1是',
  `nudge_sound_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否播放声音：0否 1是',
  `nudge_vibration_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否震动：0否 1是',
  `cooldown_seconds` int NOT NULL DEFAULT '30' COMMENT '冷却时间（秒），同一对用户在此时间内只能拍一次',
  `max_continuous_count` int NOT NULL DEFAULT '3' COMMENT '最大连续拍拍次数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='拍一拍用户配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_offline_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_offline_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '接收用户ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `message_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '消息类型',
  `message_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '消息内容',
  `sender_id` bigint NOT NULL COMMENT '发送者ID',
  `sender_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发送者名称',
  `status` tinyint DEFAULT '0' COMMENT '状态：0=未拉取 1=已拉取',
  `pull_time` datetime DEFAULT NULL COMMENT '拉取时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_msg` (`user_id`,`message_id`) USING BTREE,
  KEY `idx_user_status` (`user_id`,`status`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_user_conv` (`user_id`,`conversation_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='离线消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_online_status`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_online_status` (
  `user_id` bigint NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'OFFLINE' COMMENT 'ONLINE在线 OFFLINE离线 BUSY忙碌',
  `last_heartbeat` datetime NOT NULL COMMENT '最后心跳时间',
  `device_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备类型',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='在线状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `parent_id` bigint DEFAULT '0' COMMENT '父权限ID',
  `permission_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '权限名称',
  `permission_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '权限编码（唯一标识）',
  `permission_type` tinyint(1) DEFAULT '1' COMMENT '权限类型：1=菜单 2=按钮',
  `route_path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '路由路径',
  `component` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '组件路径',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '图标',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `visible` tinyint(1) DEFAULT '1' COMMENT '是否可见：0=隐藏 1=显示',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态：0=禁用 1=启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_permission_code` (`permission_code`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE,
  KEY `idx_permission_type` (`permission_type`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=83 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='权限表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_push_device`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_push_device` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `device_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备类型',
  `device_token` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备Token',
  `gotify_client_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Gotify客户端ID',
  `is_active` tinyint DEFAULT '1' COMMENT '是否激活',
  `last_active_time` datetime DEFAULT NULL COMMENT '最后活跃时间',
  `device_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备名称',
  `app_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '应用版本',
  `os_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作系统版本',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_token` (`user_id`,`device_token`) USING BTREE,
  KEY `idx_user` (`user_id`) USING BTREE,
  KEY `idx_user_active` (`user_id`,`is_active`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='推送设备表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_quick_reply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_quick_reply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '蹇?嵎鍥炲?ID',
  `user_id` bigint NOT NULL COMMENT '鐢ㄦ埛ID锛孨ULL琛ㄧず鍏ㄥ眬蹇?嵎鍥炲?',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '鏍囬?',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '鍥炲?鍐呭?',
  `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鍒嗙被',
  `tags` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏍囩?锛堥?鍙峰垎闅旓級',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '鎺掑簭',
  `usage_count` int NOT NULL DEFAULT '0' COMMENT '浣跨敤娆℃暟',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '鏄?惁绯荤粺棰勮?: 0鍚?1鏄',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '鐘舵?: 0绂佺敤 1鍚?敤',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='蹇?嵎鍥炲?琛';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色编码（唯一标识）',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '角色描述',
  `data_scope` tinyint(1) DEFAULT '1' COMMENT '数据范围：1=全部 2=本部门 3=本部门及子部门 4=仅本人',
  `builtin` tinyint(1) DEFAULT '0' COMMENT '是否系统内置角色：0=否 1=是',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态：0=禁用 1=启用',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '角色颜色（前端展示）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` tinyint(1) DEFAULT '0' COMMENT '删除标志：0=正常 1=删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_role_code` (`role_code`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_builtin` (`builtin`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `permission_id` bigint NOT NULL COMMENT '权限ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_role_permission` (`role_id`,`permission_id`) USING BTREE,
  KEY `idx_role_id` (`role_id`) USING BTREE,
  KEY `idx_permission_id` (`permission_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=133 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='角色权限关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_schedule_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_schedule_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日程ID',
  `user_id` bigint NOT NULL COMMENT '创建人ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '日程标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '日程描述',
  `location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '地点',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `is_all_day` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否全天（0否 1是）',
  `recurrence_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '重复类型（NONE无 DAILY每天 WEEKLY每周 MONTHLY每月 CUSTOM自定义）',
  `recurrence_end_date` date DEFAULT NULL COMMENT '重复结束日期',
  `recurrence_interval` int DEFAULT NULL COMMENT '重复间隔（每N天/周/月）',
  `recurrence_days` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '重复的星期几（1-7，逗号分隔）',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '显示颜色',
  `visibility` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PRIVATE' COMMENT '可见范围（PRIVATE私有 DEPARTMENT部门 PUBLIC公开）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SCHEDULED' COMMENT '状态（SCHEDULED已安排 CANCELLED已取消 COMPLETED已完成）',
  `reminder_minutes` int DEFAULT NULL COMMENT '提醒时间（分钟，事件开始前多少分钟提醒）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_start_time` (`start_time`) USING BTREE,
  KEY `idx_end_time` (`end_time`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=45 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='日程事件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_schedule_participant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_schedule_participant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `event_id` bigint NOT NULL COMMENT '日程ID',
  `user_id` bigint NOT NULL COMMENT '参与人ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '参与状态（PENDING待确认 ACCEPTED已接受 DECLINED已拒绝）',
  `response_time` datetime DEFAULT NULL COMMENT '回复时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_event_user` (`event_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_event_user` (`event_id`,`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='日程参与人表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_schedule_reminder`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_schedule_reminder` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '提醒ID',
  `event_id` bigint NOT NULL COMMENT '日程ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `reminder_time` datetime NOT NULL COMMENT '提醒时间',
  `is_sent` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已发送（0否 1是）',
  `sent_time` datetime DEFAULT NULL COMMENT '发送时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_event_id` (`event_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_reminder_time` (`reminder_time`) USING BTREE,
  KEY `idx_is_sent` (`is_sent`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='日程提醒记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_scheduled_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_scheduled_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '涓婚敭ID',
  `user_id` bigint NOT NULL COMMENT '鍙戦?鑰呯敤鎴稩D',
  `conversation_id` bigint NOT NULL COMMENT '浼氳瘽ID',
  `message_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '娑堟伅绫诲瀷锛歍EXT/FILE/IMAGE/VOICE/VIDEO',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '娑堟伅鍐呭?',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏂囦欢URL',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '鏂囦欢鍚',
  `reply_to_message_id` bigint DEFAULT NULL COMMENT '鍥炲?鐨勬秷鎭疘D',
  `scheduled_time` datetime NOT NULL COMMENT '瀹氭椂鍙戦?鏃堕棿',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'PENDING' COMMENT '鐘舵?锛歅ENDING/SENT/FAILED/CANCELLED',
  `sent_message_id` bigint DEFAULT NULL COMMENT '鍙戦?鍚庣殑娑堟伅ID',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '澶辫触鍘熷洜',
  `retry_count` int DEFAULT '0' COMMENT '閲嶈瘯娆℃暟',
  `sent_time` datetime DEFAULT NULL COMMENT '瀹為檯鍙戦?鏃堕棿',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_status` (`user_id`,`status`) USING BTREE,
  KEY `idx_scheduled_time` (`scheduled_time`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='瀹氭椂娑堟伅琛';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_sensitive_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_sensitive_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '事件ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `conversation_id` bigint DEFAULT NULL COMMENT '会话ID',
  `message_id` bigint DEFAULT NULL COMMENT '消息ID',
  `detected_word` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '检测到的敏感词',
  `action` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '处理动作: REJECTED拒绝 MASKED屏蔽 WARNED警告',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='敏感事件记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_sensitive_word`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_sensitive_word` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '敏感词ID',
  `word` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '敏感词内容',
  `word_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'OTHER' COMMENT '敏感词类型（POLITICAL政治、VULGAR低俗、VIOLENCE暴力、AD广告、OTHER其他）',
  `level` int DEFAULT '1' COMMENT '敏感级别（1低 2中 3高）',
  `action` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'REPLACE' COMMENT '处理方式（REPLACE替换、REJECT拒绝、WARN警告）',
  `replacement` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '***' COMMENT '替换内容',
  `is_enabled` tinyint(1) DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_word` (`word`) USING BTREE,
  KEY `idx_word_type` (`word_type`) USING BTREE,
  KEY `idx_level` (`level`) USING BTREE,
  KEY `idx_enabled` (`is_enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='敏感词表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_session_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_session_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `group_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分组名称',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='会话分组表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_system_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_system_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置键',
  `config_value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置值',
  `config_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'STRING' COMMENT '配置类型: STRING字符串 NUMBER数字 BOOLEAN布尔',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '描述',
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE有效 DISABLED禁用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_config_key` (`config_key`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='系统配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_system_notification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_system_notification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `receiver_id` bigint NOT NULL COMMENT '接收者ID',
  `sender_id` bigint DEFAULT NULL COMMENT '发送者ID(系统通知为NULL)',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '通知类型: SYSTEM系统 APPROVAL审批 MESSAGE消息 GROUP群组 FRIEND好友',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '内容',
  `related_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关联类型: USER MESSAGE GROUP CONVERSATION APPROVAL',
  `related_id` bigint DEFAULT NULL COMMENT '关联ID',
  `is_read` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已读: 0否 1是',
  `read_time` datetime DEFAULT NULL COMMENT '已读时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_receiver_id` (`receiver_id`) USING BTREE,
  KEY `idx_type` (`type`) USING BTREE,
  KEY `idx_is_read` (`is_read`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `fk_system_notification_sender` (`sender_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1200 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='系统通知表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID（可选，用于项目任务管理）',
  `task_number` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务编号',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '任务描述',
  `creator_id` bigint NOT NULL COMMENT '创建人ID',
  `assignee_id` bigint DEFAULT NULL COMMENT '负责人ID',
  `priority` tinyint(1) NOT NULL DEFAULT '2' COMMENT '优先级（1=低 2=中 3=高 4=紧急）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待办 IN_PROGRESS进行中 COMPLETED已完成 CANCELLED已取消 BLOCKED阻塞',
  `task_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PERSONAL' COMMENT '任务类型：PERSONAL个人 TEAM团队 PROJECT项目',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `due_date` date DEFAULT NULL COMMENT '截止日期',
  `estimated_hours` int DEFAULT NULL COMMENT '预估工时（小时）',
  `actual_hours` int DEFAULT NULL COMMENT '实际工时（小时）',
  `completion_percent` int NOT NULL DEFAULT '0' COMMENT '完成进度（0-100）',
  `parent_id` bigint DEFAULT NULL COMMENT '父任务ID（用于子任务）',
  `has_subtask` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否有子任务',
  `attachments` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '附件（JSON格式存储附件列表）',
  `tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '标签（多个标签用逗号分隔）',
  `followers` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关注人ID列表（JSON数组）',
  `remind_time` datetime DEFAULT NULL COMMENT '提醒时间',
  `remind_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'NONE' COMMENT '提醒类型：NONE无 EMAIL邮件 SMS短信 DING钉钉',
  `repeat_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'NONE' COMMENT '重复类型：NONE无 DAILY每日 WEEKLY每周 MONTHLY每月',
  `completed_time` datetime DEFAULT NULL COMMENT '完成时间',
  `department_id` bigint DEFAULT NULL COMMENT '部门ID',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_task_number` (`task_number`) USING BTREE,
  KEY `idx_creator_id` (`creator_id`) USING BTREE,
  KEY `idx_assignee_id` (`assignee_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_priority` (`priority`) USING BTREE,
  KEY `idx_due_date` (`due_date`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE,
  KEY `idx_department_id` (`department_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='任务表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_task_attachment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_task_attachment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件名',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件URL',
  `file_size` bigint NOT NULL COMMENT '文件大小（字节）',
  `file_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件类型',
  `upload_user_id` bigint NOT NULL COMMENT '上传用户ID',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_task_id` (`task_id`) USING BTREE,
  KEY `idx_upload_user_id` (`upload_user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='任务附件表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_task_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_task_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `user_id` bigint NOT NULL COMMENT '评论用户ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '评论内容',
  `reply_to_user_id` bigint DEFAULT NULL COMMENT '回复给用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除（0否 1是）',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_task_id` (`task_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='任务评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_todo_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_todo_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '待办ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '描述',
  `priority` tinyint(1) NOT NULL DEFAULT '1' COMMENT '优先级: 1低 2中 3高',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING待办 IN_PROGRESS进行中 COMPLETED已完成 CANCELLED已取消',
  `due_date` date DEFAULT NULL COMMENT '截止日期',
  `completed_time` datetime DEFAULT NULL COMMENT '完成时间',
  `del_flag` int DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_priority` (`priority`) USING BTREE,
  KEY `idx_due_date` (`due_date`) USING BTREE,
  KEY `idx_user_status` (`user_id`,`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=27 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='待办事项表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_typing_status`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_typing_status` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `user_id` bigint NOT NULL COMMENT '正在输入的用户ID',
  `typing_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'TEXT' COMMENT '输入类型: TEXT文本 VOICE语音',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_conversation_user` (`conversation_id`,`user_id`) USING BTREE,
  KEY `idx_update_time` (`update_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='输入状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_url_metadata`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_url_metadata` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '元数据 ID，主键',
  `url` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'URL 地址',
  `title` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '页面标题',
  `description` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '页面描述',
  `image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '缩略图 URL',
  `site_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '网站名称',
  `favicon_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '网站图标',
  `content_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '内容类型：article 文章 website 网站 video 视频 image 图片',
  `raw_html` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '原始 HTML 内容（用于缓存）',
  `fetch_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '抓取状态：PENDING 待抓取 SUCCESS 成功 FAILED 失败',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误信息',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_url` (`url`(255)) USING BTREE,
  KEY `idx_expire_time` (`expire_time`) USING BTREE,
  KEY `idx_fetch_status` (`fetch_status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='URL 元数据表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户名',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '密码(BCrypt加密)',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '昵称',
  `avatar` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '头像URL',
  `gender` tinyint(1) DEFAULT '0' COMMENT '性别: 0保密 1男 2女',
  `mobile` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态: 0禁用 1正常',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'USER' COMMENT '角色',
  `signature` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '个性签名',
  `department` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部门',
  `position` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '职位',
  `last_online_time` datetime DEFAULT NULL COMMENT '最后在线时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `birthday` date DEFAULT NULL COMMENT '生日',
  `user_status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `status_update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_username` (`username`) USING BTREE,
  KEY `idx_mobile` (`mobile`) USING BTREE,
  KEY `idx_email` (`email`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_last_online_time` (`last_online_time`) USING BTREE,
  KEY `idx_status_username` (`status`,`username`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=132 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='IM用户表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_application`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_application` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `app_id` bigint NOT NULL COMMENT '应用ID',
  `is_pinned` tinyint DEFAULT '0' COMMENT '是否固定到工作台：0=否 1=是',
  `sort_order` int DEFAULT '0' COMMENT '排序位置',
  `app_config` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '应用配置（JSON格式）',
  `last_used_time` datetime DEFAULT NULL COMMENT '最后使用时间',
  `use_count` int DEFAULT '0' COMMENT '使用次数',
  `is_enabled` tinyint DEFAULT '1' COMMENT '是否启用：0=禁用 1=启用',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_app` (`user_id`,`app_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_app_id` (`app_id`) USING BTREE,
  KEY `idx_is_enabled` (`is_enabled`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户应用安装表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_device`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_device` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `device_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备ID（客户端生成，UUID格式）',
  `device_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备类型：web/ios/android/pc/mac/mini',
  `device_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备名称（如：iPhone 14 Pro、Chrome浏览器）',
  `online_status` tinyint DEFAULT '0' COMMENT '在线状态：0=离线 1=在线',
  `last_online_time` datetime DEFAULT NULL COMMENT '最后上线时间',
  `last_heartbeat_time` datetime DEFAULT NULL COMMENT '最后心跳时间',
  `client_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '客户端版本号',
  `os_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作系统版本',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'IP地址',
  `is_active` tinyint DEFAULT '1' COMMENT '是否当前活跃设备',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_device` (`user_id`,`device_id`) USING BTREE COMMENT '鐢ㄦ埛璁惧?鍞?竴绱㈠紩',
  KEY `idx_user_id` (`user_id`) USING BTREE COMMENT '鐢ㄦ埛ID绱㈠紩',
  KEY `idx_device_type` (`device_type`) USING BTREE COMMENT '璁惧?绫诲瀷绱㈠紩',
  KEY `idx_online_status` (`online_status`) USING BTREE COMMENT '鍦ㄧ嚎鐘舵?绱㈠紩',
  KEY `idx_heartbeat_time` (`last_heartbeat_time`) USING BTREE COMMENT '蹇冭烦鏃堕棿绱㈠紩锛堢敤浜庢煡璇㈣秴鏃惰?澶囷級'
) ENGINE=InnoDB AUTO_INCREMENT=121 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户设备表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_layout`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_layout` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `layout_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `layout_config` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_layout` (`user_id`,`layout_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_role_id` (`role_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_session` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `is_pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶',
  `pinned_time` datetime DEFAULT NULL COMMENT '置顶时间',
  `is_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否免打扰',
  `is_archived` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否归档',
  `unread_count` int NOT NULL DEFAULT '0' COMMENT '未读消息数',
  `last_read_message_id` bigint DEFAULT NULL COMMENT '最后已读消息ID',
  `draft_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '草稿内容',
  `draft_time` datetime DEFAULT NULL COMMENT '草稿时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `deleted_time` datetime DEFAULT NULL COMMENT '删除时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_conversation` (`user_id`,`conversation_id`) USING BTREE,
  KEY `idx_conversation_id` (`conversation_id`) USING BTREE,
  KEY `idx_is_pinned` (`user_id`,`is_pinned`) USING BTREE,
  KEY `idx_update_time` (`user_id`,`update_time`) USING BTREE,
  KEY `idx_user_pinned_time` (`user_id`,`is_deleted`,`is_pinned`,`update_time`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=32 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户会话状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_setting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_setting` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '设置ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `setting_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设置键',
  `setting_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '设置值',
  `setting_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'NOTIFICATION' COMMENT '设置类型: NOTIFICATION通知 PRIVACY隐私 DISPLAY显示',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_setting_key` (`user_id`,`setting_key`) USING BTREE,
  KEY `idx_setting_type` (`setting_type`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=1088 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户设置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_settings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_settings` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '设置ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `setting_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设置键',
  `setting_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '设置值（JSON格式）',
  `setting_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'general' COMMENT '设置类型：general/notification/security/storage',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_setting` (`user_id`,`setting_key`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_setting_type` (`setting_type`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户设置表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_user_sync_point`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_user_sync_point` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `device_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备ID',
  `last_sync_time` bigint NOT NULL DEFAULT '0' COMMENT '最后同步时间戳',
  `last_message_id` bigint DEFAULT '0' COMMENT '最后同步消息ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_device` (`user_id`,`device_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户消息同步点表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_video_call`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_video_call` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `caller_id` bigint NOT NULL COMMENT '发起者ID',
  `callee_id` bigint NOT NULL COMMENT '接收者ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'VOICE语音 VIDEO视频',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING进行中 ACCEPTED接通 REJECTED拒绝 ENDED结束',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `duration` int DEFAULT NULL COMMENT '时长（秒）',
  `reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结束原因',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_caller_id` (`caller_id`) USING BTREE,
  KEY `idx_callee_id` (`callee_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE,
  KEY `idx_caller_status` (`caller_id`,`status`) USING BTREE,
  KEY `idx_callee_status` (`callee_id`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='音视频通话记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_video_call_participant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_video_call_participant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '参与者ID',
  `call_id` bigint NOT NULL COMMENT '通话ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户名称（冗余）',
  `user_avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户头像（冗余）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'INVITED' COMMENT '参与状态：INVITED已邀请, JOINED已加入, LEFT已离开, REJECTED已拒绝',
  `join_time` datetime DEFAULT NULL COMMENT '加入时间',
  `leave_time` datetime DEFAULT NULL COMMENT '离开时间',
  `is_muted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否静音',
  `is_camera_off` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否关闭摄像头',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_call_user` (`call_id`,`user_id`) USING BTREE,
  KEY `idx_call_id` (`call_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='视频通话参与者表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_video_meeting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_video_meeting` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会议ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '会议描述',
  `host_id` bigint NOT NULL COMMENT '发起人ID',
  `host_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发起人名称',
  `meeting_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MEETING' COMMENT '会议类型：MEETING会议 WEBINAR网络研讨会',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SCHEDULED' COMMENT '会议状态：SCHEDULED预定 IN_PROGRESS进行中 ENDED已结束 CANCELLED已取消',
  `scheduled_start_time` datetime DEFAULT NULL COMMENT '预定开始时间',
  `scheduled_end_time` datetime DEFAULT NULL COMMENT '预定结束时间',
  `actual_start_time` datetime DEFAULT NULL COMMENT '实际开始时间',
  `actual_end_time` datetime DEFAULT NULL COMMENT '实际结束时间',
  `duration` int DEFAULT NULL COMMENT '会议时长（分钟）',
  `max_participants` int DEFAULT '100' COMMENT '最大参与人数',
  `current_participants` int DEFAULT '0' COMMENT '当前参与人数',
  `require_password` tinyint(1) DEFAULT '0' COMMENT '是否需要密码',
  `meeting_password` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会议密码',
  `mute_on_join` tinyint(1) DEFAULT '0' COMMENT '是否开启入会静音',
  `allow_screen_share` tinyint(1) DEFAULT '1' COMMENT '是否允许屏幕共享',
  `allow_record` tinyint(1) DEFAULT '0' COMMENT '是否允许录制',
  `record_file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '录制文件路径',
  `room_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '房间ID（用于WebRTC）',
  `meeting_link` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会议链接',
  `del_flag` tinyint(1) DEFAULT '0' COMMENT '是否已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_host_id` (`host_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_create_time` (`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='视频会议表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_video_meeting_participant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_video_meeting_participant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '参与者ID',
  `meeting_id` bigint NOT NULL COMMENT '会议ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户名称',
  `user_avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户头像',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'PARTICIPANT' COMMENT '角色：HOST主持人 CO_HOST联席主持人 PARTICIPANT参与者',
  `join_time` datetime DEFAULT NULL COMMENT '加入时间',
  `leave_time` datetime DEFAULT NULL COMMENT '离开时间',
  `is_muted` tinyint(1) DEFAULT '0' COMMENT '是否静音',
  `video_enabled` tinyint(1) DEFAULT '1' COMMENT '是否开启视频',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_meeting_user` (`meeting_id`,`user_id`) USING BTREE,
  KEY `idx_meeting_id` (`meeting_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='视频会议参与者表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_voice_transcript`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_voice_transcript` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `voice_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '原始语音文件URL',
  `duration` int NOT NULL COMMENT '语音时长（秒）',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '转换状态：PENDING待处理, PROCESSING处理中, SUCCESS成功, FAILED失败',
  `transcript_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '识别文本结果',
  `language` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT 'zh-CN' COMMENT '语言类型：zh-CN中文, en-US英文等',
  `confidence` int DEFAULT NULL COMMENT '置信度（0-100）',
  `provider` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '第三方服务商：ALIYUN阿里云, XUNFEI讯飞, TENCENT腾讯',
  `request_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '服务请求ID',
  `error_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误码',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '错误信息',
  `process_duration` bigint DEFAULT NULL COMMENT '处理时长（毫秒）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_message_id` (`message_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='语音转文字记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_work_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_work_report` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint NOT NULL COMMENT '提交人ID',
  `report_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '日志类型（DAILY日报 WEEKLY周报 MONTHLY月报）',
  `report_date` date NOT NULL COMMENT '报告日期',
  `work_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '工作内容',
  `completion_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'COMPLETED' COMMENT '完成状态（COMPLETED已完成 IN_PROGRESS进行中 PENDING待处理）',
  `tomorrow_plan` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '明日计划',
  `issues` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '遇到的问题',
  `attachments` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件（多个附件用逗号分隔）',
  `work_hours` decimal(4,2) DEFAULT NULL COMMENT '工作时长（小时）',
  `visibility` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'DEPARTMENT' COMMENT '可见范围（PRIVATE私有 DEPARTMENT部门 PUBLIC公开）',
  `submit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'SUBMITTED' COMMENT '状态（DRAFT草稿 SUBMITTED已提交 APPROVED已审批 REJECTED已退回）',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_report_type` (`report_type`) USING BTREE,
  KEY `idx_report_date` (`report_date`) USING BTREE,
  KEY `idx_submit_time` (`submit_time`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `fk_work_report_approver` (`approver_id`) USING BTREE,
  KEY `idx_user_status` (`user_id`,`status`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=44 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='工作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_work_report_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_work_report_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `report_id` bigint NOT NULL COMMENT '日志ID',
  `user_id` bigint NOT NULL COMMENT '评论人ID',
  `content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '评论内容',
  `parent_id` bigint DEFAULT NULL COMMENT '父评论ID（回复）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_report_id` (`report_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_parent_id` (`parent_id`) USING BTREE,
  KEY `idx_report_parent` (`report_id`,`parent_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='工作日志评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `im_work_report_like`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `im_work_report_like` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '点赞ID',
  `report_id` bigint NOT NULL COMMENT '日志ID',
  `user_id` bigint NOT NULL COMMENT '点赞人ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_report_user` (`report_id`,`user_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE,
  KEY `idx_report_id` (`report_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='工作日志点赞表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

LOCK TABLES `im_role` WRITE;
/*!40000 ALTER TABLE `im_role` DISABLE KEYS */;
INSERT INTO `im_role` VALUES (1,'超级管理员','SUPER_ADMIN','拥有系统所有权限，不可删除',1,1,1,1,'#f56c6c','2026-02-02 17:05:46','2026-02-02 17:05:46',0),(2,'管理员','ADMIN','拥有大部分管理权限，可管理用户和群组',2,1,1,2,'#e6a23c','2026-02-02 17:05:46','2026-02-02 17:05:46',0),(3,'普通用户','USER','普通用户，使用IM基本功能',4,1,1,3,'#409eff','2026-02-02 17:05:46','2026-02-02 17:05:46',0),(4,'访客','GUEST','访客用户，权限受限',4,1,1,4,'#909399','2026-02-02 17:05:46','2026-02-02 17:05:46',0);
/*!40000 ALTER TABLE `im_role` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_role_permission` WRITE;
/*!40000 ALTER TABLE `im_role_permission` DISABLE KEYS */;
INSERT INTO `im_role_permission` VALUES (1,1,1,'2026-02-02 17:05:48'),(2,1,10,'2026-02-02 17:05:48'),(3,1,20,'2026-02-02 17:05:48'),(4,1,30,'2026-02-02 17:05:48'),(5,1,40,'2026-02-02 17:05:48'),(6,1,50,'2026-02-02 17:05:48'),(7,1,60,'2026-02-02 17:05:48'),(8,1,70,'2026-02-02 17:05:48'),(9,1,80,'2026-02-02 17:05:48'),(10,1,2,'2026-02-02 17:05:48'),(11,1,3,'2026-02-02 17:05:48'),(12,1,4,'2026-02-02 17:05:48'),(13,1,5,'2026-02-02 17:05:48'),(14,1,6,'2026-02-02 17:05:48'),(15,1,11,'2026-02-02 17:05:48'),(16,1,12,'2026-02-02 17:05:48'),(17,1,13,'2026-02-02 17:05:48'),(18,1,14,'2026-02-02 17:05:48'),(19,1,15,'2026-02-02 17:05:48'),(20,1,21,'2026-02-02 17:05:48'),(21,1,22,'2026-02-02 17:05:48'),(22,1,23,'2026-02-02 17:05:48'),(23,1,31,'2026-02-02 17:05:48'),(24,1,32,'2026-02-02 17:05:48'),(25,1,33,'2026-02-02 17:05:48'),(26,1,41,'2026-02-02 17:05:48'),(27,1,42,'2026-02-02 17:05:48'),(28,1,43,'2026-02-02 17:05:48'),(29,1,44,'2026-02-02 17:05:48'),(30,1,51,'2026-02-02 17:05:48'),(31,1,52,'2026-02-02 17:05:48'),(32,1,61,'2026-02-02 17:05:48'),(33,1,62,'2026-02-02 17:05:48'),(34,1,63,'2026-02-02 17:05:48'),(35,1,71,'2026-02-02 17:05:48'),(36,1,72,'2026-02-02 17:05:48'),(37,1,73,'2026-02-02 17:05:48'),(38,1,74,'2026-02-02 17:05:48'),(39,1,81,'2026-02-02 17:05:48'),(40,1,82,'2026-02-02 17:05:48'),(64,2,20,'2026-02-02 17:05:48'),(65,2,22,'2026-02-02 17:05:48'),(66,2,23,'2026-02-02 17:05:48'),(67,2,21,'2026-02-02 17:05:48'),(68,2,30,'2026-02-02 17:05:48'),(69,2,31,'2026-02-02 17:05:48'),(70,2,32,'2026-02-02 17:05:48'),(71,2,33,'2026-02-02 17:05:48'),(72,2,70,'2026-02-02 17:05:48'),(73,2,72,'2026-02-02 17:05:48'),(74,2,71,'2026-02-02 17:05:48'),(75,2,74,'2026-02-02 17:05:48'),(76,2,73,'2026-02-02 17:05:48'),(77,2,50,'2026-02-02 17:05:48'),(78,2,52,'2026-02-02 17:05:48'),(79,2,51,'2026-02-02 17:05:48'),(80,2,40,'2026-02-02 17:05:48'),(81,2,42,'2026-02-02 17:05:48'),(82,2,43,'2026-02-02 17:05:48'),(83,2,41,'2026-02-02 17:05:48'),(84,2,44,'2026-02-02 17:05:48'),(85,2,60,'2026-02-02 17:05:48'),(86,2,62,'2026-02-02 17:05:48'),(87,2,61,'2026-02-02 17:05:48'),(88,2,63,'2026-02-02 17:05:48'),(89,2,80,'2026-02-02 17:05:48'),(90,2,82,'2026-02-02 17:05:48'),(91,2,81,'2026-02-02 17:05:48'),(92,2,1,'2026-02-02 17:05:48'),(93,2,3,'2026-02-02 17:05:48'),(94,2,4,'2026-02-02 17:05:48'),(95,2,2,'2026-02-02 17:05:48'),(96,2,5,'2026-02-02 17:05:48'),(97,2,6,'2026-02-02 17:05:48'),(127,3,1,'2026-02-02 17:05:49'),(128,3,2,'2026-02-02 17:05:49'),(129,3,20,'2026-02-02 17:05:49'),(130,3,21,'2026-02-02 17:05:49'),(131,3,30,'2026-02-02 17:05:49'),(132,3,31,'2026-02-02 17:05:49');
/*!40000 ALTER TABLE `im_role_permission` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_permission` WRITE;
/*!40000 ALTER TABLE `im_permission` DISABLE KEYS */;
INSERT INTO `im_permission` VALUES (1,0,'用户管理','system:user',1,'/admin/users',NULL,'User',1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(2,1,'用户查询','system:user:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(3,1,'用户新增','system:user:add',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(4,1,'用户修改','system:user:edit',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(5,1,'用户删除','system:user:remove',2,NULL,NULL,NULL,4,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(6,1,'重置密码','system:user:resetPwd',2,NULL,NULL,NULL,5,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(10,0,'角色管理','system:role',1,'/admin/roles',NULL,'UserFilled',2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(11,10,'角色查询','system:role:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(12,10,'角色新增','system:role:add',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(13,10,'角色修改','system:role:edit',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(14,10,'角色删除','system:role:remove',2,NULL,NULL,NULL,4,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(15,10,'分配权限','system:role:assignPermission',2,NULL,NULL,NULL,5,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(20,0,'群组管理','im:group',1,'/admin/groups',NULL,'ChatDotRound',3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(21,20,'群组查询','im:group:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(22,20,'群组解散','im:group:dismiss',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(23,20,'群组禁言','im:group:mute',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(30,0,'消息管理','im:message',1,'/admin/messages',NULL,'ChatLineSquare',4,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(31,30,'消息查询','im:message:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(32,30,'消息删除','im:message:remove',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(33,30,'敏感词配置','im:message:sensitiveWord',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(40,0,'部门管理','system:dept',1,'/admin/departments',NULL,'OfficeBuilding',5,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(41,40,'部门查询','system:dept:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(42,40,'部门新增','system:dept:add',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(43,40,'部门修改','system:dept:edit',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(44,40,'部门删除','system:dept:remove',2,NULL,NULL,NULL,4,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(50,0,'系统设置','system:config',1,'/admin/settings',NULL,'Setting',6,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(51,50,'配置查询','system:config:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(52,50,'配置修改','system:config:edit',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(60,0,'操作日志','system:log',1,'/admin/logs',NULL,'Document',7,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(61,60,'日志查询','system:log:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(62,60,'日志导出','system:log:export',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(63,60,'日志删除','system:log:remove',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:47','2026-02-02 17:05:47'),(70,0,'数据备份','system:backup',1,'/admin/backup',NULL,'FolderOpened',8,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(71,70,'备份查询','system:backup:query',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(72,70,'备份创建','system:backup:create',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(73,70,'备份恢复','system:backup:restore',2,NULL,NULL,NULL,3,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(74,70,'备份删除','system:backup:remove',2,NULL,NULL,NULL,4,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(80,0,'系统监控','system:monitor',1,'/admin/monitor',NULL,'Monitor',9,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(81,80,'监控查看','system:monitor:view',2,NULL,NULL,NULL,1,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48'),(82,80,'用户踢出','system:monitor:kick',2,NULL,NULL,NULL,2,1,1,'2026-02-02 17:05:48','2026-02-02 17:05:48');
/*!40000 ALTER TABLE `im_permission` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_system_config` WRITE;
/*!40000 ALTER TABLE `im_system_config` DISABLE KEYS */;
INSERT INTO `im_system_config` VALUES (5,'system.name','即时通讯系统','STRING','系统的名称','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(6,'system.version','1.0.0','STRING','系统的版本号','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(7,'system.copyright','© 2026 即时通讯系统','STRING','系统的版权信息','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(8,'system.logo','https://randomuser.me/api/portraits/lego/1.jpg','STRING','系统的Logo图片URL','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(9,'system.favicon','https://randomuser.me/api/portraits/lego/2.jpg','STRING','系统的favicon图标URL','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(10,'system.title','即时通讯系统','STRING','系统的页面标题','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(11,'system.keyword','即时通讯,聊天,消息','STRING','系统的SEO关键词','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(12,'system.description','企业级即时通讯系统','STRING','系统的SEO描述','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(13,'system.captcha.enabled','true','BOOLEAN','是否启用验证码','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(14,'system.captcha.type','math','STRING','验证码的类型，支持math和char','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(15,'system.login.maxFailCount','5','NUMBER','登录失败的最大次数，超过后账号将被锁定','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(16,'system.login.lockTime','30','NUMBER','登录失败后账号锁定的时间，单位分钟','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(17,'system.session.timeout','3600','NUMBER','用户会话的超时时间，单位秒','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(18,'system.upload.maxSize','10485760','NUMBER','上传文件的最大大小，单位字节','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(19,'system.upload.allowedExts','jpg,png,gif,bmp,doc,docx,xls,xlsx,pdf,zip,rar','STRING','允许上传的文件扩展名，多个用逗号分隔','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(20,'system.email.host','smtp.example.com','STRING','邮件发送服务器的地址','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(21,'system.email.port','25','NUMBER','邮件发送服务器的端口','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(22,'system.email.username','admin@example.com','STRING','邮件发送服务器的用户名','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(23,'system.email.password','password','STRING','邮件发送服务器的密码','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(24,'system.email.from','admin@example.com','STRING','邮件的发送者地址','ACTIVE','2026-01-30 17:16:57','2026-01-30 17:16:57'),(25,'message.edit.time.limit','15','DYNAMIC','消息编辑时间限制(分钟)','ACTIVE','2026-02-25 15:51:29','2026-02-25 15:51:29'),(26,'scheduled.message.max.days','7','DYNAMIC','定时消息最大预约天数','ACTIVE','2026-02-25 15:51:29','2026-02-25 15:51:29'),(27,'message.retry.max.count','3','DYNAMIC','消息发送重试最大次数','ACTIVE','2026-02-25 15:51:29','2026-02-25 15:51:29'),(28,'message.retry.interval.ms','5000','DYNAMIC','消息发送重试间隔(毫秒)','ACTIVE','2026-02-25 15:51:29','2026-02-25 15:51:29');
/*!40000 ALTER TABLE `im_system_config` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_email_template` WRITE;
/*!40000 ALTER TABLE `im_email_template` DISABLE KEYS */;
INSERT INTO `im_email_template` VALUES (1,'入职欢迎','WELCOME','欢迎加入${companyName}大家庭！','<html><body><h1>亲爱的${userName}，</h1><p>欢迎加入<strong>${companyName}</strong>！</p><p>您的入职信息如下：</p><ul><li>入职日期：${joinDate}</li><li>部门：${department}</li><li>职位：${position}</li></ul><p>如有任何问题，请联系HR：${hrName} (${hrEmail})</p><p>祝您工作愉快！</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"companyName\",\"label\":\"公司名称\"},{\"name\":\"userName\",\"label\":\"员工姓名\"},{\"name\":\"joinDate\",\"label\":\"入职日期\"},{\"name\":\"department\",\"label\":\"部门\"},{\"name\":\"position\",\"label\":\"职位\"},{\"name\":\"hrName\",\"label\":\"HR姓名\"},{\"name\":\"hrEmail\",\"label\":\"HR邮箱\"}]',1,0,'入职','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','新员工入职欢迎邮件模板'),(2,'会议通知','MEETING_NOTICE','【会议通知】${meetingTitle}','<html><body><h2>会议通知</h2><p>尊敬的${userName}，</p><p>您好！您有一场会议需要参加：</p><ul><li><strong>会议主题：</strong>${meetingTitle}</li><li><strong>会议时间：</strong>${meetingTime}</li><li><strong>会议地点：</strong>${meetingRoom}</li><li><strong>主持人：</strong>${host}</li><li><strong>参会人员：</strong>${participants}</li></ul><p><strong>会议内容：</strong></p><p>${meetingContent}</p><p>请准时参加，如有特殊情况请提前联系主持人。</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"收件人姓名\"},{\"name\":\"meetingTitle\",\"label\":\"会议标题\"},{\"name\":\"meetingTime\",\"label\":\"会议时间\"},{\"name\":\"meetingRoom\",\"label\":\"会议地点\"},{\"name\":\"host\",\"label\":\"主持人\"},{\"name\":\"participants\",\"label\":\"参会人员\"},{\"name\":\"meetingContent\",\"label\":\"会议内容\"}]',1,0,'通知','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','会议通知邮件模板'),(3,'项目提醒','PROJECT_REMINDER','【项目提醒】${projectName} - ${reminderType}','<html><body><h2>项目提醒</h2><p>亲爱的${userName}，</p><p>关于项目 <strong>${projectName}</strong> 的提醒：</p><ul><li><strong>提醒类型：</strong>${reminderType}</li><li><strong>截止日期：</strong>${deadline}</li><li><strong>相关任务：</strong>${taskName}</li></ul><p><strong>详细内容：</strong></p><p>${content}</p><p>请及时处理，谢谢！</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"收件人姓名\"},{\"name\":\"projectName\",\"label\":\"项目名称\"},{\"name\":\"reminderType\",\"label\":\"提醒类型\"},{\"name\":\"deadline\",\"label\":\"截止日期\"},{\"name\":\"taskName\",\"label\":\"任务名称\"},{\"name\":\"content\",\"label\":\"详细内容\"}]',1,0,'提醒','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','项目进度提醒邮件模板'),(4,'系统公告','SYSTEM_ANNOUNCEMENT','【系统公告】${title}','<html><body><div style=\"background:#f5f5f5;padding:20px;\"><h2 style=\"color:#333;\">📢 系统公告</h2><h3 style=\"color:#666;\">${title}</h3><div style=\"background:#fff;padding:20px;margin-top:15px;border-radius:5px;\"><p>${content}</p></div><p style=\"color:#999;font-size:12px;margin-top:20px;\">发布时间：${publishTime}</p></div></body></html>','SYSTEM','ALL','[{\"name\":\"title\",\"label\":\"公告标题\"},{\"name\":\"content\",\"label\":\"公告内容\"},{\"name\":\"publishTime\",\"label\":\"发布时间\"}]',1,0,'公告','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','系统公告邮件模板'),(5,'请假审批','LEAVE_APPROVAL','【审批通知】您的请假申请已${approvalResult}','<html><body><h2>请假审批结果</h2><p>尊敬的${userName}，</p><p>您的请假申请已处理：</p><ul><li><strong>请假类型：</strong>${leaveType}</li><li><strong>开始时间：</strong>${startTime}</li><li><strong>结束时间：</strong>${endTime}</li><li><strong>请假原因：</strong>${reason}</li><li><strong>审批结果：</strong><span style=\"color:${resultColor};\">${approvalResult}</span></li><li><strong>审批意见：</strong>${comment}</li></ul><p>如有疑问，请联系HR。</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"申请人姓名\"},{\"name\":\"leaveType\",\"label\":\"请假类型\"},{\"name\":\"startTime\",\"label\":\"开始时间\"},{\"name\":\"endTime\",\"label\":\"结束时间\"},{\"name\":\"reason\",\"label\":\"请假原因\"},{\"name\":\"approvalResult\",\"label\":\"审批结果\"},{\"name\":\"comment\",\"label\":\"审批意见\"},{\"name\":\"resultColor\",\"label\":\"结果颜色\"}]',1,0,'审批','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','请假审批通知模板'),(6,'生日祝福','BIRTHDAY_WISH','🎂 祝${userName}生日快乐！','<html><body style=\"text-align:center;\"><div style=\"max-width:600px;margin:0 auto;padding:20px;\"><h1 style=\"color:#ff6b6b;\">🎂 生日快乐！</h1><div style=\"background:linear-gradient(135deg,#667eea,#764ba2);color:white;padding:40px;border-radius:20px;margin:20px 0;\"><h2>亲爱的 ${userName}，</h2><p style=\"font-size:18px;\">在这特别的日子里，</p><p style=\"font-size:24px;font-weight:bold;\">祝您生日快乐！</p><p style=\"font-size:18px;\">愿您天天开心，工作顺利！</p></div><p style=\"color:#666;\">— 来自 ${companyName} 大家庭的祝福</p></div></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"员工姓名\"},{\"name\":\"companyName\",\"label\":\"公司名称\"}]',1,0,'祝福','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','员工生日祝福邮件模板'),(7,'绩效考核','PERFORMANCE_REVIEW','【绩效考核】${year}年度绩效评估通知','<html><body><h2>年度绩效评估</h2><p>尊敬的${userName}，</p><p>${year}年度绩效评估已经开始，请您尽快完成以下事项：</p><ul><li><strong>评估周期：</strong>${year}年1月1日 - ${year}年12月31日</li><li><strong>自评截止：</strong>${selfReviewDeadline}</li><li><strong>评估人：</strong>${evaluator}</li></ul><p>请登录系统完成自评，逾期将影响评估结果。</p><p>如有疑问，请联系HR。</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"员工姓名\"},{\"name\":\"year\",\"label\":\"年度\"},{\"name\":\"selfReviewDeadline\",\"label\":\"自评截止日期\"},{\"name\":\"evaluator\",\"label\":\"评估人\"}]',1,0,'通知','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','绩效考核评估通知模板'),(8,'费用报销','EXPENSE_APPROVAL','【报销通知】您的报销申请已${approvalResult}','<html><body><h2>费用报销审批结果</h2><p>尊敬的${userName}，</p><p>您的报销申请已处理：</p><ul><li><strong>报销类型：</strong>${expenseType}</li><li><strong>报销金额：</strong>¥${amount}</li><li><strong>费用日期：</strong>${expenseDate}</li><li><strong>审批结果：</strong>${approvalResult}</li><li><strong>审批意见：</strong>${comment}</li></ul><p>款项将在3-5个工作日内到账。</p></body></html>','SYSTEM','INTERNAL','[{\"name\":\"userName\",\"label\":\"申请人姓名\"},{\"name\":\"expenseType\",\"label\":\"报销类型\"},{\"name\":\"amount\",\"label\":\"报销金额\"},{\"name\":\"expenseDate\",\"label\":\"费用日期\"},{\"name\":\"approvalResult\",\"label\":\"审批结果\"},{\"name\":\"comment\",\"label\":\"审批意见\"}]',1,0,'审批','admin','2026-02-27 14:06:37','','2026-02-27 14:06:37','费用报销审批通知模板');
/*!40000 ALTER TABLE `im_email_template` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_emoji` WRITE;
/*!40000 ALTER TABLE `im_emoji` DISABLE KEYS */;
INSERT INTO `im_emoji` VALUES (19,'微笑','FACE','https://randomuser.me/api/portraits/lego/1.jpg',':)',24,24,1,1,1,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(20,'大笑','FACE','https://randomuser.me/api/portraits/lego/2.jpg',':-D',24,24,1,1,2,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(21,'哭泣','FACE','https://randomuser.me/api/portraits/lego/3.jpg',':(',24,24,1,1,3,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(22,'愤怒','FACE','https://randomuser.me/api/portraits/lego/4.jpg','>:(',24,24,1,1,4,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(23,'惊讶','FACE','https://randomuser.me/api/portraits/lego/5.jpg',':o',24,24,1,1,5,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(24,'思考','FACE','https://randomuser.me/api/portraits/lego/6.jpg',':thinking:',24,24,1,1,6,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(25,'爱心','SYMBOL','https://randomuser.me/api/portraits/lego/7.jpg','<3',24,24,1,1,7,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(26,'点赞','SYMBOL','https://randomuser.me/api/portraits/lego/8.jpg',':thumbsup:',24,24,1,1,8,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(27,'差评','SYMBOL','https://randomuser.me/api/portraits/lego/9.jpg',':thumbsdown:',24,24,1,1,9,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(28,'庆祝','ACTIVITY','https://randomuser.me/api/portraits/lego/10.jpg',':party:',24,24,1,1,10,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(29,'加油','ACTIVITY','https://randomuser.me/api/portraits/lego/11.jpg',':fighting:',24,24,1,1,11,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(30,'胜利','ACTIVITY','https://randomuser.me/api/portraits/lego/12.jpg',':v:',24,24,1,1,12,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(31,'礼物','OBJECT','https://randomuser.me/api/portraits/lego/13.jpg',':gift:',24,24,1,1,13,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(32,'蛋糕','OBJECT','https://randomuser.me/api/portraits/lego/14.jpg',':cake:',24,24,1,1,14,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(33,'咖啡','OBJECT','https://randomuser.me/api/portraits/lego/15.jpg',':coffee:',24,24,1,1,15,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(34,'动物','ANIMAL','https://randomuser.me/api/portraits/lego/16.jpg',':cat:',24,24,1,1,16,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(35,'狗','ANIMAL','https://randomuser.me/api/portraits/lego/17.jpg',':dog:',24,24,1,1,17,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(36,'熊猫','ANIMAL','https://randomuser.me/api/portraits/lego/18.jpg',':panda:',24,24,1,1,18,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(37,'花朵','PLANT','https://randomuser.me/api/portraits/lego/19.jpg',':flower:',24,24,1,1,19,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(38,'树叶','PLANT','https://randomuser.me/api/portraits/lego/20.jpg',':leaf:',24,24,1,1,20,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(39,'微笑','FACE','https://randomuser.me/api/portraits/lego/1.jpg',':)',24,24,1,1,1,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(40,'大笑','FACE','https://randomuser.me/api/portraits/lego/2.jpg',':-D',24,24,1,1,2,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(41,'哭泣','FACE','https://randomuser.me/api/portraits/lego/3.jpg',':(',24,24,1,1,3,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(42,'愤怒','FACE','https://randomuser.me/api/portraits/lego/4.jpg','>:(',24,24,1,1,4,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(43,'惊讶','FACE','https://randomuser.me/api/portraits/lego/5.jpg',':o',24,24,1,1,5,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(44,'思考','FACE','https://randomuser.me/api/portraits/lego/6.jpg',':thinking:',24,24,1,1,6,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(45,'爱心','SYMBOL','https://randomuser.me/api/portraits/lego/7.jpg','<3',24,24,1,1,7,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(46,'点赞','SYMBOL','https://randomuser.me/api/portraits/lego/8.jpg',':thumbsup:',24,24,1,1,8,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(47,'差评','SYMBOL','https://randomuser.me/api/portraits/lego/9.jpg',':thumbsdown:',24,24,1,1,9,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(48,'庆祝','ACTIVITY','https://randomuser.me/api/portraits/lego/10.jpg',':party:',24,24,1,1,10,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(49,'加油','ACTIVITY','https://randomuser.me/api/portraits/lego/11.jpg',':fighting:',24,24,1,1,11,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(50,'胜利','ACTIVITY','https://randomuser.me/api/portraits/lego/12.jpg',':v:',24,24,1,1,12,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(51,'礼物','OBJECT','https://randomuser.me/api/portraits/lego/13.jpg',':gift:',24,24,1,1,13,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(52,'蛋糕','OBJECT','https://randomuser.me/api/portraits/lego/14.jpg',':cake:',24,24,1,1,14,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(53,'咖啡','OBJECT','https://randomuser.me/api/portraits/lego/15.jpg',':coffee:',24,24,1,1,15,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(54,'动物','ANIMAL','https://randomuser.me/api/portraits/lego/16.jpg',':cat:',24,24,1,1,16,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(55,'狗','ANIMAL','https://randomuser.me/api/portraits/lego/17.jpg',':dog:',24,24,1,1,17,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(56,'熊猫','ANIMAL','https://randomuser.me/api/portraits/lego/18.jpg',':panda:',24,24,1,1,18,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(57,'花朵','PLANT','https://randomuser.me/api/portraits/lego/19.jpg',':flower:',24,24,1,1,19,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(58,'树叶','PLANT','https://randomuser.me/api/portraits/lego/20.jpg',':leaf:',24,24,1,1,20,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(59,'微笑','FACE','https://randomuser.me/api/portraits/lego/1.jpg',':)',24,24,1,1,1,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(60,'大笑','FACE','https://randomuser.me/api/portraits/lego/2.jpg',':-D',24,24,1,1,2,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(61,'哭泣','FACE','https://randomuser.me/api/portraits/lego/3.jpg',':(',24,24,1,1,3,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(62,'愤怒','FACE','https://randomuser.me/api/portraits/lego/4.jpg','>:(',24,24,1,1,4,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(63,'惊讶','FACE','https://randomuser.me/api/portraits/lego/5.jpg',':o',24,24,1,1,5,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(64,'思考','FACE','https://randomuser.me/api/portraits/lego/6.jpg',':thinking:',24,24,1,1,6,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(65,'爱心','SYMBOL','https://randomuser.me/api/portraits/lego/7.jpg','<3',24,24,1,1,7,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(66,'点赞','SYMBOL','https://randomuser.me/api/portraits/lego/8.jpg',':thumbsup:',24,24,1,1,8,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(67,'差评','SYMBOL','https://randomuser.me/api/portraits/lego/9.jpg',':thumbsdown:',24,24,1,1,9,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(68,'庆祝','ACTIVITY','https://randomuser.me/api/portraits/lego/10.jpg',':party:',24,24,1,1,10,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(69,'加油','ACTIVITY','https://randomuser.me/api/portraits/lego/11.jpg',':fighting:',24,24,1,1,11,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(70,'胜利','ACTIVITY','https://randomuser.me/api/portraits/lego/12.jpg',':v:',24,24,1,1,12,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(71,'礼物','OBJECT','https://randomuser.me/api/portraits/lego/13.jpg',':gift:',24,24,1,1,13,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(72,'蛋糕','OBJECT','https://randomuser.me/api/portraits/lego/14.jpg',':cake:',24,24,1,1,14,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(73,'咖啡','OBJECT','https://randomuser.me/api/portraits/lego/15.jpg',':coffee:',24,24,1,1,15,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(74,'动物','ANIMAL','https://randomuser.me/api/portraits/lego/16.jpg',':cat:',24,24,1,1,16,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(75,'狗','ANIMAL','https://randomuser.me/api/portraits/lego/17.jpg',':dog:',24,24,1,1,17,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(76,'熊猫','ANIMAL','https://randomuser.me/api/portraits/lego/18.jpg',':panda:',24,24,1,1,18,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(77,'花朵','PLANT','https://randomuser.me/api/portraits/lego/19.jpg',':flower:',24,24,1,1,19,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(78,'树叶','PLANT','https://randomuser.me/api/portraits/lego/20.jpg',':leaf:',24,24,1,1,20,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(79,'微笑','FACE','https://randomuser.me/api/portraits/lego/1.jpg',':)',24,24,1,1,1,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(80,'大笑','FACE','https://randomuser.me/api/portraits/lego/2.jpg',':-D',24,24,1,1,2,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(81,'哭泣','FACE','https://randomuser.me/api/portraits/lego/3.jpg',':(',24,24,1,1,3,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(82,'愤怒','FACE','https://randomuser.me/api/portraits/lego/4.jpg','>:(',24,24,1,1,4,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(83,'惊讶','FACE','https://randomuser.me/api/portraits/lego/5.jpg',':o',24,24,1,1,5,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(84,'思考','FACE','https://randomuser.me/api/portraits/lego/6.jpg',':thinking:',24,24,1,1,6,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(85,'爱心','SYMBOL','https://randomuser.me/api/portraits/lego/7.jpg','<3',24,24,1,1,7,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(86,'点赞','SYMBOL','https://randomuser.me/api/portraits/lego/8.jpg',':thumbsup:',24,24,1,1,8,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(87,'差评','SYMBOL','https://randomuser.me/api/portraits/lego/9.jpg',':thumbsdown:',24,24,1,1,9,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(88,'庆祝','ACTIVITY','https://randomuser.me/api/portraits/lego/10.jpg',':party:',24,24,1,1,10,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(89,'加油','ACTIVITY','https://randomuser.me/api/portraits/lego/11.jpg',':fighting:',24,24,1,1,11,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(90,'胜利','ACTIVITY','https://randomuser.me/api/portraits/lego/12.jpg',':v:',24,24,1,1,12,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(91,'礼物','OBJECT','https://randomuser.me/api/portraits/lego/13.jpg',':gift:',24,24,1,1,13,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(92,'蛋糕','OBJECT','https://randomuser.me/api/portraits/lego/14.jpg',':cake:',24,24,1,1,14,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(93,'咖啡','OBJECT','https://randomuser.me/api/portraits/lego/15.jpg',':coffee:',24,24,1,1,15,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(94,'动物','ANIMAL','https://randomuser.me/api/portraits/lego/16.jpg',':cat:',24,24,1,1,16,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(95,'狗','ANIMAL','https://randomuser.me/api/portraits/lego/17.jpg',':dog:',24,24,1,1,17,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(96,'熊猫','ANIMAL','https://randomuser.me/api/portraits/lego/18.jpg',':panda:',24,24,1,1,18,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(97,'花朵','PLANT','https://randomuser.me/api/portraits/lego/19.jpg',':flower:',24,24,1,1,19,'2026-01-30 09:00:00','2026-01-30 09:00:00'),(98,'树叶','PLANT','https://randomuser.me/api/portraits/lego/20.jpg',':leaf:',24,24,1,1,20,'2026-01-30 09:00:00','2026-01-30 09:00:00');
/*!40000 ALTER TABLE `im_emoji` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_application` WRITE;
/*!40000 ALTER TABLE `im_application` DISABLE KEYS */;
INSERT INTO `im_application` VALUES (13,'OA系统','OA_SYSTEM','https://randomuser.me/api/portraits/lego/1.jpg','OFFICE','公司内部办公系统','ROUTE','/oa',1,1,1,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(14,'CRM系统','CRM_SYSTEM','https://randomuser.me/api/portraits/lego/2.jpg','OFFICE','客户关系管理系统','ROUTE','/crm',1,1,2,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(15,'ERP系统','ERP_SYSTEM','https://randomuser.me/api/portraits/lego/3.jpg','OFFICE','企业资源规划系统','ROUTE','/erp',1,1,3,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(16,'HR系统','HR_SYSTEM','https://randomuser.me/api/portraits/lego/4.jpg','OFFICE','人力资源管理系统','ROUTE','/hr',1,1,4,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(17,'财务系统','FINANCE_SYSTEM','https://randomuser.me/api/portraits/lego/5.jpg','OFFICE','财务管理系统','ROUTE','/finance',1,1,5,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(18,'项目管理','PROJECT_MANAGE','https://randomuser.me/api/portraits/lego/6.jpg','OFFICE','项目管理系统','ROUTE','/project',1,1,6,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(19,'知识库','KNOWLEDGE_BASE','https://randomuser.me/api/portraits/lego/7.jpg','DATA','公司知识库','ROUTE','/knowledge',1,1,7,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(20,'文档中心','DOCUMENT_CENTER','https://randomuser.me/api/portraits/lego/8.jpg','DATA','文档管理中心','ROUTE','/document',1,1,8,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(21,'数据报表','DATA_REPORT','https://randomuser.me/api/portraits/lego/9.jpg','DATA','数据报表系统','ROUTE','/report',1,1,9,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(22,'BI分析','BI_ANALYSIS','https://randomuser.me/api/portraits/lego/10.jpg','DATA','商业智能分析系统','ROUTE','/bi',1,1,10,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(23,'代码仓库','CODE_REPOSITORY','https://randomuser.me/api/portraits/lego/11.jpg','TOOLS','代码版本管理系统','IFRAME','https://git.example.com',1,1,11,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(24,'测试管理','TEST_MANAGE','https://randomuser.me/api/portraits/lego/12.jpg','TOOLS','测试用例管理系统','ROUTE','/test',1,1,12,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(25,'监控系统','MONITOR_SYSTEM','https://randomuser.me/api/portraits/lego/13.jpg','TOOLS','系统监控平台','IFRAME','https://monitor.example.com',1,1,13,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(26,'日志中心','LOG_CENTER','https://randomuser.me/api/portraits/lego/14.jpg','TOOLS','系统日志管理中心','IFRAME','https://log.example.com',1,1,14,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(27,'API管理','API_MANAGE','https://randomuser.me/api/portraits/lego/15.jpg','TOOLS','API接口管理平台','ROUTE','/api',1,1,15,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(28,'资产系统','ASSET_SYSTEM','https://randomuser.me/api/portraits/lego/16.jpg','OFFICE','固定资产管理系统','ROUTE','/asset',0,1,16,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(29,'采购系统','PURCHASE_SYSTEM','https://randomuser.me/api/portraits/lego/17.jpg','OFFICE','采购管理系统','ROUTE','/purchase',0,1,17,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(30,'库存系统','INVENTORY_SYSTEM','https://randomuser.me/api/portraits/lego/18.jpg','OFFICE','库存管理系统','ROUTE','/inventory',0,1,18,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(31,'销售系统','SALES_SYSTEM','https://randomuser.me/api/portraits/lego/19.jpg','OFFICE','销售管理系统','ROUTE','/sales',0,1,19,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04'),(32,'营销系统','MARKETING_SYSTEM','https://randomuser.me/api/portraits/lego/20.jpg','OFFICE','营销管理系统','ROUTE','/marketing',0,1,20,NULL,'','2026-01-30 16:27:04','','2026-01-30 16:27:04');
/*!40000 ALTER TABLE `im_application` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_app_shortcut` WRITE;
/*!40000 ALTER TABLE `im_app_shortcut` DISABLE KEYS */;
INSERT INTO `im_app_shortcut` VALUES (1,1,1,1,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(2,1,2,2,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(3,1,3,3,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(4,2,1,1,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(5,2,4,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(6,2,5,3,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(7,3,1,1,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(8,3,2,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(9,3,6,3,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(10,4,1,1,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(11,4,3,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(12,4,7,3,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(13,5,1,1,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(14,5,2,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(15,5,8,3,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(16,6,1,1,1,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(17,6,4,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(18,6,9,3,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(19,7,1,1,0,'2026-01-30 16:57:46','2026-01-30 16:57:46'),(20,7,5,2,0,'2026-01-30 16:57:46','2026-01-30 16:57:46');
/*!40000 ALTER TABLE `im_app_shortcut` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_ai_config` WRITE;
/*!40000 ALTER TABLE `im_ai_config` DISABLE KEYS */;
INSERT INTO `im_ai_config` VALUES (1,'qwen','qwen3.5-plus','通义千问 Turbo','sk-sp-REMOVED-BY-SECURITY\r\n',NULL,'https://coding.dashscope.aliyuncs.com/v1',NULL,1,1,0,1,NULL,'',NULL,'',NULL,0);
/*!40000 ALTER TABLE `im_ai_config` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `im_notification_setting` WRITE;
/*!40000 ALTER TABLE `im_notification_setting` DISABLE KEYS */;
INSERT INTO `im_notification_setting` VALUES (1,23,1,1,1,'default',NULL,1,0,NULL,NULL,0,'2026-02-02 13:28:19','2026-02-28 14:21:07');
/*!40000 ALTER TABLE `im_notification_setting` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- ----------------------------
-- 默认管理员账号
-- ----------------------------
INSERT INTO `im_user` (`id`,`username`,`password`,`nickname`,`avatar`,`gender`,`mobile`,`email`,`status`,`role`,`signature`,`department`,`position`,`last_online_time`,`create_time`,`update_time`,`birthday`,`user_status`,`status_update_time`) VALUES
(1,'admin','$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW','管理员',NULL,0,NULL,NULL,1,'SUPER_ADMIN',NULL,'管理层','系统管理员',NULL,'2026-01-01 00:00:00','2026-01-01 00:00:00',NULL,NULL,NULL);

SET FOREIGN_KEY_CHECKS = 1;
