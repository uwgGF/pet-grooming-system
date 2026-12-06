package com.pet;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.support.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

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
     * 演示账号口令：12 位随机生成，含大小写字母、数字、符号，符合 PasswordPolicy。
     *
     * 落在源码里只因为这是课程演示项目、库里每次重建都要能直接登录；
     * 真实部署应改为从环境变量或密钥管理读取，并要求首次登录后强制改密。
     */
    private static final String PWD_ADMIN = "<removed>";
    private static final String PWD_USER1 = "<removed>";
    private static final String PWD_USER2 = "<removed>";
    private static final String PWD_TECH1 = "<removed>";
    private static final String PWD_TECH2 = "<removed>";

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

        // 种子账号同样走 BCrypt，库里不出现任何明文密码
        User admin = seed("admin", PWD_ADMIN, "管理员", "13800000000", "ADMIN");
        User owner1 = seed("user1", PWD_USER1, "张三", "13800000001", "OWNER");
        User owner2 = seed("user2", PWD_USER2, "李四", "13800000002", "OWNER");
        User techUser1 = seed("tech1", PWD_TECH1, "王师傅", "13800000003", "TECHNICIAN");
        User techUser2 = seed("tech2", PWD_TECH2, "李师傅", "13800000004", "TECHNICIAN");
        for (User user : new User[]{admin, owner1, owner2, techUser1, techUser2}) {
            dataStore.addUser(user);
        }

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
