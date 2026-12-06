-- =============================================================
--  迁移脚本：为预约订单表补「有效时段」唯一约束
--
--  背景
--    下单逻辑是「先查该技师该时段有没有单，再插入」。两步之间存在竞态窗口，
--    实测 10 个请求同时抢同一个时段，会有 3 个同时成功，同一技师同一时段
--    被重复预约。Java 层挡不住，只能由数据库保证。
--
--  做法
--    加一个 STORED 生成列 active_slot：
--      状态为 PENDING / IN_SERVICE 时 = "技师|日期|时段"
--      其余状态（COMPLETED / CANCELLED）= NULL
--    再对它建唯一索引。NULL 不参与唯一性判断，所以：
--      · 同一技师同一时段不能同时存在两张有效单
--      · 取消掉的一单不占位，用户可以重新预约同一时段
--      · 历史单（已完成/已取消）彼此之间不冲突
--
--  注意
--    新库由 schema.sql 直接建出该列，无需执行本脚本；
--    只有「已经建过表」的旧库需要跑一次。执行前先查是否有冲突数据，
--    有冲突的话 ALTER 会失败，需要先处理后重试。
-- =============================================================

USE pet_grooming;

-- 步骤 1：检查是否存在冲突（同一技师同一时段多张有效单）
--   期望结果集为空。若有输出，说明存在历史脏数据，先人工处理。
SELECT tech_id, appoint_date, time_slot, COUNT(*) AS duplicate_count
FROM appoint_order
WHERE order_status <> 'CANCELLED'
GROUP BY tech_id, appoint_date, time_slot
HAVING duplicate_count > 1;

-- 步骤 2：加生成列与唯一索引
ALTER TABLE appoint_order
  ADD COLUMN active_slot VARCHAR(64) GENERATED ALWAYS AS (
    CASE WHEN order_status IN ('PENDING','IN_SERVICE')
      THEN CONCAT(tech_id, '|', appoint_date, '|', time_slot) END
  ) STORED COMMENT '有效时段占位，用于唯一约束',
  ADD UNIQUE KEY uk_active_slot (active_slot);

-- 步骤 3：确认索引已建
SHOW INDEX FROM appoint_order WHERE Key_name = 'uk_active_slot';
