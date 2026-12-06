package com.pet.entity;

/**
 * 技师实体类
 * 对应内存模拟技师表
 */
public class Technician {
    private int techId;       // 主键
    private int userId;       // 关联用户ID
    private String goodAt;    // 擅长项目(多个用逗号分隔)
    private String workStatus; // 在岗状态: ON_DUTY/OFF_DUTY

    public Technician() {}

    public Technician(int techId, int userId, String goodAt, String workStatus) {
        this.techId = techId;
        this.userId = userId;
        this.goodAt = goodAt;
        this.workStatus = workStatus;
    }

    public int getTechId() { return techId; }
    public void setTechId(int techId) { this.techId = techId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getGoodAt() { return goodAt; }
    public void setGoodAt(String goodAt) { this.goodAt = goodAt; }
    public String getWorkStatus() { return workStatus; }
    public void setWorkStatus(String workStatus) { this.workStatus = workStatus; }

    @Override
    public String toString() {
        return "Technician{" +
                "techId=" + techId +
                ", userId=" + userId +
                ", goodAt='" + goodAt + '\'' +
                ", workStatus='" + workStatus + '\'' +
                '}';
    }
}
