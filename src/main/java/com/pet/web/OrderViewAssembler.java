package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.AppointOrder;
import com.pet.entity.ServiceItem;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.AppointOrderService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单列表的视图组装
 *
 * 订单表里只有外键 id，前端要的是人名、技师名、项目名与状态中文名。
 * 手写版在 PetGroomingServer 里有一段 ordersToMaps，这里独立成组件，订单与后台两处复用。
 */
@Component
public class OrderViewAssembler {

    private final DataStore dataStore;

    public OrderViewAssembler(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    public List<Map<String, Object>> toViews(List<AppointOrder> orders) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AppointOrder order : orders) {
            User user = dataStore.getUserById(order.getUserId());
            ServiceItem item = dataStore.getServiceItemById(order.getItemId());

            String techName = "未知";
            Technician tech = dataStore.getTechnicianById(order.getTechId());
            if (tech != null) {
                User techUser = dataStore.getUserById(tech.getUserId());
                if (techUser != null) {
                    techName = techUser.getRealName();
                }
            }

            Map<String, Object> view = new LinkedHashMap<>();
            view.put("orderId", order.getOrderId());
            view.put("userName", user != null ? user.getRealName() : "未知");
            view.put("techName", techName);
            view.put("itemName", item != null ? item.getItemName() : "未知");
            view.put("price", item != null ? item.getPrice() : 0);
            view.put("appointDate", order.getAppointDate());
            view.put("timeSlot", order.getTimeSlot());
            view.put("orderStatus", order.getOrderStatus());
            view.put("statusName", AppointOrderService.getStatusName(order.getOrderStatus()));
            // 支付信息与订单状态分开给，前端可以显示「已完成·已支付 ¥80.00」
            view.put("paymentStatus", order.getPaymentStatus() == null ? "UNPAID" : order.getPaymentStatus());
            view.put("paymentStatusName", paymentStatusName(order.getPaymentStatus()));
            view.put("payAmount", order.getPayAmount());
            view.put("payMethod", order.getPayMethod());
            view.put("payTime", order.getPayTime());
            view.put("paid", order.isPaid());
            // 到店签到：前端据此显示「已到店 10:03」或「未签到」，
            // 也是顾客判断自己会不会被扣款的依据
            view.put("checkinTime", order.getCheckinTime());
            view.put("checkedIn", order.isCheckedIn());
            list.add(view);
        }
        return list;
    }

    private String paymentStatusName(String status) {
        if (status == null) {
            return "未支付";
        }
        switch (status) {
            case "PAID": return "已支付";
            case "REFUNDED": return "已退款";
            case "UNPAID": return "未支付";
            default: return "未知";
        }
    }
}
