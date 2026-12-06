-- =============================================================
--  迁移脚本：新增图形验证码表（登录 / 注册前置校验）
--
--  背景
--    登录接口原先只校验账号密码，没有任何防机器人的机制。
--    脚本刷密码、批量注册都能直接跑通，且验证码需要「一次性 + 过期」，
--    所以单独建表，用 DELETE 的受影响行数做原子消费。
--
--  说明
--    新库由 schema.sql 直接建出该表，无需执行本脚本；
--    已有库执行一次即可，脚本可重复执行（IF NOT EXISTS）。
-- =============================================================

USE pet_grooming;

CREATE TABLE IF NOT EXISTS captcha (
  captcha_id  CHAR(36)  NOT NULL PRIMARY KEY COMMENT '验证码标识，随图片一起返回给前端',
  code        CHAR(4)   NOT NULL COMMENT '4 位答案，校验时不区分大小写',
  expire_at   DATETIME  NOT NULL COMMENT '过期时间，默认 2 分钟',
  attempts    TINYINT   NOT NULL DEFAULT 0 COMMENT '已输错次数，达到上限即作废',
  create_time DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_captcha_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图形验证码表';

-- 确认已建好
SHOW TABLES LIKE 'captcha';
