package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.AppointOrder;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceLog;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.AppointOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台：全量订单管理与经营统计
 */
@RestController
@RequestMapping("/api/admin")
public class AdminOrderController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DataStore dataStore;
    private final AppointOrderService orderService;
    private final AdminGuard adminGuard;
    private final OrderViewAssembler assembler;

    public AdminOrderController(DataStore dataStore, AppointOrderService orderService,
                                AdminGuard adminGuard, OrderViewAssembler assembler) {
        this.dataStore = dataStore;
        this.orderService = orderService;
        this.adminGuard = adminGuard;
        this.assembler = assembler;
    }

    // ==================== 订单管理 ====================

    @GetMapping("/orders")
    public List<Map<String, Object>> orders(@RequestParam(required = false) Integer adminUserId) {
        adminGuard.ensureAdmin(adminUserId);
        orderService.autoUpdateExpiredOrders();
        return assembler.toViews(dataStore.getAllAppointOrders());
    }

    @PostMapping("/orders")
    public Map<String, Object> handleOrder(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        adminGuard.ensureAdmin(body.integer("adminUserId"));
        String action = body.str("action");

        if ("updateStatus".equals(action)) {
            Integer orderId = body.integer("orderId");
            String newStatus = body.str("newStatus");
            if (orderId == null || newStatus == null) {
                throw ApiException.badRequest("缺少参数");
            }
            AppointOrder order = dataStore.getAppointOrderById(orderId);
            if (order == null) {
                throw ApiException.notFound("订单不存在");
            }
            if (!isValidStatus(newStatus)) {
                throw ApiException.badRequest("无效状态");
            }
            order.setOrderStatus(newStatus);
            dataStore.updateAppointOrder(order);
            // 标记完成时补写服务流水，营收统计依赖这张表；已有流水则不重复写
            if ("COMPLETED".equals(newStatus) && dataStore.getLogsByOrderId(orderId).isEmpty()) {
                ServiceItem item = dataStore.getServiceItemById(order.getItemId());
                double price = item != null ? item.getPrice() : 0;
                dataStore.addServiceLog(new ServiceLog(0, orderId,
                        LocalDateTime.now().format(FMT), price));
            }
            return Map.of("success", true);
        } else if ("delete".equals(action)) {
            Integer orderId = body.integer("orderId");
            if (orderId == null) {
                throw ApiException.badRequest("缺少orderId");
            }
            if (dataStore.getAppointOrderById(orderId) == null) {
                throw ApiException.notFound("订单不存在");
            }
            dataStore.deleteAppointOrder(orderId);
            return Map.of("success", true);
        }
        throw ApiException.badRequest("未知操作");
    }

    private boolean isValidStatus(String status) {
        return "PENDING".equals(status) || "IN_SERVICE".equals(status)
                || "COMPLETED".equals(status) || "CANCELLED".equals(status);
    }

    // ==================== 经营统计 ====================

    @GetMapping("/stats")
    public Map<String, Object> stats(@RequestParam(required = false) Integer adminUserId) {
        adminGuard.ensureAdmin(adminUserId);
        orderService.autoUpdateExpiredOrders();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalOrders", dataStore.countTotalOrders());
        stats.put("completedOrders", dataStore.countCompletedOrders());
        stats.put("cancelledOrders", dataStore.countCancelledOrders());
        stats.put("inServiceOrders", dataStore.countInServiceOrders());
        stats.put("pendingOrders", dataStore.countPendingOrders());
        stats.put("totalRevenue", dataStore.getTotalRevenue());

        // 项目热度：GROUP BY 之后补上项目名
        List<Map<String, Object>> popularity = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : dataStore.getItemPopularity().entrySet()) {
            ServiceItem item = dataStore.getServiceItemById(entry.getKey());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("itemName", item != null ? item.getItemName() : "未知");
            row.put("count", entry.getValue());
            popularity.add(row);
        }
        stats.put("itemPopularity", popularity);

        // 技师当月单量：技师表 → 用户表取姓名
        List<Map<String, Object>> techStats = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : dataStore.getTechMonthlyStats().entrySet()) {
            String name = "未知";
            Technician tech = dataStore.getTechnicianById(entry.getKey());
            if (tech != null) {
                User user = dataStore.getUserById(tech.getUserId());
                if (user != null) {
                    name = user.getRealName();
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("techName", name);
            row.put("count", entry.getValue());
            techStats.add(row);
        }
        stats.put("techStats", techStats);

        // 分类营收：四表关联后分组求和的结果，直接透出
        List<Map<String, Object>> revenue = new ArrayList<>();
        for (Map.Entry<String, Double> entry : dataStore.getRevenueByType().entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("typeName", entry.getKey());
            row.put("revenue", entry.getValue());
            revenue.add(row);
        }
        stats.put("categoryRevenue", revenue);

        return stats;
    }
}
