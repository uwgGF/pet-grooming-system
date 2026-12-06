-- =============================================================
--  线上宠物洗护预约服务系统 —— 数据库结构
--  MySQL 8.0 / utf8mb4
--
--  说明：程序首次启动会自动执行等价的建表语句（见 JdbcUtils.TABLE_DDL），
--        本文件用于在 Navicat / DataGrip 等工具中手动建库，或供阅读审查。
--        两者结构保持一致，重复执行不会破坏已有数据。
-- =============================================================

CREATE DATABASE IF NOT EXISTS `pet_grooming`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `pet_grooming`;

-- -------------------------------------------------------------
-- 用户表：三类角色共用一张表，靠 role 区分
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  user_id     INT AUTO_INCREMENT PRIMARY KEY,
  username    VARCHAR(50)  NOT NULL,
  password    VARCHAR(64)  NOT NULL,
  real_name   VARCHAR(50)  NOT NULL,
  phone       VARCHAR(20)  NOT NULL,
  role        VARCHAR(20)  NOT NULL COMMENT 'ADMIN/OWNER/TECHNICIAN',
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username),
  KEY idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -------------------------------------------------------------
-- 洗护分类表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS service_type (
  type_id     INT AUTO_INCREMENT PRIMARY KEY,
  type_name   VARCHAR(50)  NOT NULL,
  description VARCHAR(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='洗护分类表';

-- -------------------------------------------------------------
-- 洗护项目表：on_sale 控制是否上架
-- -------------------------------------------------------------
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

-- -------------------------------------------------------------
-- 技师表：与用户表一对一（user_id 唯一）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS technician (
  tech_id     INT AUTO_INCREMENT PRIMARY KEY,
  user_id     INT          NOT NULL,
  skills      VARCHAR(255) DEFAULT NULL,
  work_status VARCHAR(20)  NOT NULL DEFAULT 'ON_DUTY' COMMENT 'ON_DUTY/OFF_DUTY',
  UNIQUE KEY uk_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技师表';

-- -------------------------------------------------------------
-- 预约订单表
-- idx_tech_date_slot 为时段冲突检测的复合索引（下单前的重复预约校验走这条索引）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS appoint_order (
  order_id     INT AUTO_INCREMENT PRIMARY KEY,
  user_id      INT         NOT NULL,
  tech_id      INT         NOT NULL,
  item_id      INT         NOT NULL,
  appoint_date DATE        NOT NULL,
  time_slot    VARCHAR(20) NOT NULL,
  order_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
               COMMENT 'PENDING/IN_SERVICE/COMPLETED/CANCELLED',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_user (user_id),
  KEY idx_tech_date_slot (tech_id, appoint_date, time_slot),
  KEY idx_status (order_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约订单表';

-- -------------------------------------------------------------
-- 服务流水表：订单完成时写入，供营收统计聚合
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS service_log (
  log_id      INT AUTO_INCREMENT PRIMARY KEY,
  order_id    INT           NOT NULL,
  finish_time DATETIME      NOT NULL,
  total_price DECIMAL(10,2) NOT NULL,
  KEY idx_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务流水表';

-- =============================================================
-- 演示数据由程序首次启动时自动写入（仅当用户表为空）。
-- 若需手动初始化，可先启动一次程序，或参照 DataStore.seedData() 插入。
-- =============================================================
