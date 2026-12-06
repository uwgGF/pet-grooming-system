package com.pet.datastore;

import java.io.*;
import java.sql.*;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 数据库连接与初始化工具类
 *
 * 连接参数按以下优先级读取：
 *   1. JVM 参数   -Ddb.url=... -Ddb.username=... -Ddb.password=...
 *   2. 配置文件   config/db.properties
 *   3. 内置默认值
 *
 * 首次运行会自动创建数据库与数据表，不影响已有数据。
 */
public class JdbcUtils {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/pet_grooming"
            + "?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
            + "&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static String url;
    private static String username;
    private static String password;

    static {
        Properties prop = new Properties();
        File cfg = new File("config/db.properties");
        if (cfg.exists()) {
            try (InputStream in = new FileInputStream(cfg)) {
                prop.load(new InputStreamReader(in, "UTF-8"));
            } catch (IOException e) {
                System.err.println("[数据库] 配置文件读取失败，使用默认参数：" + e.getMessage());
            }
        }
        url = pick(prop, "db.url", DEFAULT_URL);
        username = pick(prop, "db.username", DEFAULT_USER);
        password = pick(prop, "db.password", DEFAULT_PASSWORD);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "未找到 MySQL 驱动，请确认 mysql-connector-j 已加入 classpath", e);
        }
    }

    private static String pick(Properties prop, String key, String def) {
        String sys = System.getProperty(key);
        if (sys != null && !sys.trim().isEmpty()) {
            return sys.trim();
        }
        String val = prop.getProperty(key);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        return def;
    }

    private JdbcUtils() {
    }

    /** 获取一个新连接，调用方负责关闭 */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    public static String getUrl() {
        return url;
    }

    public static String getUsername() {
        return username;
    }

    /**
     * 创建数据库与数据表（幂等，重复执行不会报错也不会清空数据）
     */
    public static void initSchema() throws SQLException {
        createDatabaseIfAbsent();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String ddl : TABLE_DDL) {
                stmt.execute(ddl);
            }
        }
    }

    /** 目标库不存在时先建库，避免首次运行直接报 Unknown database */
    private static void createDatabaseIfAbsent() throws SQLException {
        Matcher m = Pattern.compile("jdbc:mysql://([^/]+)/([^?]+)(\\?.*)?").matcher(url);
        if (!m.find()) {
            return;
        }
        String hostPort = m.group(1);
        String dbName = m.group(2);
        String params = m.group(3) == null ? "" : m.group(3);
        String serverUrl = "jdbc:mysql://" + hostPort + "/" + params;
        try (Connection conn = DriverManager.getConnection(serverUrl, username, password);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName
                    + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
    }

    private static final String[] TABLE_DDL = {
            "CREATE TABLE IF NOT EXISTS users ("
            + "  user_id     INT AUTO_INCREMENT PRIMARY KEY,"
            + "  username    VARCHAR(50)  NOT NULL,"
            + "  password    VARCHAR(64)  NOT NULL,"
            + "  real_name   VARCHAR(50)  NOT NULL,"
            + "  phone       VARCHAR(20)  NOT NULL,"
            + "  role        VARCHAR(20)  NOT NULL COMMENT 'ADMIN/OWNER/TECHNICIAN',"
            + "  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',"
            + "  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "  UNIQUE KEY uk_username (username),"
            + "  KEY idx_role (role)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表'",

            "CREATE TABLE IF NOT EXISTS service_type ("
            + "  type_id     INT AUTO_INCREMENT PRIMARY KEY,"
            + "  type_name   VARCHAR(50)  NOT NULL,"
            + "  description VARCHAR(255) DEFAULT NULL"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='洗护分类表'",

            "CREATE TABLE IF NOT EXISTS service_item ("
            + "  item_id   INT AUTO_INCREMENT PRIMARY KEY,"
            + "  type_id   INT           NOT NULL,"
            + "  item_name VARCHAR(100)  NOT NULL,"
            + "  price     DECIMAL(10,2) NOT NULL,"
            + "  duration  INT           NOT NULL COMMENT '服务时长(分钟)',"
            + "  on_sale   TINYINT(1)    NOT NULL DEFAULT 1,"
            + "  KEY idx_type (type_id),"
            + "  KEY idx_on_sale (on_sale)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='洗护项目表'",

            "CREATE TABLE IF NOT EXISTS technician ("
            + "  tech_id     INT AUTO_INCREMENT PRIMARY KEY,"
            + "  user_id     INT          NOT NULL,"
            + "  skills      VARCHAR(255) DEFAULT NULL,"
            + "  work_status VARCHAR(20)  NOT NULL DEFAULT 'ON_DUTY' COMMENT 'ON_DUTY/OFF_DUTY',"
            + "  UNIQUE KEY uk_user (user_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技师表'",

            "CREATE TABLE IF NOT EXISTS appoint_order ("
            + "  order_id     INT AUTO_INCREMENT PRIMARY KEY,"
            + "  user_id      INT         NOT NULL,"
            + "  tech_id      INT         NOT NULL,"
            + "  item_id      INT         NOT NULL,"
            + "  appoint_date DATE        NOT NULL,"
            + "  time_slot    VARCHAR(20) NOT NULL,"
            + "  order_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'"
            + "               COMMENT 'PENDING/IN_SERVICE/COMPLETED/CANCELLED',"
            + "  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "  KEY idx_user (user_id),"
            + "  KEY idx_tech_date_slot (tech_id, appoint_date, time_slot),"
            + "  KEY idx_status (order_status)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约订单表'",

            "CREATE TABLE IF NOT EXISTS service_log ("
            + "  log_id      INT AUTO_INCREMENT PRIMARY KEY,"
            + "  order_id    INT           NOT NULL,"
            + "  finish_time DATETIME      NOT NULL,"
            + "  total_price DECIMAL(10,2) NOT NULL,"
            + "  KEY idx_order (order_id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务流水表'"
    };
}
