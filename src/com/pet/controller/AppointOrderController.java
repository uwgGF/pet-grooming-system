package com.pet.controller;

import com.pet.service.AppointOrderService;
import java.util.Scanner;

/**
 * 预约订单控制层
 */
public class AppointOrderController {
    private final AppointOrderService service = new AppointOrderService();

    // ==================== 宠主端 ====================

    /** 宠主提交预约 */
    public void createOrder(Scanner scanner, int userId) {
        System.out.println("===== 提交预约 =====");
        System.out.print("请输入技师ID: ");
        int techId = parseInt(scanner.nextLine().trim());
        System.out.print("请输入洗护项目ID: ");
        int itemId = parseInt(scanner.nextLine().trim());
        System.out.print("请输入预约日期(如2026-07-01): ");
        String date = scanner.nextLine().trim();
        System.out.print("请输入预约时段(如09:00-10:00): ");
        String slot = scanner.nextLine().trim();
        if (techId > 0 && itemId > 0) {
            service.createOrder(userId, techId, itemId, date, slot);
        }
    }

    /** 宠主查看我的预约 */
    public void listMyOrders(int userId) {
        service.listMyOrders(userId);
    }

    /** 宠主取消预约 */
    public void cancelOrder(Scanner scanner, int userId) {
        System.out.print("请输入要取消的订单ID: ");
        int orderId = parseInt(scanner.nextLine().trim());
        if (orderId > 0) service.cancelOrder(userId, orderId);
    }

    // ==================== 技师端 ====================

    /** 技师查看待接单 */
    public void listPendingOrders(int techId) {
        service.listPendingOrders(techId);
    }

    /** 技师接单 */
    public void acceptOrder(Scanner scanner, int techId) {
        System.out.print("请输入要接单的订单ID: ");
        int orderId = parseInt(scanner.nextLine().trim());
        if (orderId > 0) service.acceptOrder(techId, orderId);
    }

    /** 技师完成服务 */
    public void completeOrder(Scanner scanner, int techId) {
        System.out.print("请输入要完成的订单ID: ");
        int orderId = parseInt(scanner.nextLine().trim());
        if (orderId > 0) service.completeOrder(techId, orderId);
    }

    /** 技师查看历史台账 */
    public void listTechHistory(int techId) {
        service.listTechHistory(techId);
    }

    // ==================== 管理员端 ====================

    /** 管理员查看所有订单 */
    public void listAllOrders() {
        service.listAllOrders();
    }

    /** 管理员修改订单状态 */
    public void updateOrderStatus(Scanner scanner) {
        System.out.print("请输入订单ID: ");
        int orderId = parseInt(scanner.nextLine().trim());
        if (orderId <= 0) return;
        System.out.print("请输入新状态(1-待接单 2-服务中 3-已完成 4-已取消): ");
        String input = scanner.nextLine().trim();
        String status;
        switch (input) {
            case "1": status = "PENDING"; break;
            case "2": status = "IN_SERVICE"; break;
            case "3": status = "COMPLETED"; break;
            case "4": status = "CANCELLED"; break;
            default: System.out.println("无效状态"); return;
        }
        service.updateOrderStatus(orderId, status);
    }

    /** 管理员筛选订单 */
    public void filterOrders(Scanner scanner) {
        System.out.println("===== 订单筛选 =====");
        System.out.print("按用户ID筛选(直接回车跳过): ");
        String uidStr = scanner.nextLine().trim();
        Integer userId = uidStr.isEmpty() ? null : parseInt(uidStr);
        System.out.print("按技师ID筛选(直接回车跳过): ");
        String tidStr = scanner.nextLine().trim();
        Integer techId = tidStr.isEmpty() ? null : parseInt(tidStr);
        System.out.print("按状态筛选(1-待接单 2-服务中 3-已完成 4-已取消, 直接回车跳过): ");
        String statusInput = scanner.nextLine().trim();
        String status = null;
        switch (statusInput) {
            case "1": status = "PENDING"; break;
            case "2": status = "IN_SERVICE"; break;
            case "3": status = "COMPLETED"; break;
            case "4": status = "CANCELLED"; break;
        }
        service.filterOrders(userId != null && userId > 0 ? userId : null,
                techId != null && techId > 0 ? techId : null, status);
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { System.out.println("请输入有效数字"); return -1; }
    }
}
