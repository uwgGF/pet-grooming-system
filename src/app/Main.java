package app;

import com.pet.view.MainView;

/**
 * 线上宠物洗护预约服务系统 - 程序入口
 * 纯Java SE控制台程序，内存数据存储，五层架构
 */
public class Main {
    public static void main(String[] args) {
        MainView mainView = new MainView();
        mainView.start();
    }
}
