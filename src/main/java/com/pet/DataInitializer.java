package com.pet;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.support.PasswordHasher;
import com.pet.support.PasswordPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 演示数据初始化
 *
 * 建表由 schema.sql 完成，这里只负责「库里没人时」灌一份可演示的种子数据。
 * 判断条件是用户表与订单表同时为空，已有数据的环境不会被覆盖，可以反复启动。
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /**
     * 演示账号口令：首次灌数据时随机生成，只写进本机的 config/demo-accounts.txt（已被 .gitignore 排除）
     * 并打印到启动日志，源码与仓库里不保存任何明文口令。
     *
     * 早期版本把 12 位随机口令写死在这里，等于把演示账号的钥匙挂在公开仓库上——
     * 那些口令已经轮换作废，现在的做法是每次空库初始化都生成新的。
     */
    private static final String CRED_FILE = "config/demo-accounts.txt";
    private static final String SYMBOLS = "@#%^+=_-";
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private final SecureRandom random = new SecureRandom();

    /** 生成 12 位口令，保证同时含有大写、小写、数字、符号，满足 PasswordPolicy */
    private String randomPassword() {
        while (true) {
            StringBuilder sb = new StringBuilder();
            sb.append(ALPHABET.charAt(random.nextInt(26)));                 // 大写
            sb.append(ALPHABET.charAt(26 + random.nextInt(26)));            // 小写
            sb.append(ALPHABET.charAt(52 + random.nextInt(10)));            // 数字
            sb.append(SYMBOLS.charAt(random.nextInt(SYMBOLS.length())));    // 符号
            for (int i = 0; i < 8; i++) {
                String pool = ALPHABET + SYMBOLS;
                sb.append(pool.charAt(random.nextInt(pool.length())));
            }
            // 打散，避免前四位固定是「大写+小写+数字+符号」
            char[] chars = sb.toString().toCharArray();
            for (int i = chars.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                char tmp = chars[i];
                chars[i] = chars[j];
                chars[j] = tmp;
            }
            String pwd = new String(chars);
            if (PasswordPolicy.validate(pwd) == null) {
                return pwd;
            }
        }
    }

    /** 把本轮生成的账号口令落到本机文件，方便演示时查；文件不入库 */
    private void writeCredentials(Map<String, String> accounts) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 演示账号口令（首次启动随机生成，本文件不入库）\n");
        sb.append("# 忘记口令时：删掉该用户后重启，或让管理员在后台重置\n\n");
        accounts.forEach((user, pwd) -> sb.append(String.format("%-6s %s%n", user, pwd)));
        try {
            Path path = Paths.get(CRED_FILE);
            Files.createDirectories(path.getParent());
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
            log.info("演示账号口令已写入 {}（该文件不进版本库）", path.toAbsolutePath());
        } catch (Exception e) {
            log.warn("演示账号口令写文件失败（{}），请从上面的日志里抄录", e.getMessage());
        }
    }

    private final DataStore dataStore;
    private final PasswordHasher passwordHasher;

    public DataInitializer(DataStore dataStore, PasswordHasher passwordHasher) {
        this.dataStore = dataStore;
        this.passwordHasher = passwordHasher;
    }

    private User seed(String username, String rawPassword, String realName, String phone, String role) {
        return new User(0, username, passwordHasher.encode(rawPassword), realName, phone, role, "ACTIVE");
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!dataStore.getAllUsers().isEmpty() || dataStore.countTotalOrders() > 0) {
            log.info("已存在业务数据，跳过演示数据初始化");
            return;
        }
        log.info("检测到空库，开始写入演示数据");

        // 种子账号口令现生成现用：源码里不再有明文，仓库被看到也拿不到口令
        Map<String, String> accounts = new LinkedHashMap<>();
        accounts.put("admin", randomPassword());
        accounts.put("user1", randomPassword());
        accounts.put("user2", randomPassword());
        accounts.put("tech1", randomPassword());
        accounts.put("tech2", randomPassword());

        // 种子账号同样走 BCrypt，库里不出现任何明文密码
        User admin = seed("admin", accounts.get("admin"), "管理员", "13800000000", "ADMIN");
        User owner1 = seed("user1", accounts.get("user1"), "张三", "13800000001", "OWNER");
        User owner2 = seed("user2", accounts.get("user2"), "李四", "13800000002", "OWNER");
        User techUser1 = seed("tech1", accounts.get("tech1"), "王师傅", "13800000003", "TECHNICIAN");
        User techUser2 = seed("tech2", accounts.get("tech2"), "李师傅", "13800000004", "TECHNICIAN");
        for (User user : new User[]{admin, owner1, owner2, techUser1, techUser2}) {
            dataStore.addUser(user);
        }
        writeCredentials(accounts);

        ServiceType basic = new ServiceType(0, "基础洗护", "日常清洁护理");
        ServiceType beauty = new ServiceType(0, "美容造型", "专业造型设计");
        ServiceType special = new ServiceType(0, "特殊护理", "药浴、SPA等特殊服务");
        for (ServiceType type : new ServiceType[]{basic, beauty, special}) {
            dataStore.addServiceType(type);
        }

        dataStore.addServiceItem(new ServiceItem(0, basic.getTypeId(), "普通洗澡", 50.0, 60, true));
        dataStore.addServiceItem(new ServiceItem(0, basic.getTypeId(), "精洗护理", 80.0, 90, true));
        dataStore.addServiceItem(new ServiceItem(0, basic.getTypeId(), "牙齿清洁", 70.0, 45, true));
        dataStore.addServiceItem(new ServiceItem(0, basic.getTypeId(), "耳朵清洁", 40.0, 30, true));
        dataStore.addServiceItem(new ServiceItem(0, basic.getTypeId(), "指甲修剪", 30.0, 20, true));
        dataStore.addServiceItem(new ServiceItem(0, beauty.getTypeId(), "标准造型", 120.0, 120, true));
        dataStore.addServiceItem(new ServiceItem(0, beauty.getTypeId(), "创意造型", 200.0, 150, true));
        dataStore.addServiceItem(new ServiceItem(0, beauty.getTypeId(), "毛发护理", 160.0, 100, true));
        dataStore.addServiceItem(new ServiceItem(0, beauty.getTypeId(), "精油按摩", 180.0, 90, true));
        dataStore.addServiceItem(new ServiceItem(0, special.getTypeId(), "药浴护理", 150.0, 90, true));
        dataStore.addServiceItem(new ServiceItem(0, special.getTypeId(), "SPA套餐", 280.0, 120, false));
        dataStore.addServiceItem(new ServiceItem(0, special.getTypeId(), "皮肤调理", 180.0, 80, true));
        dataStore.addServiceItem(new ServiceItem(0, special.getTypeId(), "负离子吹护", 120.0, 60, true));

        dataStore.addTechnician(new Technician(0, techUser1.getUserId(),
                "普通洗澡,精洗护理,标准造型", "ON_DUTY"));
        dataStore.addTechnician(new Technician(0, techUser2.getUserId(),
                "普通洗澡,药浴护理,创意造型", "ON_DUTY"));

        log.info("演示数据写入完成：{} 个用户，{} 个分类，{} 个项目，{} 名技师",
                dataStore.getAllUsers().size(),
                dataStore.getAllServiceTypes().size(),
                dataStore.getAllServiceItems().size(),
                dataStore.getAllTechnicians().size());
    }
}
