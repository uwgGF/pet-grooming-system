package com.pet.support;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 密码哈希
 *
 * 为什么不存明文：数据库、备份文件、`config/db.properties`、导出脚本任意一处泄露，
 * 明文密码就等于把所有人的账号一起交出去；而且用户会在别处复用同一个密码。
 *
 * 为什么用 BCrypt 而不是 MD5/SHA：
 *   1) 自带随机盐，同样的密码每次哈希结果都不同，撞库表和彩虹表直接失效；
 *   2) 计算成本可调（cost=10 约 100ms/次），暴力枚举的成本被抬高几个数量级；
 *      MD5 每秒能算上亿次，加盐也挡不住。
 *
 * 兼容旧数据：历史上密码是明文存的，这里用 isHashed 判断，
 * 明文老账号在首次登录成功时会被就地升级成哈希（见 UserService.login）。
 */
@Component
public class PasswordHasher {

    /** cost=10：单次约 50~100ms，登录体验无感，暴力破解成本足够 */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    /** 生成哈希（60 字符，正好放进 password VARCHAR(64)） */
    public String encode(String rawPassword) {
        if (rawPassword == null) {
            return null;
        }
        return encoder.encode(rawPassword.trim());
    }

    /**
     * 校验密码
     *
     * 已哈希的走 matches；仍是明文的走等值比较（兼容老数据）。
     * 这里刻意不抛异常、不打印明文，避免密码进日志。
     */
    public boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || stored == null) {
            return false;
        }
        if (isHashed(stored)) {
            try {
                return encoder.matches(rawPassword.trim(), stored);
            } catch (IllegalArgumentException e) {
                // 哈希串被截断/改坏时 BCrypt 会抛异常，这里按「密码不符」处理，
                // 不让一个脏字段把登录接口变成 500
                return false;
            }
        }
        return stored.equals(rawPassword.trim());
    }

    /** 是否已经是 BCrypt 哈希（$2a$ / $2b$ / $2y$ 开头） */
    public boolean isHashed(String value) {
        return value != null
                && (value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$"))
                && value.length() == 60;
    }
}
