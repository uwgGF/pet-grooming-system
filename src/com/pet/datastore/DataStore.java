package com.pet.datastore;

import com.pet.entity.*;

import java.sql.*;
import java.util.*;

/**
 * 数据访问层（MySQL 实现）
 *
 * 对外暴露六类实体的增删改查与聚合统计方法，service 层只依赖本类的静态方法，
 * 不感知底层存储。主键由数据库 AUTO_INCREMENT 生成，插入后回填到实体对象上。
 *
 * 全部 SQL 使用 PreparedStatement 参数化，避免拼接注入。
 */
public class DataStore {

    // ==================== 内部工具 ====================

    /** 把 ResultSet 当前行映射为 User */
    private static User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("real_name"),
                rs.getString("phone"),
                rs.getString("role"),
                rs.getString("status"));
    }

    private static ServiceType mapServiceType(ResultSet rs) throws SQLException {
        return new ServiceType(
                rs.getInt("type_id"),
                rs.getString("type_name"),
                rs.getString("description"));
    }

    private static ServiceItem mapServiceItem(ResultSet rs) throws SQLException {
        return new ServiceItem(
                rs.getInt("item_id"),
                rs.getInt("type_id"),
                rs.getString("item_name"),
                rs.getDouble("price"),
                rs.getInt("duration"),
                rs.getBoolean("on_sale"));
    }

    private static Technician mapTechnician(ResultSet rs) throws SQLException {
        return new Technician(
                rs.getInt("tech_id"),
                rs.getInt("user_id"),
                rs.getString("skills"),
                rs.getString("work_status"));
    }

    private static AppointOrder mapOrder(ResultSet rs) throws SQLException {
        return new AppointOrder(
                rs.getInt("order_id"),
                rs.getInt("user_id"),
                rs.getInt("tech_id"),
                rs.getInt("item_id"),
                rs.getString("appoint_date"),
                rs.getString("time_slot"),
                rs.getString("order_status"));
    }

    private static ServiceLog mapLog(ResultSet rs) throws SQLException {
        return new ServiceLog(
                rs.getInt("log_id"),
                rs.getInt("order_id"),
                rs.getString("finish_time"),
                rs.getDouble("total_price"));
    }

    /** 统一异常转译，避免把 SQLException 泄漏到业务层 */
    private static RuntimeException dbError(String action, SQLException e) {
        return new RuntimeException("数据库操作失败（" + action + "）：" + e.getMessage(), e);
    }

    // ==================== User ====================

    /** 新增用户，主键由数据库生成并回填到入参对象 */
    public static void addUser(User user) {
        String sql = "INSERT INTO users (username, password, real_name, phone, role, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRealName());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setUserId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增用户", e);
        }
    }

    public static User getUserById(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询用户", e);
        }
    }

    public static User getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按用户名查询用户", e);
        }
    }

    public static List<User> getAllUsers() {
        String sql = "SELECT * FROM users ORDER BY user_id";
        List<User> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        } catch (SQLException e) {
            throw dbError("查询全部用户", e);
        }
        return list;
    }

    public static List<User> getUsersByRole(String role) {
        String sql = "SELECT * FROM users WHERE role = ? ORDER BY user_id";
        List<User> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError("按角色查询用户", e);
        }
        return list;
    }

    public static void updateUser(User user) {
        String sql = "UPDATE users SET username = ?, password = ?, real_name = ?, phone = ?, "
                + "role = ?, status = ? WHERE user_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRealName());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getStatus());
            ps.setInt(7, user.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("更新用户", e);
        }
    }

    public static void deleteUser(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("删除用户", e);
        }
    }

    // ==================== ServiceType ====================

    public static void addServiceType(ServiceType type) {
        String sql = "INSERT INTO service_type (type_name, description) VALUES (?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, type.getTypeName());
            ps.setString(2, type.getTypeDesc());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    type.setTypeId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增洗护分类", e);
        }
    }

    public static ServiceType getServiceTypeById(int typeId) {
        String sql = "SELECT * FROM service_type WHERE type_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, typeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapServiceType(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询洗护分类", e);
        }
    }

    public static List<ServiceType> getAllServiceTypes() {
        String sql = "SELECT * FROM service_type ORDER BY type_id";
        List<ServiceType> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapServiceType(rs));
            }
        } catch (SQLException e) {
            throw dbError("查询全部洗护分类", e);
        }
        return list;
    }

    public static void updateServiceType(ServiceType type) {
        String sql = "UPDATE service_type SET type_name = ?, description = ? WHERE type_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.getTypeName());
            ps.setString(2, type.getTypeDesc());
            ps.setInt(3, type.getTypeId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("更新洗护分类", e);
        }
    }

    public static void deleteServiceType(int typeId) {
        String sql = "DELETE FROM service_type WHERE type_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, typeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("删除洗护分类", e);
        }
    }

    // ==================== ServiceItem ====================

    public static void addServiceItem(ServiceItem item) {
        String sql = "INSERT INTO service_item (type_id, item_name, price, duration, on_sale) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getTypeId());
            ps.setString(2, item.getItemName());
            ps.setDouble(3, item.getPrice());
            ps.setInt(4, item.getServiceTime());
            ps.setBoolean(5, item.isOnSale());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setItemId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增洗护项目", e);
        }
    }

    public static ServiceItem getServiceItemById(int itemId) {
        String sql = "SELECT * FROM service_item WHERE item_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapServiceItem(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询洗护项目", e);
        }
    }

    public static List<ServiceItem> getAllServiceItems() {
        String sql = "SELECT * FROM service_item ORDER BY item_id";
        return queryItems(sql, null);
    }

    public static List<ServiceItem> getServiceItemsByTypeId(int typeId) {
        String sql = "SELECT * FROM service_item WHERE type_id = ? ORDER BY item_id";
        return queryItems(sql, typeId);
    }

    public static List<ServiceItem> getOnSaleItems() {
        String sql = "SELECT * FROM service_item WHERE on_sale = 1 ORDER BY item_id";
        return queryItems(sql, null);
    }

    public static List<ServiceItem> getOnSaleItemsByTypeId(int typeId) {
        String sql = "SELECT * FROM service_item WHERE type_id = ? AND on_sale = 1 ORDER BY item_id";
        return queryItems(sql, typeId);
    }

    /** 项目查询的公共实现，typeId 为 null 表示不按分类过滤 */
    private static List<ServiceItem> queryItems(String sql, Integer typeId) {
        List<ServiceItem> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (typeId != null) {
                ps.setInt(1, typeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapServiceItem(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError("查询洗护项目", e);
        }
        return list;
    }

    public static void updateServiceItem(ServiceItem item) {
        String sql = "UPDATE service_item SET type_id = ?, item_name = ?, price = ?, "
                + "duration = ?, on_sale = ? WHERE item_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, item.getTypeId());
            ps.setString(2, item.getItemName());
            ps.setDouble(3, item.getPrice());
            ps.setInt(4, item.getServiceTime());
            ps.setBoolean(5, item.isOnSale());
            ps.setInt(6, item.getItemId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("更新洗护项目", e);
        }
    }

    public static void deleteServiceItem(int itemId) {
        String sql = "DELETE FROM service_item WHERE item_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("删除洗护项目", e);
        }
    }

    // ==================== Technician ====================

    public static void addTechnician(Technician technician) {
        String sql = "INSERT INTO technician (user_id, skills, work_status) VALUES (?, ?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, technician.getUserId());
            ps.setString(2, technician.getGoodAt());
            ps.setString(3, technician.getWorkStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    technician.setTechId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增技师", e);
        }
    }

    public static Technician getTechnicianById(int techId) {
        String sql = "SELECT * FROM technician WHERE tech_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, techId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapTechnician(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询技师", e);
        }
    }

    public static Technician getTechnicianByUserId(int userId) {
        String sql = "SELECT * FROM technician WHERE user_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapTechnician(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按用户查询技师", e);
        }
    }

    public static List<Technician> getAllTechnicians() {
        String sql = "SELECT * FROM technician ORDER BY tech_id";
        return queryTechnicians(sql, null);
    }

    public static List<Technician> getOnDutyTechnicians() {
        String sql = "SELECT * FROM technician WHERE work_status = 'ON_DUTY' ORDER BY tech_id";
        return queryTechnicians(sql, null);
    }

    private static List<Technician> queryTechnicians(String sql, String status) {
        List<Technician> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (status != null) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTechnician(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError("查询技师", e);
        }
        return list;
    }

    public static void updateTechnician(Technician technician) {
        String sql = "UPDATE technician SET user_id = ?, skills = ?, work_status = ? "
                + "WHERE tech_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, technician.getUserId());
            ps.setString(2, technician.getGoodAt());
            ps.setString(3, technician.getWorkStatus());
            ps.setInt(4, technician.getTechId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("更新技师", e);
        }
    }

    public static void deleteTechnician(int techId) {
        String sql = "DELETE FROM technician WHERE tech_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, techId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("删除技师", e);
        }
    }

    // ==================== AppointOrder ====================

    public static void addAppointOrder(AppointOrder order) {
        String sql = "INSERT INTO appoint_order (user_id, tech_id, item_id, appoint_date, "
                + "time_slot, order_status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, order.getUserId());
            ps.setInt(2, order.getTechId());
            ps.setInt(3, order.getItemId());
            ps.setString(4, order.getAppointDate());
            ps.setString(5, order.getTimeSlot());
            ps.setString(6, order.getOrderStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    order.setOrderId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增预约订单", e);
        }
    }

    public static AppointOrder getAppointOrderById(int orderId) {
        String sql = "SELECT * FROM appoint_order WHERE order_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapOrder(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询订单", e);
        }
    }

    public static List<AppointOrder> getAllAppointOrders() {
        return queryOrders("SELECT * FROM appoint_order ORDER BY order_id DESC");
    }

    public static List<AppointOrder> getOrdersByUserId(int userId) {
        String sql = "SELECT * FROM appoint_order WHERE user_id = ? ORDER BY order_id DESC";
        return queryOrders(sql, userId, null);
    }

    public static List<AppointOrder> getOrdersByTechId(int techId) {
        String sql = "SELECT * FROM appoint_order WHERE tech_id = ? ORDER BY order_id DESC";
        return queryOrders(sql, techId, null);
    }

    public static List<AppointOrder> getOrdersByStatus(String status) {
        String sql = "SELECT * FROM appoint_order WHERE order_status = ? ORDER BY order_id DESC";
        return queryOrders(sql, null, status);
    }

    public static List<AppointOrder> getOrdersByUserIdAndStatus(int userId, String status) {
        String sql = "SELECT * FROM appoint_order WHERE user_id = ? AND order_status = ? "
                + "ORDER BY order_id DESC";
        return queryOrders(sql, userId, status);
    }

    public static List<AppointOrder> getOrdersByTechIdAndStatus(int techId, String status) {
        String sql = "SELECT * FROM appoint_order WHERE tech_id = ? AND order_status = ? "
                + "ORDER BY order_id DESC";
        return queryOrders(sql, techId, status);
    }

    /** 订单查询的公共实现，两个条件均为 null 时等价于全表查询 */
    private static List<AppointOrder> queryOrders(String sql) {
        return queryOrders(sql, null, null);
    }

    private static List<AppointOrder> queryOrders(String sql, Integer idValue, String status) {
        List<AppointOrder> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (idValue != null) {
                ps.setInt(idx++, idValue);
            }
            if (status != null) {
                ps.setString(idx++, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapOrder(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError("查询预约订单", e);
        }
        return list;
    }

    /**
     * 检查同一技师同一日期时段是否已有预约（排除已取消订单）
     * 命中 idx_tech_date_slot 复合索引，避免全表扫描
     */
    public static boolean hasTimeConflict(int techId, String appointDate, String timeSlot) {
        String sql = "SELECT 1 FROM appoint_order "
                + "WHERE tech_id = ? AND appoint_date = ? AND time_slot = ? "
                + "AND order_status <> 'CANCELLED' LIMIT 1";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, techId);
            ps.setString(2, appointDate);
            ps.setString(3, timeSlot);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw dbError("检查时段冲突", e);
        }
    }

    public static void updateAppointOrder(AppointOrder order) {
        String sql = "UPDATE appoint_order SET user_id = ?, tech_id = ?, item_id = ?, "
                + "appoint_date = ?, time_slot = ?, order_status = ? WHERE order_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, order.getUserId());
            ps.setInt(2, order.getTechId());
            ps.setInt(3, order.getItemId());
            ps.setString(4, order.getAppointDate());
            ps.setString(5, order.getTimeSlot());
            ps.setString(6, order.getOrderStatus());
            ps.setInt(7, order.getOrderId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("更新订单", e);
        }
    }

    public static void deleteAppointOrder(int orderId) {
        String sql = "DELETE FROM appoint_order WHERE order_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError("删除订单", e);
        }
    }

    // ==================== ServiceLog ====================

    public static void addServiceLog(ServiceLog log) {
        String sql = "INSERT INTO service_log (order_id, finish_time, total_price) VALUES (?, ?, ?)";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, log.getOrderId());
            ps.setString(2, log.getFinishTime());
            ps.setDouble(3, log.getTotalPrice());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    log.setLogId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw dbError("新增服务流水", e);
        }
    }

    public static ServiceLog getServiceLogById(int logId) {
        String sql = "SELECT * FROM service_log WHERE log_id = ?";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, logId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapLog(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError("按主键查询服务流水", e);
        }
    }

    public static List<ServiceLog> getAllServiceLogs() {
        String sql = "SELECT * FROM service_log ORDER BY log_id DESC";
        return queryLogs(sql, null);
    }

    public static List<ServiceLog> getLogsByOrderId(int orderId) {
        String sql = "SELECT * FROM service_log WHERE order_id = ? ORDER BY log_id DESC";
        return queryLogs(sql, orderId);
    }

    private static List<ServiceLog> queryLogs(String sql, Integer orderId) {
        List<ServiceLog> list = new ArrayList<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (orderId != null) {
                ps.setInt(1, orderId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLog(rs));
                }
            }
        } catch (SQLException e) {
            throw dbError("查询服务流水", e);
        }
        return list;
    }

    // ==================== 聚合统计（交由数据库计算） ====================

    private static int countOrders(String sql) {
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw dbError("订单计数", e);
        }
    }

    public static int countTotalOrders() {
        return countOrders("SELECT COUNT(*) FROM appoint_order");
    }

    public static int countCompletedOrders() {
        return countOrders("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'COMPLETED'");
    }

    public static int countCancelledOrders() {
        return countOrders("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'CANCELLED'");
    }

    public static int countInServiceOrders() {
        return countOrders("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'IN_SERVICE'");
    }

    public static int countPendingOrders() {
        return countOrders("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'PENDING'");
    }

    /** 各洗护项目预约热度（GROUP BY 项目） */
    public static Map<Integer, Integer> getItemPopularity() {
        String sql = "SELECT item_id, COUNT(*) AS cnt FROM appoint_order "
                + "WHERE order_status <> 'CANCELLED' GROUP BY item_id ORDER BY cnt DESC";
        Map<Integer, Integer> map = new LinkedHashMap<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt("item_id"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw dbError("统计项目热度", e);
        }
        return map;
    }

    /** 技师服务单量（仅统计已完成订单） */
    public static Map<Integer, Integer> getTechMonthlyStats() {
        String sql = "SELECT tech_id, COUNT(*) AS cnt FROM appoint_order "
                + "WHERE order_status = 'COMPLETED' "
                + "  AND DATE_FORMAT(create_time, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m') "
                + "GROUP BY tech_id ORDER BY cnt DESC";
        Map<Integer, Integer> map = new LinkedHashMap<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt("tech_id"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw dbError("统计技师单量", e);
        }
        return map;
    }

    /** 总营收（服务流水金额合计） */
    public static double getTotalRevenue() {
        String sql = "SELECT COALESCE(SUM(total_price), 0) FROM service_log";
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            throw dbError("统计总营收", e);
        }
    }

    /** 按洗护分类统计营收，四表关联后分组求和 */
    public static Map<String, Double> getRevenueByType() {
        String sql = "SELECT t.type_name AS type_name, COALESCE(SUM(l.total_price), 0) AS revenue "
                + "FROM service_log l "
                + "JOIN appoint_order o ON o.order_id = l.order_id "
                + "JOIN service_item i  ON i.item_id = o.item_id "
                + "JOIN service_type t  ON t.type_id = i.type_id "
                + "GROUP BY t.type_name ORDER BY revenue DESC";
        Map<String, Double> map = new LinkedHashMap<>();
        try (Connection conn = JdbcUtils.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("type_name"), rs.getDouble("revenue"));
            }
        } catch (SQLException e) {
            throw dbError("按分类统计营收", e);
        }
        return map;
    }

    // ==================== 初始化 ====================

    /**
     * 初始化数据库：建库建表（幂等），并在数据为空时写入演示数据。
     * 已有数据不会被覆盖，可放心重复启动。
     */
    public static void initDatabase() {
        try {
            JdbcUtils.initSchema();
            System.out.println("  数据库已就绪：" + JdbcUtils.getUrl());
        } catch (SQLException e) {
            throw new RuntimeException("数据库初始化失败，请检查 config/db.properties 中的"
                    + "地址、用户名与密码：" + e.getMessage(), e);
        }
        if (countTotalOrders() == 0 && getAllUsers().isEmpty()) {
            seedData();
        }
    }

    private static void seedData() {
        System.out.println("  检测到空库，正在写入演示数据...");

        User admin = new User(0, "admin", "admin123", "管理员", "13800000000", "ADMIN", "ACTIVE");
        addUser(admin);
        User owner1 = new User(0, "user1", "123456", "张三", "13800000001", "OWNER", "ACTIVE");
        User owner2 = new User(0, "user2", "123456", "李四", "13800000002", "OWNER", "ACTIVE");
        addUser(owner1);
        addUser(owner2);
        User techUser1 = new User(0, "tech1", "123456", "王师傅", "13800000003", "TECHNICIAN", "ACTIVE");
        User techUser2 = new User(0, "tech2", "123456", "李师傅", "13800000004", "TECHNICIAN", "ACTIVE");
        addUser(techUser1);
        addUser(techUser2);
        System.out.println("  已写入 " + getAllUsers().size() + " 个用户");

        ServiceType t1 = new ServiceType(0, "基础洗护", "日常清洁护理");
        ServiceType t2 = new ServiceType(0, "美容造型", "专业造型设计");
        ServiceType t3 = new ServiceType(0, "特殊护理", "药浴、SPA等特殊服务");
        addServiceType(t1);
        addServiceType(t2);
        addServiceType(t3);
        System.out.println("  已写入 " + getAllServiceTypes().size() + " 个洗护分类");

        addServiceItem(new ServiceItem(0, t1.getTypeId(), "普通洗澡", 50.0, 60, true));
        addServiceItem(new ServiceItem(0, t1.getTypeId(), "精洗护理", 80.0, 90, true));
        addServiceItem(new ServiceItem(0, t1.getTypeId(), "牙齿清洁", 70.0, 45, true));
        addServiceItem(new ServiceItem(0, t1.getTypeId(), "耳朵清洁", 40.0, 30, true));
        addServiceItem(new ServiceItem(0, t1.getTypeId(), "指甲修剪", 30.0, 20, true));
        addServiceItem(new ServiceItem(0, t2.getTypeId(), "标准造型", 120.0, 120, true));
        addServiceItem(new ServiceItem(0, t2.getTypeId(), "创意造型", 200.0, 150, true));
        addServiceItem(new ServiceItem(0, t2.getTypeId(), "毛发护理", 160.0, 100, true));
        addServiceItem(new ServiceItem(0, t2.getTypeId(), "精油按摩", 180.0, 90, true));
        addServiceItem(new ServiceItem(0, t3.getTypeId(), "药浴护理", 150.0, 90, true));
        addServiceItem(new ServiceItem(0, t3.getTypeId(), "SPA套餐", 280.0, 120, false));
        addServiceItem(new ServiceItem(0, t3.getTypeId(), "皮肤调理", 180.0, 80, true));
        addServiceItem(new ServiceItem(0, t3.getTypeId(), "负离子吹护", 120.0, 60, true));
        System.out.println("  已写入 " + getAllServiceItems().size() + " 个洗护项目");

        addTechnician(new Technician(0, techUser1.getUserId(),
                "普通洗澡,精洗护理,标准造型", "ON_DUTY"));
        addTechnician(new Technician(0, techUser2.getUserId(),
                "普通洗澡,药浴护理,创意造型", "ON_DUTY"));
        System.out.println("  已写入 " + getAllTechnicians().size() + " 名技师");

        System.out.println("  演示数据写入完成");
    }
}
