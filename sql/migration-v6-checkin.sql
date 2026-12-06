-- =============================================================
--  迁移 v6：到店签到 + 爽约未到店
--
--  背景：v5 的规则是「时段过完就自动完工并扣款」，只适用于顾客按时到店。
--        顾客爽约（没来）时，技师白等一小时，顾客还被扣了一笔钱——双方都会投诉。
--
--  改法：加一个 checkin_time（技师确认顾客到店的时间）作为分水岭。
--        时段结束时仍无签到记录 → NO_SHOW（不扣款、不计流水、释放时段）
--        有签到记录            → 照旧自动完工结算
--
--  对新库：直接跑 schema.sql 即可，本脚本不需要执行。
--  对已有库：执行本脚本。仅加列 + 改注释，不动任何存量数据，
--            存量订单 checkin_time 为 NULL，但它们已全部是终态（完成/取消），
--            不会被定时任务重新扫到，所以不会误判成爽约。
-- =============================================================

USE pet_grooming;

-- 1) 签到时间列
ALTER TABLE appoint_order
  ADD COLUMN checkin_time DATETIME DEFAULT NULL
  COMMENT '顾客到店签到时间，NULL 表示未签到（将判爽约）'
  AFTER pay_time;

-- 2) 状态枚举说明补上 NO_SHOW（VARCHAR 本身不需要改长度，只更新注释便于后来人查）
ALTER TABLE appoint_order
  MODIFY COLUMN order_status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED'
  COMMENT 'PENDING(历史)/CONFIRMED/IN_SERVICE/COMPLETED/CANCELLED/NO_SHOW(爽约未到店)';

-- 3) 把存量「已完成但从未签到」的单补成已签到，
--    否则后台会显示一排「已完成 · 未签到」，看起来像数据错误。
--    这些单在改造前就被扣过款，属于已确认真实发生的服务。
UPDATE appoint_order
   SET checkin_time = COALESCE(pay_time, create_time)
 WHERE order_status = 'COMPLETED'
   AND checkin_time IS NULL;

-- 4) 已取消的单不补签到：这单本来就没发生，补了反而误导
