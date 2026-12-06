package com.pet.service;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import java.util.List;
import static com.pet.view.ConsoleUtils.*;

/**
 * 洗护分类与洗护项目业务逻辑层
 */
public class ServiceTypeService {

    // ==================== 洗护分类管理 ====================

    /** 新增洗护分类 */
    public ServiceType addType(String typeName, String typeDesc) {
        if (typeName == null || typeName.trim().isEmpty()) {
            System.out.println(error("  分类名称不能为空"));
            return null;
        }
        ServiceType type = new ServiceType(0, typeName.trim(), typeDesc != null ? typeDesc.trim() : "");
        DataStore.addServiceType(type);
        System.out.println(success("  洗护分类添加成功，分类ID: " + type.getTypeId()));
        return type;
    }

    /** 修改分类名称 */
    public void updateTypeName(int typeId, String newName) {
        ServiceType type = DataStore.getServiceTypeById(typeId);
        if (type == null) {
            System.out.println(error("  分类不存在"));
            return;
        }
        if (newName == null || newName.trim().isEmpty()) {
            System.out.println(error("  分类名称不能为空"));
            return;
        }
        type.setTypeName(newName.trim());
        DataStore.updateServiceType(type);
        System.out.println(success("  分类名称修改成功"));
    }

    /** 删除洗护分类(需校验是否有关联项目) */
    public void deleteType(int typeId) {
        ServiceType type = DataStore.getServiceTypeById(typeId);
        if (type == null) {
            System.out.println(error("  分类不存在"));
            return;
        }
        List<ServiceItem> items = DataStore.getServiceItemsByTypeId(typeId);
        if (!items.isEmpty()) {
            System.out.println(error("  该分类下还有 " + items.size() + " 个洗护项目，不允许删除"));
            return;
        }
        DataStore.deleteServiceType(typeId);
        System.out.println(success("  洗护分类删除成功"));
    }

    /** 查看所有洗护分类 */
    public void listAllTypes() {
        List<ServiceType> types = DataStore.getAllServiceTypes();
        if (types.isEmpty()) {
            System.out.println(warn("  暂无洗护分类"));
            return;
        }
        blankLine();
        System.out.println(title("洗护分类列表"));
        cardDivider();
        for (ServiceType t : types) {
            System.out.println(listItem("ID:" + highlight(String.valueOf(t.getTypeId()))
                    + "  名称:" + t.getTypeName() + "  描述:" + t.getTypeDesc()));
            smallDivider();
        }
    }

    // ==================== 洗护项目管理 ====================

    /** 新增洗护项目 */
    public ServiceItem addItem(int typeId, String itemName, double price, int serviceTime) {
        if (DataStore.getServiceTypeById(typeId) == null) {
            System.out.println(error("  分类ID不存在"));
            return null;
        }
        if (itemName == null || itemName.trim().isEmpty()) {
            System.out.println(error("  项目名称不能为空"));
            return null;
        }
        if (price <= 0) {
            System.out.println(error("  价格必须大于0"));
            return null;
        }
        if (serviceTime <= 0) {
            System.out.println(error("  服务时长必须大于0"));
            return null;
        }
        ServiceItem item = new ServiceItem(0, typeId, itemName.trim(), price, serviceTime, true);
        DataStore.addServiceItem(item);
        System.out.println(success("  洗护项目添加成功，项目ID: " + item.getItemId()));
        return item;
    }

    /** 修改项目定价 */
    public void updateItemPrice(int itemId, double newPrice) {
        ServiceItem item = DataStore.getServiceItemById(itemId);
        if (item == null) {
            System.out.println(error("  项目不存在"));
            return;
        }
        if (newPrice <= 0) {
            System.out.println(error("  价格必须大于0"));
            return;
        }
        item.setPrice(newPrice);
        DataStore.updateServiceItem(item);
        System.out.println(success("  项目价格修改成功"));
    }

    /** 修改服务时长 */
    public void updateItemServiceTime(int itemId, int newTime) {
        ServiceItem item = DataStore.getServiceItemById(itemId);
        if (item == null) {
            System.out.println(error("  项目不存在"));
            return;
        }
        if (newTime <= 0) {
            System.out.println(error("  服务时长必须大于0"));
            return;
        }
        item.setServiceTime(newTime);
        DataStore.updateServiceItem(item);
        System.out.println(success("  服务时长修改成功"));
    }

    /** 上架/下架项目 */
    public void toggleItemSale(int itemId) {
        ServiceItem item = DataStore.getServiceItemById(itemId);
        if (item == null) {
            System.out.println(error("  项目不存在"));
            return;
        }
        item.setOnSale(!item.isOnSale());
        DataStore.updateServiceItem(item);
        System.out.println(success("  项目已" + (item.isOnSale() ? "上架" : "下架")));
    }

    /** 查看所有洗护项目 */
    public void listAllItems() {
        List<ServiceItem> items = DataStore.getAllServiceItems();
        if (items.isEmpty()) {
            System.out.println(warn("  暂无洗护项目"));
            return;
        }
        blankLine();
        System.out.println(title("洗护项目列表"));
        cardDivider();
        for (ServiceItem item : items) {
            ServiceType type = DataStore.getServiceTypeById(item.getTypeId());
            String typeName = type != null ? type.getTypeName() : "未知";
            System.out.println(listItem("ID:" + highlight(String.valueOf(item.getItemId()))
                    + "  分类:" + typeName + "  名称:" + item.getItemName()
                    + "  价格:" + highlight(item.getPrice() + "元")
                    + "  时长:" + item.getServiceTime() + "分钟"
                    + "  状态:" + statusTag(item.isOnSale() ? "上架" : "下架")));
            smallDivider();
        }
    }

    /** 按分类筛选项目 */
    public void listItemsByType(int typeId) {
        ServiceType type = DataStore.getServiceTypeById(typeId);
        if (type == null) {
            System.out.println(error("  分类不存在"));
            return;
        }
        List<ServiceItem> items = DataStore.getServiceItemsByTypeId(typeId);
        if (items.isEmpty()) {
            System.out.println(warn("  该分类下暂无项目"));
            return;
        }
        blankLine();
        System.out.println(title(type.getTypeName() + " - 项目列表"));
        cardDivider();
        for (ServiceItem item : items) {
            System.out.println(listItem("ID:" + highlight(String.valueOf(item.getItemId()))
                    + "  名称:" + item.getItemName()
                    + "  价格:" + highlight(item.getPrice() + "元")
                    + "  时长:" + item.getServiceTime() + "分钟"
                    + "  状态:" + statusTag(item.isOnSale() ? "上架" : "下架")));
            smallDivider();
        }
    }

    /** 查看所有上架项目(宠主/技师用) */
    public void listOnSaleItems() {
        List<ServiceItem> items = DataStore.getOnSaleItems();
        if (items.isEmpty()) {
            System.out.println(warn("  暂无上架项目"));
            return;
        }
        blankLine();
        System.out.println(title("可预约项目列表"));
        cardDivider();
        for (ServiceItem item : items) {
            ServiceType type = DataStore.getServiceTypeById(item.getTypeId());
            String typeName = type != null ? type.getTypeName() : "未知";
            System.out.println(listItem("ID:" + highlight(String.valueOf(item.getItemId()))
                    + "  分类:" + typeName + "  名称:" + item.getItemName()
                    + "  价格:" + highlight(item.getPrice() + "元")
                    + "  时长:" + item.getServiceTime() + "分钟"));
            smallDivider();
        }
    }
}
