package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.AppointOrder;
import com.pet.service.AppointOrderService;
import com.pet.support.Validators;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 预约订单：查询与状态流转
 *
 * 保留原有 POST + action 的设计（create / cancel / accept / complete），
 * 与前端既有调用一致；查询前先跑一次过期订单自动更新。
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final AppointOrderService orderService;
    private final DataStore dataStore;
    private final OrderViewAssembler assembler;

    public OrderController(AppointOrderService orderService, DataStore dataStore,
                           OrderViewAssembler assembler) {
        this.orderService = orderService;
        this.dataStore = dataStore;
        this.assembler = assembler;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) Integer userId,
                                          @RequestParam(required = false) Integer techId,
                                          @RequestParam(required = false) String status) {
        orderService.autoUpdateExpiredOrders();
        List<AppointOrder> orders;
        if (userId != null) {
            orders = dataStore.getOrdersByUserId(userId);
        } else if (techId != null) {
            orders = status != null
                    ? dataStore.getOrdersByTechIdAndStatus(techId, status)
                    : dataStore.getOrdersByTechId(techId);
        } else {
            orders = dataStore.getAllAppointOrders();
        }
        return assembler.toViews(orders);
    }

    @PostMapping
    public Map<String, Object> handle(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        String action = body.str("action");

        if ("create".equals(action)) {
            return create(body);
        } else if ("cancel".equals(action)) {
            return cancel(body);
        } else if ("accept".equals(action)) {
            return accept(body);
        } else if ("complete".equals(action)) {
            return complete(body);
        }
        throw ApiException.badRequest("未知操作");
    }

    private Map<String, Object> create(Body body) {
        Integer userId = body.integer("userId");
        Integer techId = body.integer("techId");
        Integer itemId = body.integer("itemId");
        String date = body.str("appointDate");
        String slot = body.str("timeSlot");
        if (userId == null || techId == null || itemId == null || date == null || slot == null) {
            throw ApiException.badRequest("预约参数不完整");
        }
        // 格式问题在这里给出精确提示；业务规则（在岗、冲突、过去时间）仍在 service 层
        if (!Validators.isIsoDate(date)) {
            throw ApiException.badRequest("预约日期格式不正确，应为 yyyy-MM-dd");
        }
        if (!Validators.isValidSlot(slot)) {
            throw ApiException.badRequest("预约时段格式不正确，应为 HH:mm-HH:mm 且开始早于结束");
        }
        if (Validators.isPastDate(date)) {
            throw ApiException.badRequest("不能预约已经过去的日期");
        }
        // 时段冲突、技师离岗等规则都在 service 层，失败返回 null
        AppointOrder order = orderService.createOrder(userId, techId, itemId, date, slot);
        if (order == null) {
            throw ApiException.badRequest("预约失败，请确认该技师时段未被占用");
        }
        return Map.of("success", true, "orderId", order.getOrderId());
    }

    private Map<String, Object> cancel(Body body) {
        Integer userId = body.integer("userId");
        Integer orderId = body.integer("orderId");
        if (userId == null || orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        // 只能取消自己的订单
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null || order.getUserId() != userId) {
            throw ApiException.forbidden("无权操作此订单");
        }
        if (!orderService.cancelOrder(userId, orderId)) {
            throw ApiException.badRequest("当前订单状态不允许取消");
        }
        return Map.of("success", true);
    }

    private Map<String, Object> accept(Body body) {
        Integer techId = body.integer("techId");
        Integer orderId = body.integer("orderId");
        if (techId == null || orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        requireOwnOrderOfTech(techId, orderId);
        if (!orderService.acceptOrder(techId, orderId)) {
            throw ApiException.badRequest("当前订单状态不允许接单");
        }
        return Map.of("success", true);
    }

    private Map<String, Object> complete(Body body) {
        Integer techId = body.integer("techId");
        Integer orderId = body.integer("orderId");
        if (techId == null || orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        requireOwnOrderOfTech(techId, orderId);
        if (!orderService.completeOrder(techId, orderId)) {
            throw ApiException.badRequest("当前订单状态不允许完工");
        }
        return Map.of("success", true);
    }

    /** 技师只能操作派给自己的订单 */
    private void requireOwnOrderOfTech(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null || order.getTechId() != techId) {
            throw ApiException.forbidden("无权操作此订单");
        }
    }
}
