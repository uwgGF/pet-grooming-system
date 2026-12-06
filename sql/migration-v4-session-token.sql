-- ============================================================
-- v4 迁移：登录会话表（token 鉴权）
-- 适用对象：已经跑过 v1 / v2 / v3 的库
-- 反复执行安全：CREATE TABLE IF NOT EXISTS
-- ============================================================

USE pet_grooming;

CREATE TABLE IF NOT EXISTS session_token (
  token       CHAR(48)    NOT NULL PRIMARY KEY COMMENT '会话凭证，随登录返回',
  user_id     INT         NOT NULL COMMENT '归属用户',
  expire_at   DATETIME    NOT NULL COMMENT '过期时间，默认 2 小时，剩余不足 30 分钟自动续期',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_token_user (user_id),
  KEY idx_token_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录会话表';

-- 顺带清掉可能残留的过期会话（可重复执行）
DELETE FROM session_token WHERE expire_at < NOW();
