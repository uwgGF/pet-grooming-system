package com.pet.entity;

/**
 * 支付记录实体类
 *
 * 模拟支付与真实渠道共用：
 *   - method = MOCK 时 trade_no 由本地生成；
 *   - 接入微信/支付宝后，trade_no 换成渠道返回的流水号，其余字段不变。
 * order_id 上有唯一索引，一张订单最多一条支付成功记录。
 */
public class Payment {
    private int payId;
    private int orderId;
    private double amount;
    private String method;   // MOCK/WECHAT/ALIPAY
    private String status;   // SUCCESS/FAILED/REFUNDED
    private String tradeNo;  // 交易号
    private String payTime;

    public Payment() {}

    public Payment(int payId, int orderId, double amount, String method,
                   String status, String tradeNo, String payTime) {
        this.payId = payId;
        this.orderId = orderId;
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.tradeNo = tradeNo;
        this.payTime = payTime;
    }

    public int getPayId() { return payId; }
    public void setPayId(int payId) { this.payId = payId; }
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTradeNo() { return tradeNo; }
    public void setTradeNo(String tradeNo) { this.tradeNo = tradeNo; }
    public String getPayTime() { return payTime; }
    public void setPayTime(String payTime) { this.payTime = payTime; }

    @Override
    public String toString() {
        return "Payment{" +
                "payId=" + payId +
                ", orderId=" + orderId +
                ", amount=" + amount +
                ", method='" + method + '\'' +
                ", status='" + status + '\'' +
                ", tradeNo='" + tradeNo + '\'' +
                '}';
    }
}
