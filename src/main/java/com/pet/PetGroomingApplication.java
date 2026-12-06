package com.pet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 线上宠物洗护预约服务系统 —— Spring Boot 入口
 *
 * 启动后自动完成：HikariCP 连接池初始化 → 执行 schema.sql 建表 → 空库时写入演示数据
 * → 内嵌 Tomcat 监听 8888 端口。
 */
@SpringBootApplication
public class PetGroomingApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetGroomingApplication.class, args);
    }
}
