package com.pet.controller;

import com.pet.service.StatisticsService;
import java.util.Scanner;

/**
 * 数据统计控制层(仅管理员)
 */
public class StatisticsController {
    private final StatisticsService service = new StatisticsService();

    public void manageMenu(Scanner scanner) {
        while (true) {
            System.out.println("\n===== 数据统计 =====");
            System.out.println("1. 系统数据总览");
            System.out.println("2. 洗护项目预约热度");
            System.out.println("3. 技师服务单量统计");
            System.out.println("4. 分类营收统计");
            System.out.println("0. 返回上级菜单");
            System.out.print("请选择: ");
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": service.overview(); break;
                case "2": service.itemPopularity(); break;
                case "3": service.techMonthlyStats(); break;
                case "4": service.revenueByType(); break;
                case "0": return;
                default: System.out.println("无效选项");
            }
        }
    }
}
