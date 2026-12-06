package com.pet;

import com.pet.service.AppointOrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单自动流转任务
 *
 * 每 20 秒扫一遍未完结订单：到点自动开工、到点自动完工并结算。
 * 为什么不用「请求触发」而用定时任务：
 *   请求触发意味着没人打开页面就永远不结算，而扣款与流水不该依赖有没有人看页面。
 *   列表接口里仍保留一次调用，是为了打开页面时立刻看到最新状态，两者互不冲突
 *   （状态迁移都是条件更新，重复调用不会重复结算）。
 *
 * 抛异常必须兜住：Spring 的定时任务一旦抛未捕获异常，后续执行会被中断。
 */
@Component
public class OrderAutoScheduler {

    private final AppointOrderService orderService;

    public OrderAutoScheduler(AppointOrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(initialDelay = 5000, fixedDelay = 20000)
    public void tick() {
        try {
            orderService.autoAdvanceOrders();
        } catch (Exception e) {
            System.out.println("[自动流转] 本轮执行失败：" + e.getMessage());
        }
    }
}
