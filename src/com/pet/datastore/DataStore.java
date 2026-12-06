package com.pet.datastore;

import com.pet.entity.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 内存数据存储工具类
 * 五层架构核心枢纽层，使用静态Map容器存放全部实体数据
 * 统一封装内存CRUD、条件筛选、关联查询、聚合统计方法
 */
public class DataStore {

    // ==================== 静态Map容器(模拟6张数据表) ====================
    private static final Map<Integer, User> userMap = new LinkedHashMap<>();
    private static final Map<Integer, ServiceType> serviceTypeMap = new LinkedHashMap<>();
    private static final Map<Integer, ServiceItem> serviceItemMap = new LinkedHashMap<>();
    private static final Map<Integer, Technician> technicianMap = new LinkedHashMap<>();
    private static final Map<Integer, AppointOrder> appointOrderMap = new LinkedHashMap<>();
    private static final Map<Integer, ServiceLog> serviceLogMap = new LinkedHashMap<>();

    // ==================== 全局自增ID生成器 ====================
    private static int userIdCounter = 1;
    private static int typeIdCounter = 1;
    private static int itemIdCounter = 1;
    private static int techIdCounter = 1;
    private static int orderIdCounter = 1;
    private static int logIdCounter = 1;

    // ==================== ID生成方法 ====================
    public static int generateUserId() { return userIdCounter++; }
    public static int generateTypeId() { return typeIdCounter++; }
    public static int generateItemId() { return itemIdCounter++; }
    public static int generateTechId() { return techIdCounter++; }
    public static int generateOrderId() { return orderIdCounter++; }
    public static int generateLogId() { return logIdCounter++; }

    // ==================== User CRUD ====================
    public static void addUser(User user) {
        if (user.getUserId() == 0) {
            user.setUserId(generateUserId());
        }
        userMap.put(user.getUserId(), user);
    }

    public static User getUserById(int userId) {
        return userMap.get(userId);
    }

    public static User getUserByUsername(String username) {
        for (User user : userMap.values()) {
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    public static List<User> getAllUsers() {
        return new ArrayList<>(userMap.values());
    }

    public static List<User> getUsersByRole(String role) {
        return userMap.values().stream()
                .filter(u -> u.getRole().equals(role))
                .collect(Collectors.toList());
    }

    public static void updateUser(User user) {
        userMap.put(user.getUserId(), user);
    }

    public static void deleteUser(int userId) {
        userMap.remove(userId);
    }

    // ==================== ServiceType CRUD ====================
    public static void addServiceType(ServiceType type) {
        if (type.getTypeId() == 0) {
            type.setTypeId(generateTypeId());
        }
        serviceTypeMap.put(type.getTypeId(), type);
    }

    public static ServiceType getServiceTypeById(int typeId) {
        return serviceTypeMap.get(typeId);
    }

    public static List<ServiceType> getAllServiceTypes() {
        return new ArrayList<>(serviceTypeMap.values());
    }

    public static void updateServiceType(ServiceType type) {
        serviceTypeMap.put(type.getTypeId(), type);
    }

    public static void deleteServiceType(int typeId) {
        serviceTypeMap.remove(typeId);
    }

    // ==================== ServiceItem CRUD ====================
    public static void addServiceItem(ServiceItem item) {
        if (item.getItemId() == 0) {
            item.setItemId(generateItemId());
        }
        serviceItemMap.put(item.getItemId(), item);
    }

    public static ServiceItem getServiceItemById(int itemId) {
        return serviceItemMap.get(itemId);
    }

    public static List<ServiceItem> getAllServiceItems() {
        return new ArrayList<>(serviceItemMap.values());
    }

    public static List<ServiceItem> getServiceItemsByTypeId(int typeId) {
        return serviceItemMap.values().stream()
                .filter(item -> item.getTypeId() == typeId)
                .collect(Collectors.toList());
    }

    public static List<ServiceItem> getOnSaleItems() {
        return serviceItemMap.values().stream()
                .filter(ServiceItem::isOnSale)
                .collect(Collectors.toList());
    }

    public static List<ServiceItem> getOnSaleItemsByTypeId(int typeId) {
        return serviceItemMap.values().stream()
                .filter(item -> item.getTypeId() == typeId && item.isOnSale())
                .collect(Collectors.toList());
    }

    public static void updateServiceItem(ServiceItem item) {
        serviceItemMap.put(item.getItemId(), item);
    }

    public static void deleteServiceItem(int itemId) {
        serviceItemMap.remove(itemId);
    }

    // ==================== Technician CRUD ====================
    public static void addTechnician(Technician technician) {
        if (technician.getTechId() == 0) {
            technician.setTechId(generateTechId());
        }
        technicianMap.put(technician.getTechId(), technician);
    }

    public static Technician getTechnicianById(int techId) {
        return technicianMap.get(techId);
    }

    public static Technician getTechnicianByUserId(int userId) {
        for (Technician tech : technicianMap.values()) {
            if (tech.getUserId() == userId) {
                return tech;
            }
        }
        return null;
    }

    public static List<Technician> getAllTechnicians() {
        return new ArrayList<>(technicianMap.values());
    }

    public static List<Technician> getOnDutyTechnicians() {
        return technicianMap.values().stream()
                .filter(t -> "ON_DUTY".equals(t.getWorkStatus()))
                .collect(Collectors.toList());
    }

    public static void updateTechnician(Technician technician) {
        technicianMap.put(technician.getTechId(), technician);
    }

    public static void deleteTechnician(int techId) {
        technicianMap.remove(techId);
    }

    // ==================== AppointOrder CRUD ====================
    public static void addAppointOrder(AppointOrder order) {
        if (order.getOrderId() == 0) {
            order.setOrderId(generateOrderId());
        }
        appointOrderMap.put(order.getOrderId(), order);
    }

    public static AppointOrder getAppointOrderById(int orderId) {
        return appointOrderMap.get(orderId);
    }

    public static List<AppointOrder> getAllAppointOrders() {
        return new ArrayList<>(appointOrderMap.values());
    }

    public static List<AppointOrder> getOrdersByUserId(int userId) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getUserId() == userId)
                .collect(Collectors.toList());
    }

    public static List<AppointOrder> getOrdersByTechId(int techId) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getTechId() == techId)
                .collect(Collectors.toList());
    }

    public static List<AppointOrder> getOrdersByStatus(String status) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getOrderStatus().equals(status))
                .collect(Collectors.toList());
    }

    public static List<AppointOrder> getOrdersByUserIdAndStatus(int userId, String status) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getUserId() == userId && o.getOrderStatus().equals(status))
                .collect(Collectors.toList());
    }

    public static List<AppointOrder> getOrdersByTechIdAndStatus(int techId, String status) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getTechId() == techId && o.getOrderStatus().equals(status))
                .collect(Collectors.toList());
    }

    /**
     * 检查同一技师同一日期时段是否已有预约(排除已取消的订单)
     */
    public static boolean hasTimeConflict(int techId, String appointDate, String timeSlot) {
        return appointOrderMap.values().stream()
                .filter(o -> o.getTechId() == techId)
                .filter(o -> o.getAppointDate().equals(appointDate))
                .filter(o -> o.getTimeSlot().equals(timeSlot))
                .filter(o -> !"CANCELLED".equals(o.getOrderStatus()))
                .findAny().isPresent();
    }

    public static void updateAppointOrder(AppointOrder order) {
        appointOrderMap.put(order.getOrderId(), order);
    }

    public static void deleteAppointOrder(int orderId) {
        appointOrderMap.remove(orderId);
    }

    // ==================== ServiceLog CRUD ====================
    public static void addServiceLog(ServiceLog log) {
        if (log.getLogId() == 0) {
            log.setLogId(generateLogId());
        }
        serviceLogMap.put(log.getLogId(), log);
    }

    public static ServiceLog getServiceLogById(int logId) {
        return serviceLogMap.get(logId);
    }

    public static List<ServiceLog> getAllServiceLogs() {
        return new ArrayList<>(serviceLogMap.values());
    }

    public static List<ServiceLog> getLogsByOrderId(int orderId) {
        return serviceLogMap.values().stream()
                .filter(l -> l.getOrderId() == orderId)
                .collect(Collectors.toList());
    }

    // ==================== 聚合统计方法 ====================

    /** 统计总预约订单数 */
    public static int countTotalOrders() {
        return appointOrderMap.size();
    }

    /** 统计已完成订单数 */
    public static int countCompletedOrders() {
        return (int) appointOrderMap.values().stream()
                .filter(o -> "COMPLETED".equals(o.getOrderStatus()))
                .count();
    }

    /** 统计已取消订单数 */
    public static int countCancelledOrders() {
        return (int) appointOrderMap.values().stream()
                .filter(o -> "CANCELLED".equals(o.getOrderStatus()))
                .count();
    }

    /** 统计服务中订单数 */
    public static int countInServiceOrders() {
        return (int) appointOrderMap.values().stream()
                .filter(o -> "IN_SERVICE".equals(o.getOrderStatus()))
                .count();
    }

    /** 统计待接单订单数 */
    public static int countPendingOrders() {
        return (int) appointOrderMap.values().stream()
                .filter(o -> "PENDING".equals(o.getOrderStatus()))
                .count();
    }

    /** 各洗护项目预约热度统计(按项目ID分组计数) */
    public static Map<Integer, Integer> getItemPopularity() {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (AppointOrder order : appointOrderMap.values()) {
            map.merge(order.getItemId(), 1, Integer::sum);
        }
        return map;
    }

    /** 技师个人月度服务单量统计(按技师ID分组计数已完成订单) */
    public static Map<Integer, Integer> getTechMonthlyStats() {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (AppointOrder order : appointOrderMap.values()) {
            if ("COMPLETED".equals(order.getOrderStatus())) {
                map.merge(order.getTechId(), 1, Integer::sum);
            }
        }
        return map;
    }

    /** 计算总营收(所有已完成订单的消费金额之和) */
    public static double getTotalRevenue() {
        double total = 0;
        for (ServiceLog log : serviceLogMap.values()) {
            total += log.getTotalPrice();
        }
        return total;
    }

    /** 按洗护分类统计营收 */
    public static Map<String, Double> getRevenueByType() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (ServiceLog log : serviceLogMap.values()) {
            AppointOrder order = appointOrderMap.get(log.getOrderId());
            if (order != null) {
                ServiceItem item = serviceItemMap.get(order.getItemId());
                if (item != null) {
                    ServiceType type = serviceTypeMap.get(item.getTypeId());
                    String typeName = type != null ? type.getTypeName() : "未知分类";
                    map.merge(typeName, log.getTotalPrice(), Double::sum);
                }
            }
        }
        return map;
    }

    // ==================== 初始化测试数据 ====================
    public static void initTestData() {
        System.out.println("  正在初始化纯内存测试数据...");

        // ========== 用户 ==========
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
        System.out.println("  已初始化 " + userMap.size() + " 个用户");

        // ========== 洗护分类 ==========
        addServiceType(new ServiceType(0, "基础洗护", "日常清洁护理"));
        addServiceType(new ServiceType(0, "美容造型", "专业造型设计"));
        addServiceType(new ServiceType(0, "特殊护理", "药浴、SPA等特殊服务"));
        System.out.println("  已初始化 " + serviceTypeMap.size() + " 个洗护分类");

        // ========== 洗护项目 ==========
        List<ServiceType> types = getAllServiceTypes();
        int t1 = types.get(0).getTypeId();
        int t2 = types.get(1).getTypeId();
        int t3 = types.get(2).getTypeId();
        addServiceItem(new ServiceItem(0, t1, "普通洗澡", 50.0, 60, true));
        addServiceItem(new ServiceItem(0, t1, "精洗护理", 80.0, 90, true));
        addServiceItem(new ServiceItem(0, t1, "牙齿清洁", 70.0, 45, true));
        addServiceItem(new ServiceItem(0, t1, "耳朵清洁", 40.0, 30, true));
        addServiceItem(new ServiceItem(0, t1, "指甲修剪", 30.0, 20, true));
        addServiceItem(new ServiceItem(0, t2, "标准造型", 120.0, 120, true));
        addServiceItem(new ServiceItem(0, t2, "创意造型", 200.0, 150, true));
        addServiceItem(new ServiceItem(0, t2, "毛发护理", 160.0, 100, true));
        addServiceItem(new ServiceItem(0, t2, "精油按摩", 180.0, 90, true));
        addServiceItem(new ServiceItem(0, t3, "药浴护理", 150.0, 90, true));
        addServiceItem(new ServiceItem(0, t3, "SPA套餐", 280.0, 120, false));
        addServiceItem(new ServiceItem(0, t3, "皮肤调理", 180.0, 80, true));
        addServiceItem(new ServiceItem(0, t3, "负离子吹护", 120.0, 60, true));
        System.out.println("  已初始化 " + serviceItemMap.size() + " 个洗护项目");

        // ========== 技师 ==========
        addTechnician(new Technician(0, techUser1.getUserId(), "普通洗澡,精洗护理,标准造型", "ON_DUTY"));
        addTechnician(new Technician(0, techUser2.getUserId(), "普通洗澡,药浴护理,创意造型", "ON_DUTY"));
        System.out.println("  已初始化 " + technicianMap.size() + " 个技师");

        System.out.println("  纯内存数据初始化完成！");
    }
}
