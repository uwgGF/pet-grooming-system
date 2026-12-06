package com.pet.entity;

/**
 * 洗护分类实体类
 * 对应内存模拟洗护分类表
 */
public class ServiceType {
    private int typeId;       // 主键
    private String typeName;  // 分类名称
    private String typeDesc;  // 分类备注描述

    public ServiceType() {}

    public ServiceType(int typeId, String typeName, String typeDesc) {
        this.typeId = typeId;
        this.typeName = typeName;
        this.typeDesc = typeDesc;
    }

    public int getTypeId() { return typeId; }
    public void setTypeId(int typeId) { this.typeId = typeId; }
    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }
    public String getTypeDesc() { return typeDesc; }
    public void setTypeDesc(String typeDesc) { this.typeDesc = typeDesc; }

    @Override
    public String toString() {
        return "ServiceType{" +
                "typeId=" + typeId +
                ", typeName='" + typeName + '\'' +
                ", typeDesc='" + typeDesc + '\'' +
                '}';
    }
}
