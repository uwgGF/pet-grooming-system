package com.pet.service;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import java.util.Map;
import static com.pet.view.ConsoleUtils.*;

/**
 * 数据统计业务逻辑层(仅管理员操作)
 */
public class StatisticsService {

    /** 系统总览统计 */
    public void overview() {
        int total = DataStore.countTotalOrders();
        int completed = DataStore.countCompletedOrders();
        int cancelled = DataStore.countCancelledOrders();
        int pending = total - completed - cancelled;
        double revenue = DataStore.getTotalRevenue();

        blankLine();
        System.out.println(title("系统数据总览"));
        cardDivider();
        System.out.println(listItem(tag("总预约订单数: ", highlight(String.valueOf(total)))));
        System.out.println(listItem(tag("待接单订单数: ", highlight(String.valueOf(pending)))));
        System.out.println(listItem(tag("已完成订单数: ", highlight(String.valueOf(completed)))));
        System.out.println(listItem(tag("已取消订单数: ", highlight(String.valueOf(cancelled)))));
        System.out.println(listItem(tag("总营收:       ", highlight(revenue + "元"))));
        cardDivider();
    }

    /** 各洗护项目预约热度统计 */
    public void itemPopularity() {
        Map<Integer, Integer> popularity = DataStore.getItemPopularity();
        if (popularity.isEmpty()) {
            System.out.println(warn("  暂无预约数据"));
            return;
        }
        blankLine();
        System.out.println(title("洗护项目预约热度"));
        cardDivider();
        for (Map.Entry<Integer, Integer> entry : popularity.entrySet()) {
            ServiceItem item = DataStore.getServiceItemById(entry.getKey());
            String itemName = item != null ? item.getItemName() : "未知项目";
            System.out.println(listItem(itemName + ": " + highlight(entry.getValue() + " 次预约")));
        }
        cardDivider();
    }

    /** 技师个人月度服务单量统计 */
    public void techMonthlyStats() {
        Map<Integer, Integer> stats = DataStore.getTechMonthlyStats();
        if (stats.isEmpty()) {
            System.out.println(warn("  暂无服务数据"));
            return;
        }
        blankLine();
        System.out.println(title("技师服务单量统计"));
        cardDivider();
        for (Map.Entry<Integer, Integer> entry : stats.entrySet()) {
            Technician tech = DataStore.getTechnicianById(entry.getKey());
            String techName = "未知";
            if (tech != null) {
                User user = DataStore.getUserById(tech.getUserId());
                techName = user != null ? user.getRealName() : "未知";
            }
            System.out.println(listItem(techName + ": " + highlight(entry.getValue() + " 单")));
        }
        cardDivider();
    }

    /** 按洗护分类统计营收 */
    public void revenueByType() {
        Map<String, Double> revenue = DataStore.getRevenueByType();
        if (revenue.isEmpty()) {
            System.out.println(warn("  暂无营收数据"));
            return;
        }
        blankLine();
        System.out.println(title("分类营收统计"));
        cardDivider();
        for (Map.Entry<String, Double> entry : revenue.entrySet()) {
            System.out.println(listItem(entry.getKey() + ": " + highlight(entry.getValue() + "元")));
        }
        cardDivider();
    }
}
