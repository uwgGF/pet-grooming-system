package com.pet.service;

import com.pet.datastore.DataStore;
import com.pet.support.Validators;
import org.springframework.stereotype.Service;
import com.pet.entity.*;
import com.pet.support.MsgUtils;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import static com.pet.support.MsgUtils.*;

/**
 * 预约订单核心业务逻辑层
 * 处理预约下单、时段冲突校验、订单状态流转
 */
@Service
public class AppointOrderService {

    /** 数据访问层由 Spring 注入，业务代码只依赖其方法语义 */
    private final DataStore dataStore;

    public AppointOrderService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 宠主提交预约申请
     * 包含时段冲突校验
     */
    public AppointOrder createOrder(int userId, int techId, int itemId, String appointDate, String timeSlot) {
        // 校验用户
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println(error("  用户不存在"));
            return null;
        }
        Technician tech = dataStore.getTechnicianById(techId);
        if (tech == null) {
            System.out.println(error("  技师不存在"));
            return null;
        }
        if ("OFF_DUTY".equals(tech.getWorkStatus())) {
            System.out.println(error("  该技师当前离岗，无法预约"));
            return null;
        }
        ServiceItem item = dataStore.getServiceItemById(itemId);
        if (item == null) {
            System.out.println(error("  洗护项目不存在"));
            return null;
        }
        if (!item.isOnSale()) {
            System.out.println(error("  该洗护项目已下架，无法预约"));
            return null;
        }
        if (appointDate == null || appointDate.trim().isEmpty()) {
            System.out.println(error("  预约日期不能为空"));
            return null;
        }
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            System.out.println(error("  预约时段不能为空"));
            return null;
        }
        // 格式校验必须前置：非法日期直接进 SQL 的 DATE 列会抛数据库异常，
        // 对外表现为 500「服务器内部错误」，实际是用户填错了格式。
        if (!Validators.isIsoDate(appointDate)) {
            System.out.println(error("  预约日期格式不正确，应为 yyyy-MM-dd"));
            return null;
        }
        if (!Validators.isValidSlot(timeSlot)) {
            System.out.println(error("  预约时段格式不正确，应为 HH:mm-HH:mm 且开始早于结束"));
            return null;
        }
        String date = appointDate.trim();
        String slot = timeSlot.trim();
        if (Validators.isPastDate(date)) {
            System.out.println(error("  不能预约已经过去的日期"));
            return null;
        }
        if (dataStore.hasTimeConflict(techId, date, slot)) {
            System.out.println(error("  该技师在 " + date + " " + slot + " 时段已有预约，请选择其他时段"));
            return null;
        }
        AppointOrder order = new AppointOrder(0, userId, techId, itemId, date, slot, "PENDING");
        // 唯一索引兜底：先查冲突再插入之间仍有并发窗口，
        // 由数据库保证同一技师同一时段只存在一个有效单。
        if (!dataStore.addAppointOrder(order)) {
            System.out.println(error("  该时段刚被其他用户占下，请重新选择"));
            return null;
        }
        System.out.println(success("  预约成功！订单ID: " + order.getOrderId()));
        return order;
    }

    /** 宠主查看个人全部预约记录 */
    public void listMyOrders(int userId) {
        List<AppointOrder> orders = dataStore.getOrdersByUserId(userId);
        if (orders.isEmpty()) {
            System.out.println(warn("  您暂无预约记录"));
            return;
        }
        blankLine();
        System.out.println(title("我的预约记录"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /** 宠主取消未接单预约 */
    public boolean cancelOrder(int userId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getUserId() != userId) {
            System.out.println(error("  无权操作他人订单"));
            return false;
        }
        if (!"PENDING".equals(order.getOrderStatus())) {
            System.out.println(error("  只能取消待接单状态的订单"));
            return false;
        }
        // 条件更新：仅当状态确实是 PENDING 时才改成 CANCELLED，
        // 并发下两个请求同时取消，只有一个会真正改动数据
        return updateStatus(orderId, "PENDING", "CANCELLED", "  订单已取消");
    }

    /** 技师查看待接单预约 */
    public void listPendingOrders(int techId) {
        List<AppointOrder> orders = dataStore.getOrdersByTechIdAndStatus(techId, "PENDING");
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无待接单预约"));
            return;
        }
        blankLine();
        System.out.println(title("待接单预约"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /** 技师接收预约(待接单 -> 服务中) */
    public boolean acceptOrder(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getTechId() != techId) {
            System.out.println(error("  该订单不属于您"));
            return false;
        }
        if (!"PENDING".equals(order.getOrderStatus())) {
            System.out.println(error("  只能接收待接单状态的订单"));
            return false;
        }
        // 条件更新：仅当状态确实是 PENDING 时才改成 IN_SERVICE
        return updateStatus(orderId, "PENDING", "IN_SERVICE", "  已接单，订单进入服务中状态");
    }

    /** 技师标记服务完成(服务中 -> 已完成)，同步生成服务流水 */
    public boolean completeOrder(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getTechId() != techId) {
            System.out.println(error("  该订单不属于您"));
            return false;
        }
        if (!"IN_SERVICE".equals(order.getOrderStatus())) {
            System.out.println(error("  只能完成服务中状态的订单"));
            return false;
        }
        // 条件更新：把期望的原状态写进 WHERE，靠数据库保证只有真正完成
        // 状态迁移的那一次才会生效。并发下两个请求同时到达，也只有一个能改成功，
        // 避免同一订单被记两次流水。
        int affected = dataStore.updateOrderStatusIfCurrent(orderId, "IN_SERVICE", "COMPLETED");
        if (affected == 0) {
            System.out.println(error("  订单状态已被其他操作改变，请刷新后重试"));
            return false;
        }
        order.setOrderStatus("COMPLETED");
        ServiceItem item = dataStore.getServiceItemById(order.getItemId());
        double price = item != null ? item.getPrice() : 0;
        ServiceLog log = new ServiceLog(0, orderId, LocalDateTime.now().format(FMT), price);
        dataStore.addServiceLog(log);
        System.out.println(success("  服务已完成！订单ID: " + orderId + "，消费金额: " + highlight(price + "元")));
        return true;
    }

    /**
     * 带原状态条件的更新：只有库里状态仍等于 from 时才改成 to。
     *
     * 返回 false 表示状态已被别的请求改掉，调用方要据此返回失败。
     * 之前这里只是打印一行日志然后 return，接口层无从判断成败，一律回 success:true，
     * 于是「对已完成的订单再接单」也会得到一个成功响应，但数据根本没变。
     */
    private boolean updateStatus(int orderId, String from, String to, String doneMsg) {
        int affected = dataStore.updateOrderStatusIfCurrent(orderId, from, to);
        if (affected == 0) {
            System.out.println(error("  订单状态已被其他操作改变，请刷新后重试"));
            return false;
        }
        System.out.println(success(doneMsg));
        return true;
    }

    /** 技师查看个人历史服务台账 */
    public void listTechHistory(int techId) {
        List<AppointOrder> orders = dataStore.getOrdersByTechId(techId);
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无服务记录"));
            return;
        }
        blankLine();
        System.out.println(title("历史服务台账"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    // ==================== 管理员操作 ====================

    /** 管理员查看所有订单 */
    public void listAllOrders() {
        List<AppointOrder> orders = dataStore.getAllAppointOrders();
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无订单数据"));
            return;
        }
        blankLine();
        System.out.println(title("全部订单列表"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /** 管理员手动修改订单状态 */
    public void updateOrderStatus(int orderId, String newStatus) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return;
        }
        if (!isValidStatus(newStatus)) {
            System.out.println(error("  无效状态，可选: PENDING/IN_SERVICE/COMPLETED/CANCELLED"));
            return;
        }
        String oldStatus = order.getOrderStatus();
        order.setOrderStatus(newStatus);
        dataStore.updateAppointOrder(order);
        System.out.println(success("  订单状态已从 " + statusTag(oldStatus) + " 修改为 " + statusTag(newStatus)));
    }

    /** 按条件筛选订单 */
    public void filterOrders(Integer userId, Integer techId, String status) {
        List<AppointOrder> orders = dataStore.getAllAppointOrders();
        if (userId != null) {
            orders.removeIf(o -> o.getUserId() != userId);
        }
        if (techId != null) {
            orders.removeIf(o -> o.getTechId() != techId);
        }
        if (status != null && !status.isEmpty()) {
            orders.removeIf(o -> !o.getOrderStatus().equals(status));
        }
        if (orders.isEmpty()) {
            System.out.println(warn("  无符合条件的订单"));
            return;
        }
        blankLine();
        System.out.println(title("筛选结果"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    // ==================== 工具方法 ====================

    private void printOrderDetail(AppointOrder o) {
        User user = dataStore.getUserById(o.getUserId());
        Technician tech = dataStore.getTechnicianById(o.getTechId());
        ServiceItem item = dataStore.getServiceItemById(o.getItemId());
        String userName = user != null ? user.getRealName() : "未知";
        String techName = "未知";
        if (tech != null) {
            User techUser = dataStore.getUserById(tech.getUserId());
            techName = techUser != null ? techUser.getRealName() : "未知";
        }
        String itemName = item != null ? item.getItemName() : "未知";
        System.out.println(listItem("订单ID:" + highlight(String.valueOf(o.getOrderId()))
                + "  宠主:" + userName + "  技师:" + techName + "  项目:" + itemName
                + "  日期:" + o.getAppointDate() + "  时段:" + o.getTimeSlot()
                + "  状态:" + statusTag(o.getOrderStatus())));
    }

    private boolean isValidStatus(String status) {
        return "PENDING".equals(status) || "IN_SERVICE".equals(status)
                || "COMPLETED".equals(status) || "CANCELLED".equals(status);
    }

    /**
     * 自动更新过期订单状态
     * 规则：
     * - 预约时间已过 + 待接单(PENDING) → 自动取消(CANCELLED)
     * - 预约时间已过 + 服务中(IN_SERVICE) → 自动完成(COMPLETED)，并生成服务流水
     */
    public void autoUpdateExpiredOrders() {
        List<AppointOrder> orders = dataStore.getAllAppointOrders();
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (AppointOrder order : orders) {
            String status = order.getOrderStatus();
            // 只处理待接单和服务中的订单
            if (!"PENDING".equals(status) && !"IN_SERVICE".equals(status)) {
                continue;
            }

            // 解析预约日期和时段
            LocalDateTime appointDateTime = parseAppointDateTime(order.getAppointDate(), order.getTimeSlot());
            if (appointDateTime == null) {
                continue;
            }

            // 如果预约时间已过
            if (now.isAfter(appointDateTime)) {
                if ("PENDING".equals(status)) {
                    // 待接单 → 已取消
                    order.setOrderStatus("CANCELLED");
                    dataStore.updateAppointOrder(order);
                    System.out.println("[自动更新] 订单 " + order.getOrderId() + " 已过期，状态改为：已取消");
                } else if ("IN_SERVICE".equals(status)) {
                    // 服务中 → 已完成，生成服务流水
                    order.setOrderStatus("COMPLETED");
                    dataStore.updateAppointOrder(order);
                    // 生成服务流水
                    ServiceItem item = dataStore.getServiceItemById(order.getItemId());
                    double price = item != null ? item.getPrice() : 0;
                    ServiceLog log = new ServiceLog(0, order.getOrderId(),
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), price);
                    dataStore.addServiceLog(log);
                    System.out.println("[自动更新] 订单 " + order.getOrderId() + " 已过期，状态改为：已完成");
                }
            }
        }
    }

    /**
     * 解析预约日期和时段为LocalDateTime
     * 时段格式如 "09:00-10:00"，取结束时间作为过期时间
     */
    private static LocalDateTime parseAppointDateTime(String appointDate, String timeSlot) {
        try {
            LocalDate date = LocalDate.parse(appointDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            // 解析时段结束时间，如 "09:00-10:00" -> 10:00
            String[] parts = timeSlot.split("-");
            if (parts.length == 2) {
                LocalTime endTime = LocalTime.parse(parts[1].trim(), DateTimeFormatter.ofPattern("HH:mm"));
                return LocalDateTime.of(date, endTime);
            }
        } catch (Exception e) {
            // 解析失败，跳过该订单
        }
        return null;
    }

    public static String getStatusName(String status) {
        switch (status) {
            case "PENDING": return "待接单";
            case "IN_SERVICE": return "服务中";
            case "COMPLETED": return "已完成";
            case "CANCELLED": return "已取消";
            default: return "未知";
        }
    }
}
