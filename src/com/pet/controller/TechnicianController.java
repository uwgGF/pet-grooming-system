package com.pet.controller;

import com.pet.service.TechnicianService;
import java.util.Scanner;

/**
 * 技师管理控制层(仅管理员)
 */
public class TechnicianController {
    private final TechnicianService service = new TechnicianService();

    public void manageMenu(Scanner scanner) {
        while (true) {
            System.out.println("\n===== 技师管理 =====");
            System.out.println("1. 查看所有技师");
            System.out.println("2. 新增技师");
            System.out.println("3. 修改在岗状态");
            System.out.println("4. 修改擅长项目");
            System.out.println("0. 返回上级菜单");
            System.out.print("请选择: ");
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": service.listAllTechnicians(); break;
                case "2":
                    System.out.print("请输入技师用户ID: ");
                    int userId = parseInt(scanner.nextLine().trim());
                    if (userId > 0) {
                        System.out.print("请输入擅长项目(多个用逗号分隔): ");
                        String goodAt = scanner.nextLine().trim();
                        service.addTechnician(userId, goodAt);
                    }
                    break;
                case "3":
                    System.out.print("请输入技师ID: ");
                    int techId1 = parseInt(scanner.nextLine().trim());
                    if (techId1 > 0) service.toggleWorkStatus(techId1);
                    break;
                case "4":
                    System.out.print("请输入技师ID: ");
                    int techId2 = parseInt(scanner.nextLine().trim());
                    if (techId2 > 0) {
                        System.out.print("请输入新的擅长项目: ");
                        service.updateGoodAt(techId2, scanner.nextLine().trim());
                    }
                    break;
                case "0": return;
                default: System.out.println("无效选项");
            }
        }
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { System.out.println("请输入有效数字"); return -1; }
    }
}
