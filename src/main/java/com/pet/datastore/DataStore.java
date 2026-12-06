package com.pet.datastore;

import com.pet.entity.AppointOrder;
import com.pet.entity.Payment;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceLog;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据访问层
 *
 * 由 Spring 注入 JdbcTemplate，连接来自 HikariCP 连接池，方法内不再手动开闭 Connection。
 * 六个实体各自的 RowMapper 是静态常量，查询语句与列映射集中在此，service 层不感知 SQL。
 * 插入语句统一走 insert() 助手，通过 KeyHolder 回填 AUTO_INCREMENT 主键。
 */
@Repository
public class DataStore {

    private final JdbcTemplate jdbc;

    public DataStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ==================== 行映射 ====================

    private static final RowMapper<User> USER_MAPPER = (rs, i) -> new User(
            rs.getInt("user_id"),
            rs.getString("username"),
            rs.getString("password"),
            rs.getString("real_name"),
            rs.getString("phone"),
            rs.getString("role"),
            rs.getString("status"));

    private static final RowMapper<ServiceType> TYPE_MAPPER = (rs, i) -> new ServiceType(
            rs.getInt("type_id"),
            rs.getString("type_name"),
            rs.getString("description"));

    private static final RowMapper<ServiceItem> ITEM_MAPPER = (rs, i) -> new ServiceItem(
            rs.getInt("item_id"),
            rs.getInt("type_id"),
            rs.getString("item_name"),
            rs.getDouble("price"),
            rs.getInt("duration"),
            rs.getBoolean("on_sale"));

    private static final RowMapper<Technician> TECH_MAPPER = (rs, i) -> new Technician(
            rs.getInt("tech_id"),
            rs.getInt("user_id"),
            rs.getString("skills"),
            rs.getString("work_status"));

    private static final RowMapper<AppointOrder> ORDER_MAPPER = (rs, i) -> new AppointOrder(
            rs.getInt("order_id"),
            rs.getInt("user_id"),
            rs.getInt("tech_id"),
            rs.getInt("item_id"),
            rs.getString("appoint_date"),
            rs.getString("time_slot"),
            rs.getString("order_status"),
            rs.getString("payment_status"),
            // 未支付的单 pay_amount 为 NULL，getDouble 会返回 0，用包装类型区分「0 元」与「没付过」
            rs.getObject("pay_amount") == null ? null : rs.getDouble("pay_amount"),
            rs.getString("pay_method"),
            rs.getString("pay_time"),
            rs.getString("checkin_time"));

    private static final RowMapper<ServiceLog> LOG_MAPPER = (rs, i) -> new ServiceLog(
            rs.getInt("log_id"),
            rs.getInt("order_id"),
            rs.getString("finish_time"),
            rs.getDouble("total_price"));

    private static final RowMapper<Payment> PAYMENT_MAPPER = (rs, i) -> new Payment(
            rs.getInt("pay_id"),
            rs.getInt("order_id"),
            rs.getDouble("amount"),
            rs.getString("method"),
            rs.getString("status"),
            rs.getString("trade_no"),
            rs.getString("pay_time"));

    // ==================== 内部助手 ====================

    /** 执行插入并返回自增主键 */
    private int insert(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? 0 : key.intValue();
    }

    private <T> T one(String sql, RowMapper<T> mapper, Object... args) {
        List<T> list = jdbc.query(sql, mapper, args);
        return list.isEmpty() ? null : list.get(0);
    }

    // ==================== User ====================

    public void addUser(User user) {
        int id = insert("INSERT INTO users (username, password, real_name, phone, role, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                user.getUsername(), user.getPassword(), user.getRealName(),
                user.getPhone(), user.getRole(), user.getStatus());
        user.setUserId(id);
    }

    public User getUserById(int userId) {
        return one("SELECT * FROM users WHERE user_id = ?", USER_MAPPER, userId);
    }

    public User getUserByUsername(String username) {
        return one("SELECT * FROM users WHERE username = ?", USER_MAPPER, username);
    }

    public List<User> getAllUsers() {
        return jdbc.query("SELECT * FROM users ORDER BY user_id", USER_MAPPER);
    }

    public List<User> getUsersByRole(String role) {
        return jdbc.query("SELECT * FROM users WHERE role = ? ORDER BY user_id", USER_MAPPER, role);
    }

    public void updateUser(User user) {
        jdbc.update("UPDATE users SET username = ?, password = ?, real_name = ?, phone = ?, "
                        + "role = ?, status = ? WHERE user_id = ?",
                user.getUsername(), user.getPassword(), user.getRealName(),
                user.getPhone(), user.getRole(), user.getStatus(), user.getUserId());
    }

    public void deleteUser(int userId) {
        jdbc.update("DELETE FROM users WHERE user_id = ?", userId);
    }

    // ==================== ServiceType ====================

    public void addServiceType(ServiceType type) {
        int id = insert("INSERT INTO service_type (type_name, description) VALUES (?, ?)",
                type.getTypeName(), type.getTypeDesc());
        type.setTypeId(id);
    }

    public ServiceType getServiceTypeById(int typeId) {
        return one("SELECT * FROM service_type WHERE type_id = ?", TYPE_MAPPER, typeId);
    }

    public List<ServiceType> getAllServiceTypes() {
        return jdbc.query("SELECT * FROM service_type ORDER BY type_id", TYPE_MAPPER);
    }

    public void updateServiceType(ServiceType type) {
        jdbc.update("UPDATE service_type SET type_name = ?, description = ? WHERE type_id = ?",
                type.getTypeName(), type.getTypeDesc(), type.getTypeId());
    }

    public void deleteServiceType(int typeId) {
        jdbc.update("DELETE FROM service_type WHERE type_id = ?", typeId);
    }

    // ==================== ServiceItem ====================

    public void addServiceItem(ServiceItem item) {
        int id = insert("INSERT INTO service_item (type_id, item_name, price, duration, on_sale) "
                        + "VALUES (?, ?, ?, ?, ?)",
                item.getTypeId(), item.getItemName(), item.getPrice(),
                item.getServiceTime(), item.isOnSale());
        item.setItemId(id);
    }

    public ServiceItem getServiceItemById(int itemId) {
        return one("SELECT * FROM service_item WHERE item_id = ?", ITEM_MAPPER, itemId);
    }

    public List<ServiceItem> getAllServiceItems() {
        return jdbc.query("SELECT * FROM service_item ORDER BY item_id", ITEM_MAPPER);
    }

    public List<ServiceItem> getServiceItemsByTypeId(int typeId) {
        return jdbc.query("SELECT * FROM service_item WHERE type_id = ? ORDER BY item_id",
                ITEM_MAPPER, typeId);
    }

    public List<ServiceItem> getOnSaleItems() {
        return jdbc.query("SELECT * FROM service_item WHERE on_sale = 1 ORDER BY item_id", ITEM_MAPPER);
    }

    public List<ServiceItem> getOnSaleItemsByTypeId(int typeId) {
        return jdbc.query("SELECT * FROM service_item WHERE type_id = ? AND on_sale = 1 ORDER BY item_id",
                ITEM_MAPPER, typeId);
    }

    public void updateServiceItem(ServiceItem item) {
        jdbc.update("UPDATE service_item SET type_id = ?, item_name = ?, price = ?, "
                        + "duration = ?, on_sale = ? WHERE item_id = ?",
                item.getTypeId(), item.getItemName(), item.getPrice(),
                item.getServiceTime(), item.isOnSale(), item.getItemId());
    }

    public void deleteServiceItem(int itemId) {
        jdbc.update("DELETE FROM service_item WHERE item_id = ?", itemId);
    }

    // ==================== Technician ====================

    public void addTechnician(Technician technician) {
        int id = insert("INSERT INTO technician (user_id, skills, work_status) VALUES (?, ?, ?)",
                technician.getUserId(), technician.getGoodAt(), technician.getWorkStatus());
        technician.setTechId(id);
    }

    public Technician getTechnicianById(int techId) {
        return one("SELECT * FROM technician WHERE tech_id = ?", TECH_MAPPER, techId);
    }

    public Technician getTechnicianByUserId(int userId) {
        return one("SELECT * FROM technician WHERE user_id = ?", TECH_MAPPER, userId);
    }

    public List<Technician> getAllTechnicians() {
        return jdbc.query("SELECT * FROM technician ORDER BY tech_id", TECH_MAPPER);
    }

    public List<Technician> getOnDutyTechnicians() {
        // 只列账号正常的在岗技师：账号被禁用 / 审核未通过的人不该再接到新单
        return jdbc.query("SELECT t.* FROM technician t JOIN users u ON t.user_id = u.user_id "
                + "WHERE t.work_status = 'ON_DUTY' AND u.status = 'ACTIVE' ORDER BY t.tech_id",
                TECH_MAPPER);
    }

    public void updateTechnician(Technician technician) {
        jdbc.update("UPDATE technician SET user_id = ?, skills = ?, work_status = ? WHERE tech_id = ?",
                technician.getUserId(), technician.getGoodAt(),
                technician.getWorkStatus(), technician.getTechId());
    }

    public void deleteTechnician(int techId) {
        jdbc.update("DELETE FROM technician WHERE tech_id = ?", techId);
    }

    // ==================== AppointOrder ====================

    /**
     * 新增预约单。
     *
     * 返回 false 表示撞上了 uk_active_slot 唯一索引，即同一技师同一时段
     * 已经存在一个有效单（PENDING / IN_SERVICE）。上层据此回绝请求，
     * 而不是让两个人同时抢到同一个时段。
     */
    public boolean addAppointOrder(AppointOrder order) {
        try {
            int id = insert("INSERT INTO appoint_order (user_id, tech_id, item_id, appoint_date, "
                            + "time_slot, order_status) VALUES (?, ?, ?, ?, ?, ?)",
                    order.getUserId(), order.getTechId(), order.getItemId(),
                    order.getAppointDate(), order.getTimeSlot(), order.getOrderStatus());
            order.setOrderId(id);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    /**
     * 条件更新：仅当当前状态等于 from 时才改为 to。
     * 返回受影响行数，0 表示状态已被别的请求改掉。
     */
    public int updateOrderStatusIfCurrent(int orderId, String from, String to) {
        return jdbc.update("UPDATE appoint_order SET order_status = ? "
                + "WHERE order_id = ? AND order_status = ?", to, orderId, from);
    }

    /**
     * 顾客到店签到：只写 checkin_time，不动订单状态。
     *
     * 幂等：已经有签到时间的单不会被覆盖，重复点击保留第一次的到场时间。
     * 已取消的单不允许补签（这单本来就没发生）；已完成/已爽约的单允许补签，
     * 用于「技师忘了点、事后管理员核实」的补救场景。
     */
    public int markCheckin(int orderId, String time) {
        return jdbc.update("UPDATE appoint_order SET checkin_time = ? "
                        + "WHERE order_id = ? AND checkin_time IS NULL "
                        + "AND order_status <> 'CANCELLED'",
                time, orderId);
    }

    public AppointOrder getAppointOrderById(int orderId) {
        return one("SELECT * FROM appoint_order WHERE order_id = ?", ORDER_MAPPER, orderId);
    }

    public List<AppointOrder> getAllAppointOrders() {
        return jdbc.query("SELECT * FROM appoint_order ORDER BY order_id DESC", ORDER_MAPPER);
    }

    public List<AppointOrder> getOrdersByUserId(int userId) {
        return jdbc.query("SELECT * FROM appoint_order WHERE user_id = ? ORDER BY order_id DESC",
                ORDER_MAPPER, userId);
    }

    public List<AppointOrder> getOrdersByTechId(int techId) {
        return jdbc.query("SELECT * FROM appoint_order WHERE tech_id = ? ORDER BY order_id DESC",
                ORDER_MAPPER, techId);
    }

    public List<AppointOrder> getOrdersByStatus(String status) {
        return jdbc.query("SELECT * FROM appoint_order WHERE order_status = ? ORDER BY order_id DESC",
                ORDER_MAPPER, status);
    }

    public List<AppointOrder> getOrdersByUserIdAndStatus(int userId, String status) {
        return jdbc.query("SELECT * FROM appoint_order WHERE user_id = ? AND order_status = ? "
                + "ORDER BY order_id DESC", ORDER_MAPPER, userId, status);
    }

    public List<AppointOrder> getOrdersByTechIdAndStatus(int techId, String status) {
        return jdbc.query("SELECT * FROM appoint_order WHERE tech_id = ? AND order_status = ? "
                + "ORDER BY order_id DESC", ORDER_MAPPER, techId, status);
    }

    /** 技师名下指定多个状态的订单（技师端「待服务」= 已接单 + 历史待接单） */
    public List<AppointOrder> getOrdersByTechIdAndStatuses(int techId, List<String> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(statuses.size(), "?"));
        Object[] args = new Object[statuses.size() + 1];
        args[0] = techId;
        for (int i = 0; i < statuses.size(); i++) {
            args[i + 1] = statuses.get(i);
        }
        return jdbc.query("SELECT * FROM appoint_order WHERE tech_id = ? AND order_status IN ("
                + placeholders + ") ORDER BY appoint_date, time_slot, order_id", ORDER_MAPPER, args);
    }

    /** 待结算的订单：已完工但钱没到账，由定时任务补偿重试 */
    public List<AppointOrder> getUnpaidCompletedOrders() {
        return jdbc.query("SELECT * FROM appoint_order WHERE order_status = 'COMPLETED' "
                + "AND payment_status = 'UNPAID' ORDER BY order_id", ORDER_MAPPER);
    }

    public int countByStatus(String status) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM appoint_order WHERE order_status = ?", Integer.class, status);
        return n == null ? 0 : n;
    }

    /**
     * 检查同一技师同一日期时段是否已有预约（排除已取消订单）
     * 命中 idx_tech_date_slot 复合索引，LIMIT 1 命中即返回，不做全表扫描
     */
    public boolean hasTimeConflict(int techId, String appointDate, String timeSlot) {
        List<Integer> hit = jdbc.query(
                "SELECT 1 FROM appoint_order "
                        + "WHERE tech_id = ? AND appoint_date = ? AND time_slot = ? "
                        + "AND order_status <> 'CANCELLED' LIMIT 1",
                (rs, rowNum) -> 1, techId, appointDate, timeSlot);
        return !hit.isEmpty();
    }

    public void updateAppointOrder(AppointOrder order) {
        jdbc.update("UPDATE appoint_order SET user_id = ?, tech_id = ?, item_id = ?, "
                        + "appoint_date = ?, time_slot = ?, order_status = ? WHERE order_id = ?",
                order.getUserId(), order.getTechId(), order.getItemId(),
                order.getAppointDate(), order.getTimeSlot(),
                order.getOrderStatus(), order.getOrderId());
    }

    public void deleteAppointOrder(int orderId) {
        jdbc.update("DELETE FROM appoint_order WHERE order_id = ?", orderId);
    }

    // ==================== ServiceLog ====================

    public void addServiceLog(ServiceLog log) {
        int id = insert("INSERT INTO service_log (order_id, finish_time, total_price) VALUES (?, ?, ?)",
                log.getOrderId(), log.getFinishTime(), log.getTotalPrice());
        log.setLogId(id);
    }

    public ServiceLog getServiceLogById(int logId) {
        return one("SELECT * FROM service_log WHERE log_id = ?", LOG_MAPPER, logId);
    }

    public List<ServiceLog> getAllServiceLogs() {
        return jdbc.query("SELECT * FROM service_log ORDER BY log_id DESC", LOG_MAPPER);
    }

    public List<ServiceLog> getLogsByOrderId(int orderId) {
        return jdbc.query("SELECT * FROM service_log WHERE order_id = ? ORDER BY log_id DESC",
                LOG_MAPPER, orderId);
    }

    /**
     * 写流水，已存在则跳过。
     * 自动结算和后台手动完成可能同时走到这里，靠 uk_log_order 保证只记一笔，
     * 返回 false 表示这笔流水之前就写过了。
     */
    public boolean addServiceLogIfAbsent(ServiceLog log) {
        int affected = jdbc.update("INSERT IGNORE INTO service_log (order_id, finish_time, total_price) "
                        + "VALUES (?, ?, ?)",
                log.getOrderId(), log.getFinishTime(), log.getTotalPrice());
        return affected > 0;
    }

    // ==================== Payment ====================

    /** 新增支付记录；返回 false 表示该订单已有一条支付记录（唯一索引挡住） */
    public boolean addPayment(Payment payment) {
        try {
            int id = insert("INSERT INTO payment (order_id, amount, method, status, trade_no, pay_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?)",
                    payment.getOrderId(), payment.getAmount(), payment.getMethod(),
                    payment.getStatus(), payment.getTradeNo(), payment.getPayTime());
            payment.setPayId(id);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public Payment getPaymentByOrderId(int orderId) {
        return one("SELECT * FROM payment WHERE order_id = ?", PAYMENT_MAPPER, orderId);
    }

    /**
     * 把订单标记为已支付。
     * WHERE 带上 payment_status = 'UNPAID'，重复结算时不会把支付时间改掉。
     */
    public boolean markOrderPaid(int orderId, double amount, String method, String payTime) {
        return jdbc.update("UPDATE appoint_order SET payment_status = 'PAID', pay_amount = ?, "
                        + "pay_method = ?, pay_time = ? WHERE order_id = ? AND payment_status = 'UNPAID'",
                amount, method, payTime, orderId) > 0;
    }

    /** 已支付总额（资金口径，与流水口径分开统计，便于对账） */
    public double getPaidAmount() {
        Double sum = jdbc.queryForObject(
                "SELECT IFNULL(SUM(amount), 0) FROM payment WHERE status = 'SUCCESS'", Double.class);
        return sum == null ? 0 : sum;
    }

    // ==================== 聚合统计（交由数据库计算） ====================

    private int count(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }

    public int countTotalOrders() {
        return count("SELECT COUNT(*) FROM appoint_order");
    }

    public int countCompletedOrders() {
        return count("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'COMPLETED'");
    }

    public int countCancelledOrders() {
        return count("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'CANCELLED'");
    }

    public int countInServiceOrders() {
        return count("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'IN_SERVICE'");
    }

    public int countPendingOrders() {
        return count("SELECT COUNT(*) FROM appoint_order WHERE order_status = 'PENDING'");
    }

    /** 各洗护项目预约热度（GROUP BY 项目，排除已取消订单） */
    public Map<Integer, Integer> getItemPopularity() {
        return jdbc.query("SELECT item_id, COUNT(*) AS cnt FROM appoint_order "
                + "WHERE order_status <> 'CANCELLED' GROUP BY item_id ORDER BY cnt DESC", rs -> {
            Map<Integer, Integer> map = new LinkedHashMap<>();
            while (rs.next()) {
                map.put(rs.getInt("item_id"), rs.getInt("cnt"));
            }
            return map;
        });
    }

    /** 技师当月服务单量（仅统计已完成订单） */
    public Map<Integer, Integer> getTechMonthlyStats() {
        return jdbc.query("SELECT tech_id, COUNT(*) AS cnt FROM appoint_order "
                + "WHERE order_status = 'COMPLETED' "
                + "  AND DATE_FORMAT(create_time, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m') "
                + "GROUP BY tech_id ORDER BY cnt DESC", rs -> {
            Map<Integer, Integer> map = new LinkedHashMap<>();
            while (rs.next()) {
                map.put(rs.getInt("tech_id"), rs.getInt("cnt"));
            }
            return map;
        });
    }

    /** 总营收（服务流水金额合计） */
    public double getTotalRevenue() {
        Double total = jdbc.queryForObject("SELECT COALESCE(SUM(total_price), 0) FROM service_log",
                Double.class);
        return total == null ? 0 : total;
    }

    /** 按洗护分类统计营收：流水 → 订单 → 项目 → 分类，四表关联后分组求和 */
    public Map<String, Double> getRevenueByType() {
        return jdbc.query("SELECT t.type_name AS type_name, COALESCE(SUM(l.total_price), 0) AS revenue "
                + "FROM service_log l "
                + "JOIN appoint_order o ON o.order_id = l.order_id "
                + "JOIN service_item i  ON i.item_id = o.item_id "
                + "JOIN service_type t  ON t.type_id = i.type_id "
                + "GROUP BY t.type_name ORDER BY revenue DESC", rs -> {
            Map<String, Double> map = new LinkedHashMap<>();
            while (rs.next()) {
                map.put(rs.getString("type_name"), rs.getDouble("revenue"));
            }
            return map;
        });
    }
}
