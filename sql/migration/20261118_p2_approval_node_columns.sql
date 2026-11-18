-- 20261118 P2.6 修复：im_approval_node 缺少实例关联与状态列
-- 背景：审批实例创建流程（ImApprovalServiceImpl.createApprovalNodesFromConfig）需要按
--       模板 flowConfig 生成实例节点，并依赖 approval_id/status/approve_type/approver_ids
--       驱动待办与审批流转；但建表脚本仅有模板节点字段，导致实例节点 insert 报
--       Field 'template_id' doesn't have a default value，且待办/流转无可用状态字段。
-- 幂等：列与索引均需在缺失时执行一次；重复执行会因已存在而报 1060/1061，可忽略。
ALTER TABLE `im_approval_node`
    ADD COLUMN `approval_id` bigint(20) NULL COMMENT '审批实例ID（模板节点为空）' AFTER `template_id`,
    ADD COLUMN `approver_ids` varchar(500) NULL COMMENT '审批人ID（逗号分隔）' AFTER `approvers`,
    ADD COLUMN `approve_type` varchar(20) NOT NULL DEFAULT 'ANY' COMMENT '审批方式 ANY或签 ALL会签' AFTER `approver_ids`,
    ADD COLUMN `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '节点状态 PENDING/APPROVED/REJECTED/SKIPPED' AFTER `approve_type`,
    ADD COLUMN `process_time` datetime NULL COMMENT '处理时间' AFTER `sort_order`,
    ADD COLUMN `processor_id` bigint(20) NULL COMMENT '处理人ID' AFTER `process_time`;

ALTER TABLE `im_approval_node`
    ADD INDEX `idx_approval`(`approval_id`) USING BTREE;
