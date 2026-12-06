package com.pet.entity;

/**
 * 服务流水实体类
 * 对应内存模拟服务流水表
 */
public class ServiceLog {
    private int logId;        // 主键
    private int orderId;      // 关联订单ID
    private String finishTime; // 服务完成时间
    private double totalPrice; // 消费金额

    public ServiceLog() {}

    public ServiceLog(int logId, int orderId, String finishTime, double totalPrice) {
        this.logId = logId;
        this.orderId = orderId;
        this.finishTime = finishTime;
        this.totalPrice = totalPrice;
    }

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }
    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public String getFinishTime() { return finishTime; }
    public void setFinishTime(String finishTime) { this.finishTime = finishTime; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    @Override
    public String toString() {
        return "ServiceLog{" +
                "logId=" + logId +
                ", orderId=" + orderId +
                ", finishTime='" + finishTime + '\'' +
                ", totalPrice=" + totalPrice +
                '}';
    }
}
