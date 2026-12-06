package com.pet.service;

import com.pet.datastore.DataStore;
import org.springframework.stereotype.Service;
import com.pet.entity.ServiceItem;
import com.pet.entity.Technician;
import com.pet.entity.User;
import java.util.List;
import static com.pet.support.MsgUtils.*;

/**
 * 技师管理业务逻辑层
 */
@Service
public class TechnicianService {

    /** 数据访问层由 Spring 注入，业务代码只依赖其方法语义 */
    private final DataStore dataStore;

    public TechnicianService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * 新增技师(需先有TECHNICIAN角色的用户账号)
     */
    public Technician addTechnician(int userId, String goodAt) {
        User user = dataStore.getUserById(userId);
        if (user == null) {
            System.out.println(error("  用户不存在"));
            return null;
        }
        if (!"TECHNICIAN".equals(user.getRole())) {
            System.out.println(error("  该用户不是技师角色"));
            return null;
        }
        if (dataStore.getTechnicianByUserId(userId) != null) {
            System.out.println(error("  该用户已关联技师信息"));
            return null;
        }
        Technician tech = new Technician(0, userId, goodAt != null ? goodAt.trim() : "", "ON_DUTY");
        dataStore.addTechnician(tech);
        System.out.println(success("  技师添加成功，技师ID: " + tech.getTechId()));
        return tech;
    }

    /** 修改技师在岗状态 */
    public void toggleWorkStatus(int techId) {
        Technician tech = dataStore.getTechnicianById(techId);
        if (tech == null) {
            System.out.println(error("  技师不存在"));
            return;
        }
        if ("ON_DUTY".equals(tech.getWorkStatus())) {
            tech.setWorkStatus("OFF_DUTY");
            System.out.println(warn("  技师已设为离岗"));
        } else {
            tech.setWorkStatus("ON_DUTY");
            System.out.println(success("  技师已设为在岗"));
        }
        dataStore.updateTechnician(tech);
    }

    /** 修改擅长项目 */
    public void updateGoodAt(int techId, String goodAt) {
        Technician tech = dataStore.getTechnicianById(techId);
        if (tech == null) {
            System.out.println(error("  技师不存在"));
            return;
        }
        tech.setGoodAt(goodAt.trim());
        dataStore.updateTechnician(tech);
        System.out.println(success("  擅长项目修改成功"));
    }

    /** 查看所有技师 */
    public void listAllTechnicians() {
        List<Technician> techs = dataStore.getAllTechnicians();
        if (techs.isEmpty()) {
            System.out.println(warn("  暂无技师数据"));
            return;
        }
        blankLine();
        System.out.println(title("技师列表"));
        cardDivider();
        for (Technician tech : techs) {
            User user = dataStore.getUserById(tech.getUserId());
            String userName = user != null ? user.getRealName() : "未知";
            System.out.println(listItem("ID:" + highlight(String.valueOf(tech.getTechId()))
                    + "  姓名:" + userName + "  擅长:" + tech.getGoodAt()
                    + "  状态:" + statusTag(tech.getWorkStatus())));
            smallDivider();
        }
    }

    /** 查看在岗技师(宠主预约用) */
    public void listOnDutyTechnicians() {
        List<Technician> techs = dataStore.getOnDutyTechnicians();
        if (techs.isEmpty()) {
            System.out.println(warn("  当前无在岗技师"));
            return;
        }
        blankLine();
        System.out.println(title("在岗技师列表"));
        cardDivider();
        for (Technician tech : techs) {
            User user = dataStore.getUserById(tech.getUserId());
            String userName = user != null ? user.getRealName() : "未知";
            System.out.println(listItem("ID:" + highlight(String.valueOf(tech.getTechId()))
                    + "  姓名:" + userName + "  擅长:" + tech.getGoodAt()));
            smallDivider();
        }
    }

    /** 查看技师详情 */
    public void viewTechnician(int techId) {
        Technician tech = dataStore.getTechnicianById(techId);
        if (tech == null) {
            System.out.println("技师不存在");
            return;
        }
        User user = dataStore.getUserById(tech.getUserId());
        String userName = user != null ? user.getRealName() : "未知";
        String statusName = "ON_DUTY".equals(tech.getWorkStatus()) ? "在岗" : "离岗";
        System.out.println("===== 技师详情 =====");
        System.out.println("  技师ID:  " + tech.getTechId());
        System.out.println("  姓名:    " + userName);
        System.out.println("  擅长:    " + tech.getGoodAt());
        System.out.println("  状态:    " + statusName);
        System.out.println("===================");
    }
}
