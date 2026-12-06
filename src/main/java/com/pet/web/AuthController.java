package com.pet.web;

import com.pet.datastore.DataStore;
import com.pet.entity.Technician;
import com.pet.entity.User;
import com.pet.service.UserService;
import com.pet.support.CaptchaStore;
import com.pet.support.PasswordHasher;
import com.pet.support.PasswordPolicy;
import com.pet.support.TokenStore;
import com.pet.support.Validators;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录、注册、登出、个人资料、修改密码
 *
 * 身份相关的一切都从 {@link AuthContext} 取，不再读请求里的 userId / adminUserId。
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserService userService;
    private final DataStore dataStore;
    private final CaptchaStore captchaStore;
    private final PasswordHasher passwordHasher;
    private final TokenStore tokenStore;

    public AuthController(UserService userService, DataStore dataStore, CaptchaStore captchaStore,
                          PasswordHasher passwordHasher, TokenStore tokenStore) {
        this.userService = userService;
        this.dataStore = dataStore;
        this.captchaStore = captchaStore;
        this.passwordHasher = passwordHasher;
        this.tokenStore = tokenStore;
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
        User user = userService.verifyCredentials(request.username(), request.password());
        if (user == null) {
            throw ApiException.unauthorized("账号或密码错误");
        }
        // 密码对了才判断状态，这样「待审核」这类提示不会变成账号探测手段
        if (!UserService.STATUS_ACTIVE.equals(user.getStatus())) {
            throw ApiException.forbidden(UserService.getStatusLoginHint(user.getStatus()));
        }

        // 登录成功才签发会话：之后所有请求只认这个 token
        String token = tokenStore.issue(user.getUserId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("token", token);
        result.put("expiresIn", 7200);
        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        result.put("roleName", UserService.getRoleName(user.getRole()));
        // 技师登录额外返回 techId，前端据此加载待接单列表
        Technician tech = "TECHNICIAN".equals(user.getRole())
                ? dataStore.getTechnicianByUserId(user.getUserId()) : null;
        if (tech != null) {
            result.put("techId", tech.getTechId());
        }
        return result;
    }

    /** 登出：吊销当前会话，token 立即失效（不是只在前端删掉） */
    @PostMapping("/logout")
    public Map<String, Object> logout() {
        TokenStore.Session session = AuthContext.current();
        if (session != null) {
            tokenStore.revoke(session.token());
        }
        return Map.of("success", true);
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
        // 密码复杂度统一由 PasswordPolicy 判定，规则一处维护
        String passwordRuleViolation = PasswordPolicy.validate(password);
        if (passwordRuleViolation != null) {
            throw ApiException.badRequest(passwordRuleViolation);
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

        // 注册身份只允许这两种：管理员账号永远只能由后台创建
        String role = body.str("role", "OWNER");
        if (role == null || role.isBlank()) {
            role = "OWNER";
        }
        role = role.trim().toUpperCase();
        if ("ADMIN".equals(role)) {
            throw ApiException.forbidden("管理员账号不能自助注册");
        }
        if (!"OWNER".equals(role) && !"TECHNICIAN".equals(role)) {
            throw ApiException.badRequest("注册身份不合法");
        }

        // 宠主注册即可用；技师要门店审核，先落 PENDING，审核通过才转 ACTIVE 并建技师档案
        boolean needApproval = "TECHNICIAN".equals(role);
        String initialStatus = needApproval ? UserService.STATUS_PENDING : UserService.STATUS_ACTIVE;

        User user = userService.register(username, password, realName, phone, role, initialStatus);
        if (user == null) {
            throw ApiException.badRequest("注册失败，账号可能已被占用");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("userId", user.getUserId());
        result.put("role", user.getRole());
        result.put("roleName", UserService.getRoleName(user.getRole()));
        result.put("status", user.getStatus());
        result.put("statusName", UserService.getStatusName(user.getStatus()));
        result.put("needApproval", needApproval);
        return result;
    }

    /**
     * 当前登录人的资料。
     * 以前是 /api/profile?userId=2 —— 换个数字就能看别人，现在只返回自己。
     */
    @GetMapping("/profile")
    public Map<String, Object> profile() {
        TokenStore.Session session = AuthContext.require();
        User user = dataStore.getUserById(session.userId());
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
        // 技师角色带出 techId，前端刷新页面后才能接着加载待接单列表
        if ("TECHNICIAN".equals(user.getRole())) {
            Technician tech = dataStore.getTechnicianByUserId(user.getUserId());
            if (tech != null) {
                result.put("techId", tech.getTechId());
            }
        }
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
        String passwordRuleViolation = PasswordPolicy.validate(newPassword);
        if (passwordRuleViolation != null) {
            throw ApiException.badRequest(passwordRuleViolation);
        }

        TokenStore.Session session = AuthContext.require();
        int targetUserId;

        if ("adminReset".equals(action)) {
            // 管理员重置他人密码：先过管理员身份
            AuthContext.requireAdmin();
            Integer target = body.integer("targetUserId");
            if (target == null) {
                throw ApiException.badRequest("缺少必要参数");
            }
            targetUserId = target;
        } else {
            // 自己改自己的：只认 token 里的 userId，body 里写别人的 id 也没用
            targetUserId = session.userId();
        }

        User target = dataStore.getUserById(targetUserId);
        if (target == null) {
            throw ApiException.notFound("用户不存在");
        }

        if (!"adminReset".equals(action)) {
            String oldPassword = body.str("oldPassword");
            if (oldPassword == null || oldPassword.isBlank()) {
                throw ApiException.badRequest("请输入原密码");
            }
            if (!passwordHasher.matches(oldPassword, target.getPassword())) {
                throw ApiException.badRequest("原密码输入错误");
            }
        }

        target.setPassword(passwordHasher.encode(newPassword));
        dataStore.updateUser(target);

        // 改密后让该用户的其它会话立即失效：管理员重置则全部踢掉，本人改密保留当前会话
        if ("adminReset".equals(action)) {
            tokenStore.revokeAll(targetUserId);
        } else {
            tokenStore.revokeAllExcept(targetUserId, session.token());
        }
        return Map.of("success", true);
    }
}
