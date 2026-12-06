package com.pet;

import com.pet.datastore.DataStore;
import com.pet.entity.User;
import com.pet.support.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 存量明文密码迁移
 *
 * 历史数据里 password 是明文（`123456` 这种），加哈希后老账号会登不进去。
 * 这里在启动时扫一遍：凡是看起来不是 BCrypt 的，就地哈希成 BCrypt。
 *
 * 幂等：已经是 `$2a$` 开头的直接跳过，反复启动不会重复哈希
 * （重复哈希会把已经哈希过的串再哈希一次，用户就永远登不上了，这个必须防）。
 *
 * 用户无感知：登录仍然用原来的明文密码，只是库里变成哈希。
 */
@Component
@Order(1)
public class PasswordMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordMigrationRunner.class);

    private final DataStore dataStore;
    private final PasswordHasher passwordHasher;

    public PasswordMigrationRunner(DataStore dataStore, PasswordHasher passwordHasher) {
        this.dataStore = dataStore;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<User> users = dataStore.getAllUsers();
        int migrated = 0;
        for (User user : users) {
            if (passwordHasher.isHashed(user.getPassword())) {
                continue;
            }
            user.setPassword(passwordHasher.encode(user.getPassword()));
            dataStore.updateUser(user);
            migrated++;
        }
        if (migrated > 0) {
            log.info("已将 {} 个账号的明文密码升级为 BCrypt 哈希", migrated);
        } else if (!users.isEmpty()) {
            log.info("密码均已为 BCrypt 哈希，无需迁移");
        }
    }
}
