-- 20261118 P2.4 修复：im_group 缺少 member_count 列
-- 背景：实体 ImGroup.memberCount 与 ImGroupMapper.adjustMemberCount 均依赖该列，
--       但权威建表脚本 sql/im.sql 与实际库均缺失，导致建群/调整成员数报 Unknown column。
-- 幂等：仅需在缺失时执行一次；重复执行会因列已存在而报 1060，可忽略。
ALTER TABLE `im_group`
    ADD COLUMN `member_count` int(11) NOT NULL DEFAULT 1 COMMENT '当前成员数' AFTER `max_members`;

-- 回填历史群成员数（按未删除成员统计）
UPDATE `im_group` g
SET g.member_count = (SELECT COUNT(*) FROM `im_group_member` m
                      WHERE m.group_id = g.id AND m.is_deleted = 0);
