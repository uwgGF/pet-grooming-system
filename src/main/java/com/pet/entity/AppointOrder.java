package com.pet.entity;

/**
 * 预约订单实体类
 *
 * 订单状态与支付状态分开：
 *   order_status   —— 服务进行到哪一步（已接单 / 服务中 / 已完成 / 已取消 / 爽约未到店）
 *   payment_status —— 钱有没有到账（未支付 / 已支付 / 已退款）
 * 两者不合并，是因为真实系统里支付是异步的，订单完成时可能还没回调成功。
 *
 * checkinTime —— 技师确认「顾客到店」的时间。
 *   它是「按时长自动完工」与「判爽约」的分水岭：到点后没签到就说明这一单实际没发生，
 *   系统不该凭预约时段就扣钱，所以没有签到时间的单会被判 NO_SHOW（不计流水、不扣款）。
 */
public class AppointOrder {
    private int orderId;      // 主键
    private int userId;       // 预约人ID
    private int techId;       // 技师ID
    private int itemId;       // 洗护项目ID
    private String appointDate; // 预约日期
    private String timeSlot;  // 预约时段
    private String orderStatus; // PENDING(历史)/CONFIRMED/IN_SERVICE/COMPLETED/CANCELLED/NO_SHOW
    private String paymentStatus; // UNPAID/PAID/REFUNDED
    private Double payAmount;   // 实付金额
    private String payMethod;   // MOCK/WECHAT/ALIPAY
    private String payTime;     // 支付成功时间
    private String checkinTime; // 顾客到店签到时间，null 表示技师尚未确认到场

    public AppointOrder() {}

    public AppointOrder(int orderId, int userId, int techId, int itemId, String appointDate, String timeSlot, String orderStatus) {
        this(orderId, userId, techId, itemId, appointDate, timeSlot, orderStatus, "UNPAID", null, null, null, null);
    }

    public AppointOrder(int orderId, int userId, int techId, int itemId, String appointDate,
                        String timeSlot, String orderStatus, String paymentStatus,
                        Double payAmount, String payMethod, String payTime) {
        this(orderId, userId, techId, itemId, appointDate, timeSlot, orderStatus, paymentStatus,
                payAmount, payMethod, payTime, null);
    }

    public AppointOrder(int orderId, int userId, int techId, int itemId, String appointDate,
                        String timeSlot, String orderStatus, String paymentStatus,
                        Double payAmount, String payMethod, String payTime, String checkinTime) {
        this.orderId = orderId;
        this.userId = userId;
        this.techId = techId;
        this.itemId = itemId;
        this.appointDate = appointDate;
        this.timeSlot = timeSlot;
        this.orderStatus = orderStatus;
        this.paymentStatus = paymentStatus;
        this.payAmount = payAmount;
        this.payMethod = payMethod;
        this.payTime = payTime;
        this.checkinTime = checkinTime;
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
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public Double getPayAmount() { return payAmount; }
    public void setPayAmount(Double payAmount) { this.payAmount = payAmount; }
    public String getPayMethod() { return payMethod; }
    public void setPayMethod(String payMethod) { this.payMethod = payMethod; }
    public String getPayTime() { return payTime; }
    public void setPayTime(String payTime) { this.payTime = payTime; }
    public String getCheckinTime() { return checkinTime; }
    public void setCheckinTime(String checkinTime) { this.checkinTime = checkinTime; }

    /** 是否已等到顾客：为 false 的订单到点后会被判爽约，而不是自动扣款 */
    public boolean isCheckedIn() { return checkinTime != null && !checkinTime.isBlank(); }

    /** 是否已支付，用于列表展示与结算幂等判断 */
    public boolean isPaid() { return "PAID".equals(paymentStatus); }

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
                ", paymentStatus='" + paymentStatus + '\'' +
                ", payAmount=" + payAmount +
                ", checkinTime='" + checkinTime + '\'' +
                '}';
    }
}
