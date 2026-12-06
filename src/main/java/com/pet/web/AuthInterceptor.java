package com.pet.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.support.TokenStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 登录校验拦截器
 *
 * 规则很简单：除白名单外，所有 /api/** 请求都必须带有效 token。
 * 校验放在拦截器而不是每个控制器里，好处是「新加的接口默认是关着的」——
 * 忘记加校验的后果是访问不了，而不是裸奔。
 *
 * 白名单只放三类：登录/注册/验证码（进不来就永远进不来）、以及商品与技师目录
 * （未登录也能看，属于公开信息）。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /** 免登录即可访问的路径 */
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/captcha",
            "/api/login",
            "/api/register",
            "/api/items",
            "/api/technicians"
    );

    private final TokenStore tokenStore;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(TokenStore tokenStore, ObjectMapper objectMapper) {
        this.tokenStore = tokenStore;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();

        // 预检请求直接放过，浏览器不会给它带自定义头
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        TokenStore.Session session = tokenStore.resolve(request.getHeader("X-Token"));
        String rejectReason = null;
        int rejectStatus = 401;

        if (session == null) {
            if (!PUBLIC_PATHS.contains(path)) {
                rejectReason = "请先登录";
            }
        } else if (!session.isActive()) {
            // 账号被禁用：即使 token 还在有效期也要挡住
            rejectStatus = 403;
            rejectReason = "账号已被禁用，请联系管理员";
        } else {
            AuthContext.set(session);
        }

        if (rejectReason == null) {
            return true;
        }
        // 拦截器里直接写响应，不依赖异常处理器，行为更确定
        writeError(response, rejectStatus, rejectReason);
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程复用，必须清理，否则下个请求会读到上一个用户身份
        AuthContext.clear();
    }

    private void writeError(HttpServletResponse response, int status, String message) {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("error", message);
        try {
            response.getWriter().write(objectMapper.writeValueAsString(body));
            response.getWriter().flush();
        } catch (Exception ignored) {
            // 响应已断开，无需处理
        }
    }
}
