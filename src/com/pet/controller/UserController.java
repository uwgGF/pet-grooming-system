package com.pet.controller;

import com.pet.entity.User;
import com.pet.service.UserService;
import java.util.Scanner;

/**
 * 用户控制层
 * 接收视图参数，调用UserService处理业务
 */
public class UserController {
    private final UserService userService = new UserService();

    /** 注册 */
    public void register(Scanner scanner) {
        System.out.println("===== 用户注册 =====");
        System.out.print("请输入账号: ");
        String username = scanner.nextLine().trim();
        System.out.print("请输入密码: ");
        String password = scanner.nextLine().trim();
        System.out.print("请输入真实姓名: ");
        String realName = scanner.nextLine().trim();
        System.out.print("请输入联系电话: ");
        String phone = scanner.nextLine().trim();
        System.out.print("请选择角色(1-宠主 2-技师 3-管理员): ");
        String roleInput = scanner.nextLine().trim();
        String role;
        switch (roleInput) {
            case "1": role = "OWNER"; break;
            case "2": role = "TECHNICIAN"; break;
            case "3": role = "ADMIN"; break;
            default:
                System.out.println("无效角色选择，默认注册为宠主");
                role = "OWNER";
        }
        User user = userService.register(username, password, realName, phone, role);
        if (user != null) {
            System.out.println("注册成功！您的用户ID: " + user.getUserId());
        }
    }

    /** 登录 */
    public User login(Scanner scanner) {
        System.out.println("===== 用户登录 =====");
        System.out.print("请输入账号: ");
        String username = scanner.nextLine().trim();
        System.out.print("请输入密码: ");
        String password = scanner.nextLine().trim();
        return userService.login(username, password);
    }

    /** 查看个人信息 */
    public void viewProfile(int userId) {
        userService.viewProfile(userId);
    }

    /** 修改个人信息 */
    public void updateProfile(Scanner scanner, int userId) {
        System.out.println("===== 修改个人信息 =====");
        System.out.print("请输入新的真实姓名(直接回车跳过): ");
        String realName = scanner.nextLine().trim();
        System.out.print("请输入新的联系电话(直接回车跳过): ");
        String phone = scanner.nextLine().trim();
        userService.updateProfile(userId,
                realName.isEmpty() ? null : realName,
                phone.isEmpty() ? null : phone);
    }

    /** 修改密码 */
    public void changePassword(Scanner scanner, int userId) {
        System.out.println("===== 修改密码 =====");
        System.out.print("请输入原密码: ");
        String oldPassword = scanner.nextLine().trim();
        System.out.print("请输入新密码: ");
        String newPassword = scanner.nextLine().trim();
        System.out.print("请再次确认新密码: ");
        String confirmPassword = scanner.nextLine().trim();
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("  两次输入的新密码不一致，已取消修改");
            return;
        }
        userService.changePassword(userId, oldPassword, newPassword);
    }

    /** 管理员重置任意用户密码 */
    public void adminResetPassword(Scanner scanner) {
        System.out.println("===== 重置用户密码 =====");
        System.out.print("请输入目标用户ID: ");
        String idInput = scanner.nextLine().trim();
        int targetUserId;
        try { targetUserId = Integer.parseInt(idInput); } catch (NumberFormatException e) {
            System.out.println("  无效的用户ID"); return;
        }
        System.out.print("请输入新密码: ");
        String newPassword = scanner.nextLine().trim();
        System.out.print("请再次确认新密码: ");
        String confirmPassword = scanner.nextLine().trim();
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("  两次输入的新密码不一致，已取消修改");
            return;
        }
        userService.adminResetPassword(targetUserId, newPassword);
    }
}
