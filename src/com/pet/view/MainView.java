package com.pet.view;

import com.pet.controller.*;
import com.pet.datastore.DataStore;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.ServiceTypeService;
import com.pet.service.TechnicianService;
import com.pet.service.UserService;
import java.util.Scanner;
import static com.pet.view.ConsoleUtils.*;

/**
 * 主视图层
 * 负责所有人机交互输入输出、菜单展示、角色页面跳转
 */
public class MainView {
    private final Scanner scanner = new Scanner(System.in);
    private final UserController userController = new UserController();
    private final ServiceTypeController serviceTypeController = new ServiceTypeController();
    private final TechnicianController technicianController = new TechnicianController();
    private final AppointOrderController orderController = new AppointOrderController();
    private final StatisticsController statisticsController = new StatisticsController();
    private final ServiceTypeService serviceTypeService = new ServiceTypeService();
    private final TechnicianService technicianService = new TechnicianService();

    /** 系统启动入口 */
    public void start() {
        DataStore.initDatabase();
        printBanner();

        while (true) {
            System.out.println(LINE_DOUBLE);
            System.out.println(menuItem("1", "登  录"));
            System.out.println(menuItem("2", "注  册"));
            System.out.println(LINE_DOUBLE);
            System.out.println(menuItem("0", "退出系统"));
            System.out.println();
            System.out.print(prompt("请选择操作: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": doLogin(); break;
                case "2": userController.register(scanner); break;
                case "0":
                    blankLine();
                    System.out.println(success("  感谢使用，再见！"));
                    scanner.close();
                    return;
                default:
                    System.out.println(error("  无效选项，请重新选择"));
            }
        }
    }

    /** 登录处理 */
    private void doLogin() {
        blankLine();
        System.out.println(title("用户登录"));
        smallDivider();
        User user = userController.login(scanner);
        if (user == null) return;
        blankLine();
        System.out.println(success("  登录成功！欢迎回来, " + highlight(user.getRealName())
                + "  角色: " + roleTag(user.getRole())));
        cardDivider();

        switch (user.getRole()) {
            case "OWNER": ownerMenu(user); break;
            case "TECHNICIAN": technicianMenu(user); break;
            case "ADMIN": adminMenu(user); break;
        }
    }

    // ==================== 宠主菜单 ====================
    private void ownerMenu(User user) {
        while (true) {
            blankLine();
            System.out.println(BOLD + PURPLE + "  ─────────────────────────────┐" + RESET);
            System.out.println(BOLD + PURPLE + "  │       宠 主 服 务 中 心      │" + RESET);
            System.out.println(BOLD + PURPLE + "  └─────────────────────────────┘" + RESET);
            System.out.println(LINE);
            System.out.println(menuItem("1", "浏览可预约项目"));
            System.out.println(menuItem("2", "查看技师信息"));
            System.out.println(menuItem("3", "提交预约"));
            System.out.println(menuItem("4", "我的预约记录"));
            System.out.println(menuItem("5", "取消预约"));
            System.out.println(menuItem("6", "个人信息"));
            System.out.println(menuItem("7", "修改密码"));
            System.out.println(LINE);
            System.out.println(menuItem("0", "退出登录"));
            System.out.println();
            System.out.print(prompt("请选择: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": serviceTypeService.listOnSaleItems(); break;
                case "2": technicianService.listOnDutyTechnicians(); break;
                case "3": orderController.createOrder(scanner, user.getUserId()); break;
                case "4": orderController.listMyOrders(user.getUserId()); break;
                case "5": orderController.cancelOrder(scanner, user.getUserId()); break;
                case "6":
                    userController.viewProfile(user.getUserId());
                    System.out.print(prompt("是否修改信息? (y/n): "));
                    if ("y".equalsIgnoreCase(scanner.nextLine().trim())) {
                        userController.updateProfile(scanner, user.getUserId());
                    }
                    break;
                case "7": userController.changePassword(scanner, user.getUserId()); break;
                case "0":
                    System.out.println(warn("  已退出登录"));
                    return;
                default: System.out.println(error("  无效选项"));
            }
        }
    }

    // ==================== 技师菜单 ====================
    private void technicianMenu(User user) {
        Technician tech = DataStore.getTechnicianByUserId(user.getUserId());
        if (tech == null) {
            System.out.println(error("  您尚未关联技师信息，请联系管理员"));
            return;
        }
        while (true) {
            blankLine();
            System.out.println(BOLD + BLUE + "  ┌─────────────────────────────" + RESET);
            System.out.println(BOLD + BLUE + "  │       技 师 工 作 台        │" + RESET);
            System.out.println(BOLD + BLUE + "  └─────────────────────────────┘" + RESET);
            System.out.println(LINE);
            System.out.println(menuItem("1", "查看待接单预约"));
            System.out.println(menuItem("2", "接收预约"));
            System.out.println(menuItem("3", "标记服务完成"));
            System.out.println(menuItem("4", "历史服务台账"));
            System.out.println(menuItem("5", "个人信息"));
            System.out.println(menuItem("6", "修改密码"));
            System.out.println(LINE);
            System.out.println(menuItem("0", "退出登录"));
            System.out.println();
            System.out.print(prompt("请选择: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": orderController.listPendingOrders(tech.getTechId()); break;
                case "2": orderController.acceptOrder(scanner, tech.getTechId()); break;
                case "3": orderController.completeOrder(scanner, tech.getTechId()); break;
                case "4": orderController.listTechHistory(tech.getTechId()); break;
                case "5":
                    userController.viewProfile(user.getUserId());
                    System.out.print(prompt("是否修改信息? (y/n): "));
                    if ("y".equalsIgnoreCase(scanner.nextLine().trim())) {
                        userController.updateProfile(scanner, user.getUserId());
                    }
                    break;
                case "6": userController.changePassword(scanner, user.getUserId()); break;
                case "0":
                    System.out.println(warn("  已退出登录"));
                    return;
                default: System.out.println(error("  无效选项"));
            }
        }
    }

    // ==================== 管理员菜单 ====================
    private void adminMenu(User user) {
        while (true) {
            blankLine();
            System.out.println(BOLD + RED + "  ┌─────────────────────────────┐" + RESET);
            System.out.println(BOLD + RED + "  │      管 理 员 控 制 台      │" + RESET);
            System.out.println(BOLD + RED + "  └─────────────────────────────┘" + RESET);
            System.out.println(LINE);
            System.out.println(menuItem("1", "用户管理"));
            System.out.println(menuItem("2", "洗护分类与项目管理"));
            System.out.println(menuItem("3", "技师管理"));
            System.out.println(menuItem("4", "预约订单管理"));
            System.out.println(menuItem("5", "数据统计"));
            System.out.println(menuItem("6", "个人信息"));
            System.out.println(menuItem("7", "修改密码"));
            System.out.println(LINE);
            System.out.println(menuItem("0", "退出登录"));
            System.out.println();
            System.out.print(prompt("请选择: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": userManageMenu(); break;
                case "2": serviceTypeController.manageMenu(scanner); break;
                case "3": technicianController.manageMenu(scanner); break;
                case "4": orderManageMenu(); break;
                case "5": statisticsController.manageMenu(scanner); break;
                case "6":
                    userController.viewProfile(user.getUserId());
                    System.out.print(prompt("是否修改信息? (y/n): "));
                    if ("y".equalsIgnoreCase(scanner.nextLine().trim())) {
                        userController.updateProfile(scanner, user.getUserId());
                    }
                    break;
                case "7": userController.changePassword(scanner, user.getUserId()); break;
                case "0":
                    System.out.println(warn("  已退出登录"));
                    return;
                default: System.out.println(error("  无效选项"));
            }
        }
    }

    /** 管理员-用户管理子菜单 */
    private void userManageMenu() {
        while (true) {
            blankLine();
            System.out.println(title("用户管理"));
            smallDivider();
            System.out.println(menuItem("1", "查看所有用户"));
            System.out.println(menuItem("2", "启用/禁用账号"));
            System.out.println(menuItem("3", "重置用户密码"));
            smallDivider();
            System.out.println(menuItem("0", "返回"));
            System.out.println();
            System.out.print(prompt("请选择: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": new com.pet.service.UserService().listAllUsers(); break;
                case "2":
                    System.out.print(prompt("请输入用户ID: "));
                    int uid = parseInt(scanner.nextLine().trim());
                    if (uid > 0) new com.pet.service.UserService().toggleUserStatus(uid);
                    break;
                case "3": userController.adminResetPassword(scanner); break;
                case "0": return;
                default: System.out.println(error("  无效选项"));
            }
        }
    }

    /** 管理员-订单管理子菜单 */
    private void orderManageMenu() {
        while (true) {
            blankLine();
            System.out.println(title("订单管理"));
            smallDivider();
            System.out.println(menuItem("1", "查看所有订单"));
            System.out.println(menuItem("2", "修改订单状态"));
            System.out.println(menuItem("3", "条件筛选订单"));
            smallDivider();
            System.out.println(menuItem("0", "返回"));
            System.out.println();
            System.out.print(prompt("请选择: "));
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1": orderController.listAllOrders(); break;
                case "2": orderController.updateOrderStatus(scanner); break;
                case "3": orderController.filterOrders(scanner); break;
                case "0": return;
                default: System.out.println(error("  无效选项"));
            }
        }
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { System.out.println(error("  请输入有效数字")); return -1; }
    }
}
