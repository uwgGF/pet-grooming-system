-- =============================================================
--  v5：自动派单 + 到点自动完成 + 模拟支付
--
--  为什么需要这次迁移：
--    1) 新流程下单即「已接单」，新增 CONFIRMED 状态；
--       原来的 active_slot 只覆盖 PENDING/IN_SERVICE，
--       若不把 CONFIRMED 纳入，同一技师同一时段可同时存在两张「已接单」的单。
--    2) 订单要记录支付结果，新增 payment_status / pay_amount / pay_method / pay_time。
--    3) 支付独立成表，模拟与真实渠道共用；order_id 唯一，重复结算被数据库挡住。
--    4) service_log 的 order_id 加唯一索引，避免自动结算与手动完成同时写两笔流水。
--
--  执行方式（在项目根目录）：
--    mysql -u pet_app -p pet_grooming < sql/migration-v5-auto-dispatch.sql
--  脚本整体幂等失败点较多（DDL 不能 IF NOT EXISTS 加列），
--  已按「先查后改」的写法给出，重复执行会因列已存在而报错，属正常现象。
-- =============================================================

-- ---------- 1. appoint_order：支付字段 ----------
ALTER TABLE appoint_order
  ADD COLUMN payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID/PAID/REFUNDED' AFTER order_status,
  ADD COLUMN pay_amount DECIMAL(10,2) DEFAULT NULL COMMENT '实付金额' AFTER payment_status,
  ADD COLUMN pay_method VARCHAR(20) DEFAULT NULL COMMENT 'MOCK/WECHAT/ALIPAY' AFTER pay_amount,
  ADD COLUMN pay_time DATETIME DEFAULT NULL COMMENT '支付成功时间' AFTER pay_method,
  ADD KEY idx_pay_status (payment_status);

-- ---------- 2. appoint_order.active_slot：纳入 CONFIRMED ----------
-- 生成列无法直接修改表达式，只能删了重建；唯一索引必须一并重建
ALTER TABLE appoint_order DROP INDEX uk_active_slot;
ALTER TABLE appoint_order DROP COLUMN active_slot;
ALTER TABLE appoint_order
  ADD COLUMN active_slot VARCHAR(64) GENERATED ALWAYS AS (
        CASE WHEN order_status IN ('PENDING','CONFIRMED','IN_SERVICE')
          THEN CONCAT(tech_id, '|', appoint_date, '|', time_slot) END
      ) STORED COMMENT '有效时段占位，用于唯一约束';
ALTER TABLE appoint_order ADD UNIQUE KEY uk_active_slot (active_slot);

-- ---------- 3. payment：支付记录 ----------
CREATE TABLE IF NOT EXISTS payment (
  pay_id      INT AUTO_INCREMENT PRIMARY KEY,
  order_id    INT           NOT NULL,
  amount      DECIMAL(10,2) NOT NULL,
  method      VARCHAR(20)   NOT NULL DEFAULT 'MOCK' COMMENT 'MOCK/WECHAT/ALIPAY',
  status      VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS/FAILED/REFUNDED',
  trade_no    VARCHAR(64)   NOT NULL COMMENT '交易号',
  pay_time    DATETIME      NOT NULL,
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pay_order (order_id),
  KEY idx_pay_time (pay_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- ---------- 4. service_log：一单一笔流水 ----------
ALTER TABLE service_log ADD UNIQUE KEY uk_log_order (order_id);

-- ---------- 5. 历史数据回填 ----------
-- 已完成的单默认视为已支付（它们本来就有流水），金额取流水金额，时间取完工时间
UPDATE appoint_order o
  JOIN service_log l ON l.order_id = o.order_id
   SET o.payment_status = 'PAID',
       o.pay_amount     = l.total_price,
       o.pay_time       = l.finish_time,
       o.pay_method     = 'MOCK'
 WHERE o.order_status = 'COMPLETED'
   AND o.payment_status = 'UNPAID';

INSERT IGNORE INTO payment (order_id, amount, method, status, trade_no, pay_time)
SELECT o.order_id, l.total_price, 'MOCK', 'SUCCESS',
       CONCAT('MOCK-LEGACY-', o.order_id), l.finish_time
  FROM appoint_order o
  JOIN service_log l ON l.order_id = o.order_id;

-- 已完成但缺流水的历史单补一笔，保证营收统计不漏单
INSERT IGNORE INTO service_log (order_id, finish_time, total_price)
SELECT o.order_id, COALESCE(o.pay_time, o.create_time), i.price
  FROM appoint_order o
  JOIN service_item i ON i.item_id = o.item_id
 WHERE o.order_status = 'COMPLETED'
   AND NOT EXISTS (SELECT 1 FROM service_log l WHERE l.order_id = o.order_id);
