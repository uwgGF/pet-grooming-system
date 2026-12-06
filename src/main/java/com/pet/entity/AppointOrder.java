package com.pet.entity;

/**
 * 预约订单实体类
 * 对应内存模拟预约订单表
 */
public class AppointOrder {
    private int orderId;      // 主键
    private int userId;       // 预约人ID
    private int techId;       // 技师ID
    private int itemId;       // 洗护项目ID
    private String appointDate; // 预约日期
    private String timeSlot;  // 预约时段
    private String orderStatus; // 订单状态: PENDING/IN_SERVICE/COMPLETED/CANCELLED

    public AppointOrder() {}

    public AppointOrder(int orderId, int userId, int techId, int itemId, String appointDate, String timeSlot, String orderStatus) {
        this.orderId = orderId;
        this.userId = userId;
        this.techId = techId;
        this.itemId = itemId;
        this.appointDate = appointDate;
        this.timeSlot = timeSlot;
        this.orderStatus = orderStatus;
    }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getTechId() { return techId; }
    public void setTechId(int techId) { this.techId = techId; }
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    public String getAppointDate() { return appointDate; }
    public void setAppointDate(String appointDate) { this.appointDate = appointDate; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }

    @Override
    public String toString() {
        return "AppointOrder{" +
                "orderId=" + orderId +
                ", userId=" + userId +
                ", techId=" + techId +
                ", itemId=" + itemId +
                ", appointDate='" + appointDate + '\'' +
                ", timeSlot='" + timeSlot + '\'' +
                ", orderStatus='" + orderStatus + '\'' +
                '}';
    }
}
