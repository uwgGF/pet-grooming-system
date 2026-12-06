package com.pet.web;

import com.pet.support.TokenStore;

/**
 * 当前请求的身份上下文
 *
 * 由 {@link AuthInterceptor} 在进入控制器前写入、请求结束后清理。
 * 控制器只从这里取身份，**永远不要相信请求体里的 userId / techId / adminUserId** ——
 * 那些字段是客户端可以随便改的。
 */
public final class AuthContext {

    private static final ThreadLocal<TokenStore.Session> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    static void set(TokenStore.Session session) {
        HOLDER.set(session);
    }

    static void clear() {
        HOLDER.remove();
    }

    /** 未登录时返回 null */
    public static TokenStore.Session current() {
        return HOLDER.get();
    }

    /** 要求已登录，否则 401 */
    public static TokenStore.Session require() {
        TokenStore.Session session = HOLDER.get();
        if (session == null) {
            throw ApiException.unauthorized("请先登录");
        }
        if (!session.isActive()) {
            throw ApiException.forbidden("账号已被禁用，请联系管理员");
        }
        return session;
    }

    /** 要求管理员，否则 401（未登录）/ 403（登录了但不是管理员） */
    public static TokenStore.Session requireAdmin() {
        TokenStore.Session session = require();
        if (!session.isAdmin()) {
            throw ApiException.forbidden("需要管理员权限");
        }
        return session;
    }

    /** 要求本人操作或管理员代操作，否则 403 */
    public static TokenStore.Session requireSelfOrAdmin(int userId) {
        TokenStore.Session session = require();
        if (!session.isAdmin() && session.userId() != userId) {
            throw ApiException.forbidden("无权操作他人数据");
        }
        return session;
    }
}
