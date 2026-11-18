-- 20261118 P2.4 修复：im_group 缺少 notice 列（群公告）
-- 背景：ImGroup.notice / ImGroupUpdateRequest.notice 已定义且 updateGroup 已处理，
--       但实体标注为非库字段且建表脚本与实际库均缺列，导致群公告无法保存与返回。
-- 幂等：仅需在缺失时执行一次；重复执行会因列已存在而报 1060，可忽略。
ALTER TABLE `im_group`
    ADD COLUMN `notice` varchar(1000) NULL COMMENT '群公告' AFTER `description`;
