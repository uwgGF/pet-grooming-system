package com.pet.service;

import com.pet.datastore.DataStore;
import com.pet.entity.AppointOrder;
import com.pet.entity.Payment;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 支付服务
 *
 * 当前是**模拟支付渠道**：调用即成功，生成一个本地交易号，落 payment 表。
 * 真实的微信/支付宝接入只需替换 {@link #charge} 的实现：
 *   1. 下单 → 返回支付链接/二维码给前端；
 *   2. 渠道异步回调 → 校验签名与金额 → 再走 markOrderPaid；
 *   3. 退款走反向接口，把 payment.status 标 REFUNDED。
 * 订单、流水的结构不需要动，因为「支付」这件事已经被隔离在这一个类里。
 */
@Service
public class PaymentService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String MOCK_METHOD = "MOCK";

    private final DataStore dataStore;

    public PaymentService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * 发起扣款，成功返回交易号，失败返回 null。
     *
     * 幂等：同一订单重复调用不会生成第二条支付记录，
     * 而是直接返回已有记录的交易号（自动结算与后台补单可能同时触发）。
     */
    public String charge(int orderId, double amount) {
        String payTime = LocalDateTime.now().format(FMT);

        // ===== 模拟渠道开始 =====
        // 真实接入时把这一段换成「向渠道下单 + 查询支付结果」
        String tradeNo = nextTradeNo();
        Payment payment = new Payment(0, orderId, amount, MOCK_METHOD, "SUCCESS", tradeNo, payTime);
        // ===== 模拟渠道结束 =====

        if (!dataStore.addPayment(payment)) {
            Payment existing = dataStore.getPaymentByOrderId(orderId);
            return existing != null ? existing.getTradeNo() : null;
        }
        return tradeNo;
    }

    /** 支付成功后把订单的支付字段补齐；返回 false 表示订单此前已是已支付 */
    public boolean markPaid(int orderId, double amount) {
        return dataStore.markOrderPaid(orderId, amount, MOCK_METHOD,
                LocalDateTime.now().format(FMT));
    }

    /** 模拟交易号：MOCK + 时间戳 + 6 位随机，够唯一也便于人眼辨认 */
    private String nextTradeNo() {
        return "MOCK" + System.currentTimeMillis()
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
