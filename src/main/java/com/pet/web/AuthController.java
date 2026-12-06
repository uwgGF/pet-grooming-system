package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.UserService;
import com.pet.support.CaptchaStore;
import com.pet.support.PasswordHasher;
import com.pet.support.Validators;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录、注册、个人资料、修改密码
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserService userService;
    private final DataStore dataStore;
    private final AdminGuard adminGuard;
    private final CaptchaStore captchaStore;
    private final PasswordHasher passwordHasher;

    public AuthController(UserService userService, DataStore dataStore, AdminGuard adminGuard,
                          CaptchaStore captchaStore, PasswordHasher passwordHasher) {
        this.userService = userService;
        this.dataStore = dataStore;
        this.adminGuard = adminGuard;
        this.captchaStore = captchaStore;
        this.passwordHasher = passwordHasher;
    }

    /** 验证码校验统一入口：错误与过期不区分提示，避免被用来探测验证码状态 */
    private void requireCaptcha(String captchaId, String captchaCode) {
        if (captchaId == null || captchaCode == null
                || captchaId.isBlank() || captchaCode.isBlank()) {
            throw ApiException.badRequest("请输入图形验证码");
        }
        if (!captchaStore.verify(captchaId, captchaCode)) {
            throw ApiException.badRequest("图形验证码错误或已过期，请点击图片刷新");
        }
    }

    /**
     * 登录请求体
     *
     * captchaId / captchaCode 由 /api/captcha 下发，前端在下拉图片时一并带上。
     * 账号与密码为空时由 Bean Validation 直接拦下。
     */
    public record LoginRequest(
            @NotBlank(message = "请输入账号") String username,
            @NotBlank(message = "请输入密码") String password,
            String captchaId,
            String captchaCode) {
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest request) {
        // 验证码先于密码校验：挡掉脚本批量试密码，也避免把「账号是否存在」暴露给机器人
        requireCaptcha(request.captchaId(), request.captchaCode());
        User user = userService.login(request.username(), request.password());
        if (user == null) {
            throw ApiException.unauthorized("登录失败");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        result.put("roleName", UserService.getRoleName(user.getRole()));
        // 技师登录额外返回 techId，前端据此加载待接单列表
        if ("TECHNICIAN".equals(user.getRole())) {
            Technician tech = dataStore.getTechnicianByUserId(user.getUserId());
            if (tech != null) {
                result.put("techId", tech.getTechId());
            }
        }
        return result;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        // 注册是公开入口，先过验证码，再谈字段合法性
        requireCaptcha(body.str("captchaId"), body.str("captchaCode"));
        String username = body.str("username");
        String password = body.str("password");
        String realName = body.str("realName");
        String phone = body.str("phone");

        // 公开注册是外部入口，校验不能只靠前端，否则弱口令与假手机号会直接入库
        if (username == null || username.trim().length() < 3) {
            throw ApiException.badRequest("账号至少 3 个字符");
        }
        if (username.trim().length() > 50) {
            throw ApiException.badRequest("账号最多 50 个字符");
        }
        if (password == null || password.length() < 6) {
            throw ApiException.badRequest("密码至少 6 位");
        }
        if (password.length() > 64) {
            throw ApiException.badRequest("密码最多 64 位");
        }
        if (realName == null || realName.trim().isEmpty()) {
            throw ApiException.badRequest("请填写姓名");
        }
        if (realName.trim().length() > 50) {
            throw ApiException.badRequest("姓名最多 50 个字符");
        }
        if (!Validators.isPhone(phone)) {
            throw ApiException.badRequest("手机号格式不正确");
        }

        // 公开注册只能是宠主，技师与管理员由后台创建
        User user = userService.register(username, password, realName, phone, "OWNER");
        if (user == null) {
            throw ApiException.badRequest("注册失败，账号可能已被占用");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("userId", user.getUserId());
        return result;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(@RequestParam(required = false) Integer userId) {
        if (userId == null) {
            throw ApiException.badRequest("缺少userId");
        }
        User user = dataStore.getUserById(userId);
        if (user == null) {
            throw ApiException.notFound("用户不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("phone", user.getPhone());
        result.put("role", user.getRole());
        result.put("roleName", UserService.getRoleName(user.getRole()));
        result.put("status", user.getStatus());
        return result;
    }

    @PostMapping("/changepassword")
    public Map<String, Object> changePassword(@RequestBody Map<String, Object> payload) {
        Body body = Body.of(payload);
        String action = body.str("action", "change");
        String newPassword = body.str("newPassword");
        if (newPassword == null || newPassword.isBlank()) {
            throw ApiException.badRequest("新密码不能为空");
        }

        if ("adminReset".equals(action)) {
            adminGuard.ensureAdmin(body.integer("adminUserId"));
            Integer targetUserId = body.integer("targetUserId");
            if (targetUserId == null) {
                throw ApiException.badRequest("缺少必要参数");
            }
            User target = dataStore.getUserById(targetUserId);
            if (target == null) {
                throw ApiException.notFound("目标用户不存在");
            }
            target.setPassword(passwordHasher.encode(newPassword));
            dataStore.updateUser(target);
        } else {
            Integer userId = body.integer("userId");
            String oldPassword = body.str("oldPassword");
            if (userId == null || oldPassword == null) {
                throw ApiException.badRequest("缺少必要参数");
            }
            User user = dataStore.getUserById(userId);
            if (user == null) {
                throw ApiException.notFound("用户不存在");
            }
            if (!passwordHasher.matches(oldPassword, user.getPassword())) {
                throw ApiException.badRequest("原密码输入错误");
            }
            user.setPassword(passwordHasher.encode(newPassword));
            dataStore.updateUser(user);
        }
        return Map.of("success", true);
    }
}
