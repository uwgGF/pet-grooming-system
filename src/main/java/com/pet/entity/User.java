package com.pet.entity;

/**
 * 用户实体类
 * 对应内存模拟用户表
 */
public class User {
    private int userId;       // 自增主键
    private String username;  // 登录账号
    private String password;  // 密码
    private String realName;  // 真实姓名
    private String phone;     // 联系电话
    private String role;      // 角色: OWNER/TECHNICIAN/ADMIN
    private String status;    // 账号状态: ACTIVE/DISABLED

    public User() {}

    public User(int userId, String username, String password, String realName, String phone, String role, String status) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.realName = realName;
        this.phone = phone;
        this.role = role;
        this.status = status;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        // 密码不进日志：实体一旦被打进日志/异常堆栈，就等于把凭据写进了文件
        return "User{" +
                "userId=" + userId +
                ", username='" + username + '\'' +
                ", password='***'" +
                ", realName='" + realName + '\'' +
                ", phone='" + phone + '\'' +
                ", role='" + role + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
