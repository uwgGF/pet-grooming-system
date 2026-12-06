package com.pet.service;

import com.pet.datastore.DataStore;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.support.MsgUtils;
import com.pet.support.PasswordHasher;
import com.pet.support.PasswordPolicy;
import java.util.List;
import static com.pet.support.MsgUtils.*;

/**
 * 用户业务逻辑层
 * 处理注册、登录、角色校验、账号管理等业务
 */
@Service
public class UserService {

    /** 数据访问层由 Spring 注入，业务代码只依赖其方法语义 */
    private final DataStore dataStore;

    /** 密码一律经这里哈希，业务层不出现明文落库 */
    private final PasswordHasher passwordHasher;

    /** 与建表语句保持一致的长度上限（users 表 varchar(50)/(50)/(20)），密码长度见 PasswordPolicy */
    private static final int USERNAME_MAX = 50;
    private static final int NAME_MAX = 50;

    public UserService(DataStore dataStore, PasswordHasher passwordHasher) {
        this.dataStore = dataStore;
        this.passwordHasher = passwordHasher;
    }

    /**
     * 用户注册
     * @return 注册成功返回用户对象，失败返回null
     */
    public User register(String username, String password, String realName, String phone, String role) {
        if (username == null || username.trim().isEmpty()) {
            System.out.println(error("  账号不能为空"));
            return null;
        }
        if (password == null || password.trim().isEmpty()) {
            System.out.println(error("  密码不能为空"));
            return null;
        }
        // 长度上限对齐建表语句，超长不该让数据库抛异常变成 500
        if (username.trim().length() > USERNAME_MAX) {
            System.out.println(error("  账号最多 " + USERNAME_MAX + " 个字符"));
            return null;
        }
        // 复杂度规则与控制器层同源：即使有人绕过接口层直接调 service，这里也拦得住
        String passwordRuleViolation = PasswordPolicy.validate(password);
        if (passwordRuleViolation != null) {
            System.out.println(error("  " + passwordRuleViolation));
            return null;
        }
        if (realName != null && realName.trim().length() > NAME_MAX) {
            System.out.println(error("  姓名最多 " + NAME_MAX + " 个字符"));
            return null;
        }
        if (dataStore.getUserByUsername(username) != null) {
            System.out.println(error("  该账号已被注册，请更换账号"));
            return null;
        }
        User user = new User(0, username.trim(), passwordHasher.encode(password),
                realName != null ? realName.trim() : "",
                phone != null ? phone.trim() : "", role, "ACTIVE");
        try {
            dataStore.addUser(user);
        } catch (DuplicateKeyException e) {
            // 上面的查询与插入之间有窗口：两个请求同时注册同一账号时，
            // 只会有 1 个插入成功，另一个在这里被唯一索引拦住
            System.out.println(error("  该账号已被注册，请更换账号"));
            return null;
        } catch (DataIntegrityViolationException e) {
            System.out.println(error("  注册信息不符合字段长度限制"));
            return null;
        }
        System.out.println(success("  注册成功！您的用户ID: " + user.getUserId()));
        return user;
    }

    /**
     * 用户登录
     * @return 登录成功返回用户对象，失败返回null
     */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            System.out.println(error("  请输入账号"));
            return null;
        }
        if (password == null || password.trim().isEmpty()) {
            System.out.println(error("  请输入密码"));
            return null;
        }
        User user = dataStore.getUserByUsername(username.trim());
        if (user == null) {
            System.out.println(error("  账号不存在"));
            return null;
        }
        if (!passwordHasher.matches(password, user.getPassword())) {
            System.out.println(error("  密码错误"));
            return null;
        }
        // 老数据是明文存的：登录成功后立刻就地升级为哈希，用户无感
        if (!passwordHasher.isHashed(user.getPassword())) {
            user.setPassword(passwordHasher.encode(password));
            dataStore.updateUser(user);
            System.out.println(warn("  该账号密码已升级为 BCrypt 哈希存储"));
        }
        if ("DISABLED".equals(user.getStatus())) {
            System.out.println(error("  该账号已被禁用，请联系管理员"));
            return null;
        }
        return user;
    }

    /** 查看个人信息 */
    public void viewProfile(int userId) {
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println(error("  用户不存在"));
            return;
        }
        blankLine();
        System.out.println(title("个人信息"));
        cardDivider();
        System.out.println(listItem(tag("用户ID:   ", String.valueOf(user.getUserId()))));
        System.out.println(listItem(tag("登录账号: ", user.getUsername())));
        System.out.println(listItem(tag("真实姓名: ", user.getRealName())));
        System.out.println(listItem(tag("联系电话: ", user.getPhone())));
        System.out.println(listItem(tag("角    色: ", "") + roleTag(user.getRole())));
        System.out.println(listItem(tag("账号状态: ", "") + statusTag(user.getStatus())));
        cardDivider();
    }

    /** 修改个人信息 */
    public void updateProfile(int userId, String realName, String phone) {
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println("用户不存在");
            return;
        }
        if (realName != null && !realName.trim().isEmpty()) {
            user.setRealName(realName.trim());
        }
        if (phone != null && !phone.trim().isEmpty()) {
            user.setPhone(phone.trim());
        }
        dataStore.updateUser(user);
        System.out.println(success("  个人信息修改成功"));
    }

    /** 修改密码 */
    public boolean changePassword(int userId, String oldPassword, String newPassword) {
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println(error("  用户不存在"));
            return false;
        }
        if (!passwordHasher.matches(oldPassword, user.getPassword())) {
            System.out.println(error("  原密码输入错误"));
            return false;
        }
        if (newPassword == null || newPassword.trim().isEmpty()) {
            System.out.println(error("  新密码不能为空"));
            return false;
        }
        String passwordRuleViolation = PasswordPolicy.validate(newPassword);
        if (passwordRuleViolation != null) {
            System.out.println(error("  " + passwordRuleViolation));
            return false;
        }
        user.setPassword(passwordHasher.encode(newPassword));
        dataStore.updateUser(user);
        System.out.println(success("  密码修改成功，请牢记新密码"));
        return true;
    }

    /** 管理员重置任意用户密码（无需原密码） */
    public boolean adminResetPassword(int targetUserId, String newPassword) {
        User user = dataStore.getUserById(targetUserId);
        if (user == null) {
            System.out.println(error("  目标用户不存在"));
            return false;
        }
        if (newPassword == null || newPassword.trim().isEmpty()) {
            System.out.println(error("  新密码不能为空"));
            return false;
        }
        String passwordRuleViolation = PasswordPolicy.validate(newPassword);
        if (passwordRuleViolation != null) {
            System.out.println(error("  " + passwordRuleViolation));
            return false;
        }
        user.setPassword(passwordHasher.encode(newPassword));
        dataStore.updateUser(user);
        System.out.println(success("  用户 " + highlight(user.getUsername()) + " 的密码已重置"));
        return true;
    }

    /** 获取角色中文名 */
    public static String getRoleName(String role) {
        switch (role) {
            case "OWNER": return "宠主";
            case "TECHNICIAN": return "洗护技师";
            case "ADMIN": return "门店管理员";
            default: return "未知";
        }
    }

    // ==================== 管理员操作 ====================

    /** 查看所有用户 */
    public void listAllUsers() {
        List<User> users = dataStore.getAllUsers();
        if (users.isEmpty()) {
            System.out.println(warn("  暂无用户数据"));
            return;
        }
        blankLine();
        System.out.println(title("全部用户列表"));
        cardDivider();
        for (User u : users) {
            System.out.println(listItem("ID:" + highlight(String.valueOf(u.getUserId()))
                    + "  账号:" + u.getUsername()
                    + "  姓名:" + u.getRealName()
                    + "  角色:" + roleTag(u.getRole())
                    + "  状态:" + statusTag(u.getStatus())));
            smallDivider();
        }
    }

    /** 启用/禁用账号 */
    public void toggleUserStatus(int userId) {
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println("用户不存在");
            return;
        }
        if ("ADMIN".equals(user.getRole())) {
            System.out.println(error("  不能禁用管理员账号"));
            return;
        }
        if ("ACTIVE".equals(user.getStatus())) {
            user.setStatus("DISABLED");
            System.out.println(warn("  已禁用账号: " + highlight(user.getUsername())));
        } else {
            user.setStatus("ACTIVE");
            System.out.println(success("  已启用账号: " + highlight(user.getUsername())));
        }
        dataStore.updateUser(user);
    }
}
