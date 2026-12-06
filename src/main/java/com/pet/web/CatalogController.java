package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.ServiceItem;
import com.pet.entity.ServiceType;
import com.pet.entity.Technician;
import com.pet.entity.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 公开的洗护项目与技师列表（宠主下单时用，无需登录）
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final DataStore dataStore;

    public CatalogController(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /** 仅返回上架项目，并带上分类名 */
    @GetMapping("/items")
    public List<Map<String, Object>> items() {
        List<ServiceItem> items = dataStore.getOnSaleItems();
        List<Map<String, Object>> list = new ArrayList<>();
        for (ServiceItem item : items) {
            ServiceType type = dataStore.getServiceTypeById(item.getTypeId());
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("itemId", item.getItemId());
            view.put("typeName", type != null ? type.getTypeName() : "未知");
            view.put("itemName", item.getItemName());
            view.put("price", item.getPrice());
            view.put("serviceTime", item.getServiceTime());
            list.add(view);
        }
        return list;
    }

    /** 仅返回在岗技师 */
    @GetMapping("/technicians")
    public List<Map<String, Object>> technicians() {
        List<Technician> techs = dataStore.getOnDutyTechnicians();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Technician tech : techs) {
            User user = dataStore.getUserById(tech.getUserId());
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("techId", tech.getTechId());
            view.put("name", user != null ? user.getRealName() : "未知");
            view.put("goodAt", tech.getGoodAt());
            list.add(view);
        }
        return list;
    }
}
