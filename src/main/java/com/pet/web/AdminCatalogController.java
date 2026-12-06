package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.support.PasswordHasher;
import com.pet.support.Validators;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台：洗护分类、洗护项目、技师三类基础数据维护
 */
@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {

    private final DataStore dataStore;
    private final AdminGuard adminGuard;
    private final PasswordHasher passwordHasher;

    public AdminCatalogController(DataStore dataStore, AdminGuard adminGuard,
                                 PasswordHasher passwordHasher) {
        this.dataStore = dataStore;
        this.adminGuard = adminGuard;
        this.passwordHasher = passwordHasher;
    }

    // ==================== 洗护分类 ====================

    @GetMapping("/types")
    public List<Map<String, Object>> types(@RequestParam(required = false) Integer adminUserId) {
        adminGuard.ensureAdmin(adminUserId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (ServiceType type : dataStore.getAllServiceTypes()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("typeId", type.getTypeId());
            view.put("typeName", type.getTypeName());
            view.put("typeDesc", type.getTypeDesc());
            list.add(view);
        }
        return list;
    }

    @PostMapping("/types")
    public Map<String, Object> handleType(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        adminGuard.ensureAdmin(body.integer("adminUserId"));
        String action = body.str("action");

        if ("add".equals(action)) {
            String typeName = body.str("typeName");
            if (typeName == null || typeName.isBlank()) {
                throw ApiException.badRequest("分类名称不能为空");
            }
            if (Validators.tooLong(typeName, 50)) {
                throw ApiException.badRequest("分类名称最多 50 个字符");
            }
            String typeDesc = body.str("typeDesc", "").trim();
            if (Validators.tooLong(typeDesc, 255)) {
                throw ApiException.badRequest("分类说明最多 255 个字符");
            }
            ServiceType type = new ServiceType(0, typeName.trim(), typeDesc);
            dataStore.addServiceType(type);
            return Map.of("success", true, "typeId", type.getTypeId());
        } else if ("edit".equals(action)) {
            Integer typeId = body.integer("typeId");
            ServiceType type = typeId == null ? null : dataStore.getServiceTypeById(typeId);
            if (type == null) {
                throw ApiException.notFound("分类不存在");
            }
            String typeName = body.str("typeName");
            if (typeName != null && !typeName.isBlank()) {
                type.setTypeName(typeName.trim());
            }
            if (body.has("typeDesc")) {
                type.setTypeDesc(body.str("typeDesc", "").trim());
            }
            dataStore.updateServiceType(type);
            return Map.of("success", true);
        } else if ("delete".equals(action)) {
            Integer typeId = body.integer("typeId");
            if (typeId == null) {
                throw ApiException.badRequest("缺少typeId");
            }
            // 先下架该分类下的项目，避免出现无主数据
            for (ServiceItem item : dataStore.getServiceItemsByTypeId(typeId)) {
                item.setOnSale(false);
                dataStore.updateServiceItem(item);
            }
            dataStore.deleteServiceType(typeId);
            return Map.of("success", true);
        }
        throw ApiException.badRequest("未知操作");
    }

    // ==================== 洗护项目 ====================

    @GetMapping("/items")
    public List<Map<String, Object>> items(@RequestParam(required = false) Integer adminUserId) {
        adminGuard.ensureAdmin(adminUserId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (ServiceItem item : dataStore.getAllServiceItems()) {
            ServiceType type = dataStore.getServiceTypeById(item.getTypeId());
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("itemId", item.getItemId());
            view.put("typeId", item.getTypeId());
            view.put("typeName", type != null ? type.getTypeName() : "未知");
            view.put("itemName", item.getItemName());
            view.put("price", item.getPrice());
            view.put("serviceTime", item.getServiceTime());
            view.put("isOnSale", item.isOnSale());
            list.add(view);
        }
        return list;
    }

    @PostMapping("/items")
    public Map<String, Object> handleItem(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        adminGuard.ensureAdmin(body.integer("adminUserId"));
        String action = body.str("action");

        if ("add".equals(action)) {
            String itemName = body.str("itemName");
            Integer typeId = body.integer("typeId");
            Double price = body.decimal("price");
            Integer serviceTime = body.integer("serviceTime");
            if (itemName == null || itemName.isBlank()) {
                throw ApiException.badRequest("项目名称不能为空");
            }
            if (typeId == null || price == null || serviceTime == null) {
                throw ApiException.badRequest("分类、价格、时长必须填写");
            }
            if (Validators.tooLong(itemName, 100)) {
                throw ApiException.badRequest("项目名称最多 100 个字符");
            }
            if (dataStore.getServiceTypeById(typeId) == null) {
                throw ApiException.badRequest("分类不存在");
            }
            // 价格是 decimal(10,2)，负数与超大值直接落库会让统计口径失真
            if (price <= 0 || price > 999999.99) {
                throw ApiException.badRequest("价格需在 0.01 到 999999.99 之间");
            }
            if (serviceTime < 1 || serviceTime > 1440) {
                throw ApiException.badRequest("服务时长需在 1 到 1440 分钟之间");
            }
            ServiceItem item = new ServiceItem(0, typeId, itemName.trim(), price, serviceTime, true);
            dataStore.addServiceItem(item);
            return Map.of("success", true, "itemId", item.getItemId());
        } else if ("edit".equals(action)) {
            Integer itemId = body.integer("itemId");
            ServiceItem item = itemId == null ? null : dataStore.getServiceItemById(itemId);
            if (item == null) {
                throw ApiException.notFound("项目不存在");
            }
            String itemName = body.str("itemName");
            if (itemName != null && !itemName.isBlank()) {
                item.setItemName(itemName.trim());
            }
            Integer typeId = body.integer("typeId");
            if (typeId != null) {
                item.setTypeId(typeId);
            }
            Double price = body.decimal("price");
            if (price != null) {
                item.setPrice(price);
            }
            Integer serviceTime = body.integer("serviceTime");
            if (serviceTime != null) {
                item.setServiceTime(serviceTime);
            }
            dataStore.updateServiceItem(item);
            return Map.of("success", true);
        } else if ("toggle".equals(action)) {
            Integer itemId = body.integer("itemId");
            ServiceItem item = itemId == null ? null : dataStore.getServiceItemById(itemId);
            if (item == null) {
                throw ApiException.notFound("项目不存在");
            }
            item.setOnSale(!item.isOnSale());
            dataStore.updateServiceItem(item);
            return Map.of("success", true, "isOnSale", item.isOnSale());
        } else if ("delete".equals(action)) {
            Integer itemId = body.integer("itemId");
            if (itemId == null) {
                throw ApiException.badRequest("缺少itemId");
            }
            dataStore.deleteServiceItem(itemId);
            return Map.of("success", true);
        }
        throw ApiException.badRequest("未知操作");
    }

    // ==================== 技师 ====================

    @GetMapping("/technicians")
    public List<Map<String, Object>> technicians(@RequestParam(required = false) Integer adminUserId) {
        adminGuard.ensureAdmin(adminUserId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Technician tech : dataStore.getAllTechnicians()) {
            User user = dataStore.getUserById(tech.getUserId());
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("techId", tech.getTechId());
            view.put("userId", tech.getUserId());
            view.put("name", user != null ? user.getRealName() : "未知");
            view.put("goodAt", tech.getGoodAt());
            view.put("workStatus", tech.getWorkStatus());
            list.add(view);
        }
        return list;
    }

    @PostMapping("/technicians")
    public Map<String, Object> handleTechnician(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        adminGuard.ensureAdmin(body.integer("adminUserId"));
        String action = body.str("action");

        if ("add".equals(action)) {
            String username = body.str("username");
            String password = body.str("password");
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                throw ApiException.badRequest("账号和密码不能为空");
            }
            if (Validators.tooLong(username, 50)) {
                throw ApiException.badRequest("账号最多 50 个字符");
            }
            if (password.trim().length() < 6) {
                throw ApiException.badRequest("密码至少 6 位");
            }
            if (Validators.tooLong(password, 64)) {
                throw ApiException.badRequest("密码最多 64 位");
            }
            String techName = body.str("realName", "").trim();
            if (techName.isEmpty()) {
                throw ApiException.badRequest("请填写技师姓名");
            }
            if (Validators.tooLong(techName, 50)) {
                throw ApiException.badRequest("姓名最多 50 个字符");
            }
            String techPhone = body.str("phone", "").trim();
            if (!techPhone.isEmpty() && !Validators.isPhone(techPhone)) {
                throw ApiException.badRequest("手机号格式不正确");
            }
            if (Validators.tooLong(body.str("goodAt", "").trim(), 255)) {
                throw ApiException.badRequest("擅长项目最多 255 个字符");
            }
            if (dataStore.getUserByUsername(username.trim()) != null) {
                throw ApiException.badRequest("该账号已存在");
            }
            // 技师是「用户账号 + 技师档案」两张表，一起建
            User techUser = new User(0, username.trim(), passwordHasher.encode(password),
                    techName, techPhone, "TECHNICIAN", "ACTIVE");
            dataStore.addUser(techUser);
            Technician tech = new Technician(0, techUser.getUserId(),
                    body.str("goodAt", "").trim(), "ON_DUTY");
            dataStore.addTechnician(tech);
            return Map.of("success", true, "techId", tech.getTechId());
        } else if ("edit".equals(action)) {
            Integer techId = body.integer("techId");
            Technician tech = techId == null ? null : dataStore.getTechnicianById(techId);
            if (tech == null) {
                throw ApiException.notFound("技师不存在");
            }
            if (body.has("goodAt")) {
                tech.setGoodAt(body.str("goodAt", "").trim());
            }
            if (body.has("workStatus")) {
                tech.setWorkStatus(body.str("workStatus", "").trim());
            }
            dataStore.updateTechnician(tech);
            return Map.of("success", true);
        } else if ("delete".equals(action)) {
            Integer techId = body.integer("techId");
            Technician tech = techId == null ? null : dataStore.getTechnicianById(techId);
            if (tech == null) {
                throw ApiException.notFound("技师不存在");
            }
            // 该技师名下未完成的订单改为已取消，避免悬空
            for (var order : dataStore.getOrdersByTechId(techId)) {
                if ("PENDING".equals(order.getOrderStatus())
                        || "IN_SERVICE".equals(order.getOrderStatus())) {
                    order.setOrderStatus("CANCELLED");
                    dataStore.updateAppointOrder(order);
                }
            }
            dataStore.deleteTechnician(techId);
            return Map.of("success", true);
        }
        throw ApiException.badRequest("未知操作");
    }
}
