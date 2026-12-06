package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.AppointOrder;
import com.pet.entity.ServiceItem;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.AppointOrderService;
import com.pet.support.TokenStore;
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
 * 「我是谁」一律由 token 决定：
 *   - 宠主只能看/取消自己的单；
 *   - 技师只能看/操作派给自己的单；
 *   - 管理员可看全部。
 * 客户端传上来的 userId / techId 只用于兼容旧前端，会被身份校验挡回 403，绝不作为依据。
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

    /** 订单列表：范围由角色自动决定，不接受前端指定 */
    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String status) {
        TokenStore.Session me = AuthContext.require();
        orderService.autoAdvanceOrders();

        // status 支持逗号分隔，技师端「待服务」= PENDING,CONFIRMED
        List<String> wanted = (status == null || status.isBlank())
                ? List.of()
                : java.util.Arrays.stream(status.split(","))
                        .map(String::trim).filter(s -> !s.isEmpty()).toList();

        List<AppointOrder> orders;
        if (me.isAdmin()) {
            orders = dataStore.getAllAppointOrders();
            if (!wanted.isEmpty()) {
                orders = orders.stream().filter(o -> wanted.contains(o.getOrderStatus())).toList();
            }
        } else if (me.isTechnician()) {
            int techId = requireTechId(me);
            orders = wanted.isEmpty()
                    ? dataStore.getOrdersByTechId(techId)
                    : dataStore.getOrdersByTechIdAndStatuses(techId, wanted);
        } else {
            orders = dataStore.getOrdersByUserId(me.userId());
            if (!wanted.isEmpty()) {
                orders = orders.stream().filter(o -> wanted.contains(o.getOrderStatus())).toList();
            }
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
        } else if ("accept".equals(action) || "start".equals(action)) {
            // 新流程下单即接单，accept 仅保留兼容；两者都表示「技师开始服务」
            return start(body);
        } else if ("complete".equals(action)) {
            return complete(body);
        }
        throw ApiException.badRequest("未知操作");
    }

    private Map<String, Object> create(Body body) {
        TokenStore.Session me = AuthContext.require();
        if (!"OWNER".equals(me.role())) {
            throw ApiException.forbidden("只有宠主账号可以预约");
        }
        // 下单人只能是登录者本人
        Integer claimed = body.integer("userId");
        if (claimed != null && claimed != me.userId()) {
            throw ApiException.forbidden("只能为自己预约");
        }

        Integer techId = body.integer("techId");
        Integer itemId = body.integer("itemId");
        String date = body.str("appointDate");
        String slot = body.str("timeSlot");
        if (techId == null || itemId == null || date == null || slot == null) {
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
        // 时段冲突、技师离岗、时段已结束等规则都在 service 层，失败会带回具体原因
        AppointOrderService.BookingResult result =
                orderService.book(me.userId(), techId, itemId, date, slot);
        if (!result.ok()) {
            throw ApiException.badRequest(result.error());
        }
        AppointOrder order = result.order();
        Technician tech = dataStore.getTechnicianById(order.getTechId());
        User techUser = tech != null ? dataStore.getUserById(tech.getUserId()) : null;
        ServiceItem item = dataStore.getServiceItemById(order.getItemId());

        Map<String, Object> view = new java.util.LinkedHashMap<>();
        view.put("success", true);
        view.put("orderId", order.getOrderId());
        view.put("orderStatus", order.getOrderStatus());
        view.put("statusName", AppointOrderService.getStatusName(order.getOrderStatus()));
        view.put("techName", techUser != null ? techUser.getRealName() : "未知");
        view.put("itemName", item != null ? item.getItemName() : "未知");
        view.put("appointDate", order.getAppointDate());
        view.put("timeSlot", order.getTimeSlot());
        // 下单即派单：这里明确告诉前端「已自动分配」，不再让用户等技师接单
        view.put("autoDispatched", true);
        return view;
    }

    private Map<String, Object> cancel(Body body) {
        TokenStore.Session me = AuthContext.require();
        Integer orderId = body.integer("orderId");
        if (orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        // 不存在与无权操作返回同样的 403，避免用订单号探测别人的单是否存在
        if (order == null || (!me.isAdmin() && order.getUserId() != me.userId())) {
            throw ApiException.forbidden("无权操作此订单");
        }
        if (!orderService.cancelOrder(order.getUserId(), orderId)) {
            throw ApiException.badRequest("当前订单状态不允许取消");
        }
        return Map.of("success", true);
    }

    private Map<String, Object> start(Body body) {
        TokenStore.Session me = AuthContext.require();
        int techId = requireTechId(me);
        Integer orderId = body.integer("orderId");
        if (orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        requireOwnOrderOfTech(techId, orderId);
        if (!orderService.startOrder(techId, orderId)) {
            throw ApiException.badRequest("当前订单状态不允许开始服务");
        }
        return Map.of("success", true);
    }

    private Map<String, Object> complete(Body body) {
        TokenStore.Session me = AuthContext.require();
        int techId = requireTechId(me);
        Integer orderId = body.integer("orderId");
        if (orderId == null) {
            throw ApiException.badRequest("缺少参数");
        }
        requireOwnOrderOfTech(techId, orderId);
        if (!orderService.completeOrder(techId, orderId)) {
            throw ApiException.badRequest("当前订单状态不允许完工");
        }
        return Map.of("success", true, "paid", true);
    }

    /** 技师身份 → 技师档案 ID，不读前端传的 techId */
    private int requireTechId(TokenStore.Session me) {
        if (!me.isTechnician()) {
            throw ApiException.forbidden("需要技师身份");
        }
        Technician tech = dataStore.getTechnicianByUserId(me.userId());
        if (tech == null) {
            throw ApiException.forbidden("该账号尚未关联技师档案，请联系管理员");
        }
        return tech.getTechId();
    }

    /** 技师只能操作派给自己的订单 */
    private void requireOwnOrderOfTech(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null || order.getTechId() != techId) {
            throw ApiException.forbidden("无权操作此订单");
        }
    }
}
