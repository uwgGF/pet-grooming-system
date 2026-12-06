-- =============================================================
--  线上宠物洗护预约服务系统 —— 建表脚本
--  Spring Boot 启动时通过 spring.sql.init.schema-locations 自动执行
--  全部使用 IF NOT EXISTS，幂等：重复启动不会报错也不会清空数据
-- =============================================================

CREATE TABLE IF NOT EXISTS users (
  user_id     INT AUTO_INCREMENT PRIMARY KEY,
  username    VARCHAR(50)  NOT NULL,
  password    VARCHAR(64)  NOT NULL,
  real_name   VARCHAR(50)  NOT NULL,
  phone       VARCHAR(20)  NOT NULL,
  role        VARCHAR(20)  NOT NULL COMMENT 'ADMIN/OWNER/TECHNICIAN',
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
              COMMENT 'PENDING 待审核/ACTIVE 正常/DISABLED 已禁用/REJECTED 审核未通过',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username),
  KEY idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS service_type (
  type_id     INT AUTO_INCREMENT PRIMARY KEY,
  type_name   VARCHAR(50)  NOT NULL,
  description VARCHAR(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='洗护分类表';

CREATE TABLE IF NOT EXISTS service_item (
  item_id   INT AUTO_INCREMENT PRIMARY KEY,
  type_id   INT           NOT NULL,
  item_name VARCHAR(100)  NOT NULL,
  price     DECIMAL(10,2) NOT NULL,
  duration  INT           NOT NULL COMMENT '服务时长(分钟)',
  on_sale   TINYINT(1)    NOT NULL DEFAULT 1,
  KEY idx_type (type_id),
  KEY idx_on_sale (on_sale)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='洗护项目表';

CREATE TABLE IF NOT EXISTS technician (
  tech_id     INT AUTO_INCREMENT PRIMARY KEY,
  user_id     INT          NOT NULL,
  skills      VARCHAR(255) DEFAULT NULL,
  work_status VARCHAR(20)  NOT NULL DEFAULT 'ON_DUTY' COMMENT 'ON_DUTY/OFF_DUTY',
  UNIQUE KEY uk_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技师表';

CREATE TABLE IF NOT EXISTS appoint_order (
  order_id     INT AUTO_INCREMENT PRIMARY KEY,
  user_id      INT         NOT NULL,
  tech_id      INT         NOT NULL,
  item_id      INT         NOT NULL,
  appoint_date DATE        NOT NULL,
  time_slot    VARCHAR(20) NOT NULL,
  order_status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED'
               COMMENT 'PENDING(历史)/CONFIRMED/IN_SERVICE/COMPLETED/CANCELLED/NO_SHOW(爽约未到店)',
  -- 支付状态与订单状态分离：订单「完成」是服务事实，「已支付」是资金事实，
  -- 真实系统里两者可能不同步（支付异步回调、退款），所以单独存而不复用订单状态。
  payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID'
               COMMENT 'UNPAID/PAID/REFUNDED',
  pay_amount   DECIMAL(10,2) DEFAULT NULL COMMENT '实付金额，冻结下单时的项目价',
  pay_method   VARCHAR(20)  DEFAULT NULL COMMENT 'MOCK 为模拟支付，接入真实渠道后写 WECHAT/ALIPAY',
  pay_time     DATETIME     DEFAULT NULL COMMENT '支付成功时间',
  -- 到店签到时间：技师点「顾客已到店，开始服务」时写入。
  -- 它是「到点自动完工扣款」与「判爽约不扣款」的分水岭——没有任何人确认顾客到场，
  -- 系统就不该仅凭预约时段扣钱。为 NULL 表示至结束时间都没人确认到场。
  checkin_time DATETIME     DEFAULT NULL COMMENT '顾客到店签到时间，NULL 表示未签到（将判爽约）',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- 有效占位标识：CONFIRMED / IN_SERVICE / PENDING 参与唯一性，已完成、已取消、已爽约为 NULL（NULL 不冲突）
  -- 爽约不占位是有意的：顾客没来，这个时段应该能被别人重新预约。
  -- 作用：并发下单时靠数据库拦住「同一技师同一时段两张有效单」，
  --       Java 端的先查后插存在竞态窗口，单靠它挡不住。
  active_slot  VARCHAR(64) GENERATED ALWAYS AS (
                 CASE WHEN order_status IN ('PENDING','CONFIRMED','IN_SERVICE')
                   THEN CONCAT(tech_id, '|', appoint_date, '|', time_slot) END
               ) STORED COMMENT '有效时段占位，用于唯一约束',
  KEY idx_user (user_id),
  KEY idx_tech_date_slot (tech_id, appoint_date, time_slot),
  KEY idx_status (order_status),
  KEY idx_pay_status (payment_status),
  UNIQUE KEY uk_active_slot (active_slot)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约订单表';

CREATE TABLE IF NOT EXISTS service_log (
  log_id      INT AUTO_INCREMENT PRIMARY KEY,
  order_id    INT           NOT NULL,
  finish_time DATETIME      NOT NULL,
  total_price DECIMAL(10,2) NOT NULL,
  KEY idx_order (order_id),
  -- 一张订单只能入账一次：自动结算与后台手动完成可能同时触发，
  -- 靠唯一索引兜住，避免营收被重复计算。
  UNIQUE KEY uk_log_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务流水表';

-- 支付记录：模拟支付与真实渠道共用一张表，接入真实支付时只需换掉扣款实现
CREATE TABLE IF NOT EXISTS payment (
  pay_id      INT AUTO_INCREMENT PRIMARY KEY,
  order_id    INT           NOT NULL,
  amount      DECIMAL(10,2) NOT NULL,
  method      VARCHAR(20)   NOT NULL DEFAULT 'MOCK' COMMENT 'MOCK/WECHAT/ALIPAY',
  status      VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS/FAILED/REFUNDED',
  trade_no    VARCHAR(64)   NOT NULL COMMENT '交易号，真实渠道返回的流水号',
  pay_time    DATETIME      NOT NULL,
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pay_order (order_id),
  KEY idx_pay_time (pay_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- 图形验证码：登录 / 注册前置校验
--   存库而非放内存，有两个原因：
--     1) 一次性消费可以靠 DELETE 的受影响行数原子判定，多实例部署也一致；
--     2) 过期时间由数据库时钟统一判断，不受各节点机器时间影响。
CREATE TABLE IF NOT EXISTS captcha (
  captcha_id CHAR(36)  NOT NULL PRIMARY KEY COMMENT '验证码标识，随图片一起返回给前端',
  code       CHAR(4)   NOT NULL COMMENT '4 位答案，校验时不区分大小写',
  expire_at  DATETIME  NOT NULL COMMENT '过期时间，默认 2 分钟',
  attempts   TINYINT   NOT NULL DEFAULT 0 COMMENT '已输错次数，达到上限即作废',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_captcha_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图形验证码表';

-- 登录会话：登录成功后下发 token，之后所有请求靠它证明身份
--   为什么不直接把 userId 放前端：userId 是自增小整数，猜一个就能冒充别人。
--   token 是 48 位随机串，且服务端可随时吊销（登出 / 改密 / 管理员禁用）。
CREATE TABLE IF NOT EXISTS session_token (
  token       CHAR(48)    NOT NULL PRIMARY KEY COMMENT '会话凭证，随登录返回',
  user_id     INT         NOT NULL COMMENT '归属用户',
  expire_at   DATETIME    NOT NULL COMMENT '过期时间，默认 2 小时，剩余不足 30 分钟自动续期',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_token_user (user_id),
  KEY idx_token_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录会话表';
