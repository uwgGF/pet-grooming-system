package com.pet.web;

/**
 * Web版入口类
 * 启动后通过浏览器访问 http://localhost:8888
 */
public class
WebMain {
    public static void main(String[] args) {
        try {
            PetGroomingServer server = new PetGroomingServer();
            server.start(8888);
            System.out.println("按 Ctrl+C 停止服务器...");
        } catch (Exception e) {
            System.err.println("启动失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
