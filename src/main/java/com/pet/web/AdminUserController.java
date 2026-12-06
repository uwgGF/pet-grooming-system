package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.UserService;
import com.pet.support.PasswordHasher;
import com.pet.support.PasswordPolicy;
import com.pet.support.TokenStore;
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
 * 后台：用户管理
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final DataStore dataStore;
    private final PasswordHasher passwordHasher;
    private final TokenStore tokenStore;

    public AdminUserController(DataStore dataStore, PasswordHasher passwordHasher,
                               TokenStore tokenStore) {
        this.dataStore = dataStore;
        this.passwordHasher = passwordHasher;
        this.tokenStore = tokenStore;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        AuthContext.requireAdmin();
        List<Map<String, Object>> list = new ArrayList<>();
        for (User user : dataStore.getAllUsers()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("userId", user.getUserId());
            view.put("username", user.getUsername());
            view.put("realName", user.getRealName());
            view.put("phone", user.getPhone());
            view.put("role", user.getRole());
            view.put("roleName", UserService.getRoleName(user.getRole()));
            view.put("status", user.getStatus());
            // 技师账号可能还没建技师档案，前端据此显示「建档」按钮
            if ("TECHNICIAN".equals(user.getRole())) {
                Technician tech = dataStore.getTechnicianByUserId(user.getUserId());
                view.put("hasTechProfile", tech != null);
                view.put("techId", tech != null ? tech.getTechId() : 0);
            }
            list.add(view);
        }
        return list;
    }

    @PostMapping
    public Map<String, Object> handle(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        AuthContext.requireAdmin();
        String action = body.str("action");

        if ("add".equals(action)) {
            return add(body);
        } else if ("delete".equals(action)) {
            return delete(body);
        } else if ("toggle".equals(action)) {
            return toggle(body);
        } else if ("edit".equals(action)) {
            return edit(body);
        } else if ("createTechProfile".equals(action)) {
            return createTechProfile(body);
        }
        throw ApiException.badRequest("未知操作");
    }

    private Map<String, Object> add(Body body) {
        String username = body.str("username");
        String password = body.str("password");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw ApiException.badRequest("账号和密码不能为空");
        }
        if (Validators.tooLong(username, 50)) {
            throw ApiException.badRequest("账号最多 50 个字符");
        }
        String passwordRuleViolation = PasswordPolicy.validate(password);
        if (passwordRuleViolation != null) {
            throw ApiException.badRequest(passwordRuleViolation);
        }
        if (Validators.tooLong(body.str("realName", ""), 50)) {
            throw ApiException.badRequest("姓名最多 50 个字符");
        }
        String newPhone = body.str("phone", "").trim();
        if (!newPhone.isEmpty() && !Validators.isPhone(newPhone)) {
            throw ApiException.badRequest("手机号格式不正确");
        }
        if (dataStore.getUserByUsername(username.trim()) != null) {
            throw ApiException.badRequest("该账号已存在");
        }
        User user = new User(0, username.trim(), passwordHasher.encode(password),
                body.str("realName", "").trim(), newPhone,
                body.str("role", "OWNER"), "ACTIVE");
        dataStore.addUser(user);
        return Map.of("success", true, "userId", user.getUserId());
    }

    private Map<String, Object> delete(Body body) {
        Integer userId = body.integer("userId");
        if (userId == null) {
            throw ApiException.badRequest("缺少userId");
        }
        User target = dataStore.getUserById(userId);
        if (target == null) {
            throw ApiException.notFound("用户不存在");
        }
        if ("ADMIN".equals(target.getRole())) {
            throw ApiException.forbidden("不能删除管理员账号");
        }
        // 同步清理技师档案，避免留下孤儿记录
        if ("TECHNICIAN".equals(target.getRole())) {
            Technician profile = dataStore.getTechnicianByUserId(userId);
            if (profile != null) {
                dataStore.deleteTechnician(profile.getTechId());
            }
        }
        dataStore.deleteUser(userId);
        // 人删了，会话也得一起清，否则旧 token 还能继续用
        tokenStore.revokeAll(userId);
        return Map.of("success", true);
    }

    private Map<String, Object> toggle(Body body) {
        Integer userId = body.integer("userId");
        if (userId == null) {
            throw ApiException.badRequest("缺少userId");
        }
        User target = dataStore.getUserById(userId);
        if (target == null) {
            throw ApiException.notFound("用户不存在");
        }
        if ("ADMIN".equals(target.getRole())) {
            throw ApiException.forbidden("不能禁用管理员账号");
        }
        target.setStatus("ACTIVE".equals(target.getStatus()) ? "DISABLED" : "ACTIVE");
        dataStore.updateUser(target);
        // 禁用即踢下线；重新启用后需要重新登录
        if ("DISABLED".equals(target.getStatus())) {
            tokenStore.revokeAll(userId);
        }
        return Map.of("success", true, "status", target.getStatus());
    }

    private Map<String, Object> edit(Body body) {
        Integer userId = body.integer("userId");
        if (userId == null) {
            throw ApiException.badRequest("缺少userId");
        }
        User target = dataStore.getUserById(userId);
        if (target == null) {
            throw ApiException.notFound("用户不存在");
        }
        String username = body.str("username");
        if (username != null && !username.isBlank()) {
            User existing = dataStore.getUserByUsername(username.trim());
            if (existing != null && existing.getUserId() != userId) {
                throw ApiException.badRequest("该账号已存在");
            }
            target.setUsername(username.trim());
        }
        String password = body.str("password");
        if (password != null && !password.isBlank()) {
            // 后台改密码同样走哈希，否则这里会成为绕过加密的入口
            String passwordRuleViolation = PasswordPolicy.validate(password);
            if (passwordRuleViolation != null) {
                throw ApiException.badRequest(passwordRuleViolation);
            }
            target.setPassword(passwordHasher.encode(password));
            // 管理员重置密码后强制该用户重新登录
            tokenStore.revokeAll(userId);
        }
        String realName = body.str("realName");
        if (realName != null && !realName.isBlank()) {
            target.setRealName(realName.trim());
        }
        String phone = body.str("phone");
        if (phone != null && !phone.isBlank()) {
            target.setPhone(phone.trim());
        }
        dataStore.updateUser(target);
        return Map.of("success", true);
    }

    private Map<String, Object> createTechProfile(Body body) {
        Integer userId = body.integer("userId");
        if (userId == null) {
            throw ApiException.badRequest("缺少userId");
        }
        User target = dataStore.getUserById(userId);
        if (target == null) {
            throw ApiException.notFound("用户不存在");
        }
        if (!"TECHNICIAN".equals(target.getRole())) {
            throw ApiException.badRequest("该用户不是技师角色");
        }
        if (dataStore.getTechnicianByUserId(userId) != null) {
            throw ApiException.badRequest("该用户已有技师档案");
        }
        Technician tech = new Technician(0, userId, body.str("goodAt", "").trim(), "ON_DUTY");
        dataStore.addTechnician(tech);
        return Map.of("success", true, "techId", tech.getTechId());
    }
}
