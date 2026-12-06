package com.pet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 线上宠物洗护预约服务系统 —— Spring Boot 入口
 *
 * 启动后自动完成：HikariCP 连接池初始化 → 执行 schema.sql 建表 → 空库时写入演示数据
 * → 内嵌 Tomcat 监听 8888 端口。
 *
 * @EnableScheduling 让订单自动流转任务（到点开工 / 到点完工并结算）跑起来。
 */
@SpringBootApplication
@EnableScheduling
public class PetGroomingApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetGroomingApplication.class, args);
    }
}
