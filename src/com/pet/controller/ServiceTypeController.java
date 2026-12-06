package com.pet.controller;

import com.pet.service.ServiceTypeService;
import java.util.Scanner;

/**
 * 洗护分类与项目管理控制层(仅管理员)
 */
public class ServiceTypeController {
    private final ServiceTypeService service = new ServiceTypeService();

    public void manageMenu(Scanner scanner) {
        while (true) {
            System.out.println("\n===== 洗护分类与项目管理 =====");
            System.out.println("1. 洗护分类管理");
            System.out.println("2. 洗护项目管理");
            System.out.println("0. 返回上级菜单");
            System.out.print("请选择: ");
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": typeMenu(scanner); break;
                case "2": itemMenu(scanner); break;
                case "0": return;
                default: System.out.println("无效选项");
            }
        }
    }

    private void typeMenu(Scanner scanner) {
        while (true) {
            System.out.println("\n--- 洗护分类管理 ---");
            System.out.println("1. 查看所有分类");
            System.out.println("2. 新增分类");
            System.out.println("3. 修改分类名称");
            System.out.println("4. 删除分类");
            System.out.println("0. 返回");
            System.out.print("请选择: ");
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": service.listAllTypes(); break;
                case "2":
                    System.out.print("请输入分类名称: ");
                    String name = scanner.nextLine().trim();
                    System.out.print("请输入分类描述(直接回车跳过): ");
                    String desc = scanner.nextLine().trim();
                    service.addType(name, desc.isEmpty() ? null : desc);
                    break;
                case "3":
                    System.out.print("请输入分类ID: ");
                    int id1 = parseInt(scanner.nextLine().trim());
                    if (id1 > 0) {
                        System.out.print("请输入新名称: ");
                        service.updateTypeName(id1, scanner.nextLine().trim());
                    }
                    break;
                case "4":
                    System.out.print("请输入要删除的分类ID: ");
                    int id2 = parseInt(scanner.nextLine().trim());
                    if (id2 > 0) service.deleteType(id2);
                    break;
                case "0": return;
                default: System.out.println("无效选项");
            }
        }
    }

    private void itemMenu(Scanner scanner) {
        while (true) {
            System.out.println("\n--- 洗护项目管理 ---");
            System.out.println("1. 查看所有项目");
            System.out.println("2. 按分类查看项目");
            System.out.println("3. 新增项目");
            System.out.println("4. 修改项目价格");
            System.out.println("5. 修改服务时长");
            System.out.println("6. 上架/下架项目");
            System.out.println("0. 返回");
            System.out.print("请选择: ");
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": service.listAllItems(); break;
                case "2":
                    System.out.print("请输入分类ID: ");
                    int tid = parseInt(scanner.nextLine().trim());
                    if (tid > 0) service.listItemsByType(tid);
                    break;
                case "3":
                    System.out.print("请输入分类ID: ");
                    int typeId = parseInt(scanner.nextLine().trim());
                    System.out.print("请输入项目名称: ");
                    String name = scanner.nextLine().trim();
                    System.out.print("请输入价格(元): ");
                    double price = parseDouble(scanner.nextLine().trim());
                    System.out.print("请输入服务时长(分钟): ");
                    int time = parseInt(scanner.nextLine().trim());
                    if (typeId > 0 && price > 0 && time > 0) {
                        service.addItem(typeId, name, price, time);
                    }
                    break;
                case "4":
                    System.out.print("请输入项目ID: ");
                    int itemId1 = parseInt(scanner.nextLine().trim());
                    System.out.print("请输入新价格(元): ");
                    double newPrice = parseDouble(scanner.nextLine().trim());
                    if (itemId1 > 0 && newPrice > 0) service.updateItemPrice(itemId1, newPrice);
                    break;
                case "5":
                    System.out.print("请输入项目ID: ");
                    int itemId2 = parseInt(scanner.nextLine().trim());
                    System.out.print("请输入新时长(分钟): ");
                    int newTime = parseInt(scanner.nextLine().trim());
                    if (itemId2 > 0 && newTime > 0) service.updateItemServiceTime(itemId2, newTime);
                    break;
                case "6":
                    System.out.print("请输入项目ID: ");
                    int itemId3 = parseInt(scanner.nextLine().trim());
                    if (itemId3 > 0) service.toggleItemSale(itemId3);
                    break;
                case "0": return;
                default: System.out.println("无效选项");
            }
        }
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { System.out.println("请输入有效数字"); return -1; }
    }
    private double parseDouble(String s) {
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { System.out.println("请输入有效数字"); return -1; }
    }
}
