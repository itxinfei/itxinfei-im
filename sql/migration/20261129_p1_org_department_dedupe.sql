-- 组织架构数据治理：重复部门、重复成员关系、孤儿成员
-- 2026-11-29，执行前先停写（仅开发/测试库；生产需单独评审）
-- 结果：200 个重复部门 -> 7 个根部门；200 条成员关系 -> 20 条 -> 清理孤儿后 7 条

-- 1. 备份（幂等，可重复执行）
CREATE TABLE IF NOT EXISTS im_department_bak_20261129 AS SELECT * FROM im_department;
CREATE TABLE IF NOT EXISTS im_department_member_bak_20261129 AS SELECT * FROM im_department_member;

-- 2. 删除同名同父的重复部门；只删没有成员挂靠的副本，保留最小 ID
DELETE d
FROM im_department d
JOIN (
  SELECT name, parent_id, MIN(id) AS keep_id
  FROM im_department
  GROUP BY name, parent_id
  HAVING COUNT(*) > 1
) k ON d.name = k.name AND d.parent_id = k.parent_id AND d.id <> k.keep_id
WHERE NOT EXISTS (
  SELECT 1 FROM im_department_member m WHERE m.department_id = d.id
);

-- 3. 同一部门同一用户只保留一条成员关系（保留最小 ID，主部门标记不变）
DELETE FROM im_department_member
WHERE id NOT IN (
  SELECT min_id FROM (
    SELECT MIN(id) AS min_id
    FROM im_department_member
    GROUP BY department_id, user_id
  ) t
);

-- 4. 清理指向不存在用户的孤儿成员关系
DELETE m
FROM im_department_member m
LEFT JOIN sys_user u ON u.user_id = m.user_id
WHERE u.user_id IS NULL;

-- 5. 唯一键兜底，防止重复写入再次发生
SET @has_uk := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'im_department_member'
    AND index_name = 'uk_department_user'
);
SET @ddl := IF(
  @has_uk = 0,
  'ALTER TABLE im_department_member ADD UNIQUE KEY uk_department_user (department_id, user_id)',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
