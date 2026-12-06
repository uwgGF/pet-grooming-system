package com.pet.entity;

/**
 * 洗护项目实体类
 * 对应内存模拟洗护项目表
 */
public class ServiceItem {
    private int itemId;       // 主键
    private int typeId;       // 关联分类ID
    private String itemName;  // 项目名称
    private double price;     // 单价
    private int serviceTime;  // 服务时长(分钟)
    private boolean isOnSale; // 上架状态

    public ServiceItem() {}

    public ServiceItem(int itemId, int typeId, String itemName, double price, int serviceTime, boolean isOnSale) {
        this.itemId = itemId;
        this.typeId = typeId;
        this.itemName = itemName;
        this.price = price;
        this.serviceTime = serviceTime;
        this.isOnSale = isOnSale;
    }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    public int getTypeId() { return typeId; }
    public void setTypeId(int typeId) { this.typeId = typeId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getServiceTime() { return serviceTime; }
    public void setServiceTime(int serviceTime) { this.serviceTime = serviceTime; }
    public boolean isOnSale() { return isOnSale; }
    public void setOnSale(boolean onSale) { isOnSale = onSale; }

    @Override
    public String toString() {
        return "ServiceItem{" +
                "itemId=" + itemId +
                ", typeId=" + typeId +
                ", itemName='" + itemName + '\'' +
                ", price=" + price +
                ", serviceTime=" + serviceTime +
                ", isOnSale=" + isOnSale +
                '}';
    }
}
