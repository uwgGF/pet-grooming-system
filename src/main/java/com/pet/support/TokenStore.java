package com.pet.support;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;

/**
 * 登录会话凭证（token）的签发与校验
 *
 * 设计要点：
 *   1. token 由 SecureRandom 生成，48 位十六进制，猜不到也撞不上；
 *   2. 身份只认 token，不认前端传的 userId —— 这是这套改造的核心；
 *   3. 会话存库而非内存：重启不掉线、多实例一致、可随时吊销；
 *   4. 有效期 2 小时，剩余不足 30 分钟时自动续期（每次请求最多写一次库）。
 */
@Component
public class TokenStore {

    /** 会话有效期（分钟） */
    private static final int TTL_MINUTES = 120;
    /** 剩余时间少于这个秒数就续期，避免每个请求都写库 */
    private static final int RENEW_THRESHOLD_SECONDS = 30 * 60;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private final JdbcTemplate jdbc;

    public TokenStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 会话主体：一次请求内的身份，不含任何可被前端复用的敏感信息 */
    public record Session(int userId, String username, String role, String status, String token) {
        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }

        public boolean isTechnician() {
            return "TECHNICIAN".equals(role);
        }

        public boolean isActive() {
            return "ACTIVE".equals(status);
        }
    }

    /**
     * 签发会话。登录成功后调用。
     * 同一用户可以有多个会话（手机 + 电脑），互不影响。
     */
    public String issue(int userId) {
        String token = randomToken();
        jdbc.update("INSERT INTO session_token(token, user_id, expire_at) "
                + "VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? MINUTE))", token, userId, TTL_MINUTES);
        return token;
    }

    /**
     * 校验 token 并返回身份。无效 / 过期 / 用户不存在都返回 null。
     *
     * 用 JOIN 而不是把 role 冗余在会话表里，好处是角色变更、账号禁用立刻生效，
     * 不需要回头清理历史会话。
     */
    public Session resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        List<Session> rows = jdbc.query(
                "SELECT t.user_id, u.username, u.role, u.status, t.token "
                        + "FROM session_token t JOIN users u ON t.user_id = u.user_id "
                        + "WHERE t.token = ? AND t.expire_at > NOW()",
                (rs, rowNum) -> new Session(rs.getInt("user_id"), rs.getString("username"),
                        rs.getString("role"), rs.getString("status"), rs.getString("token")),
                token);
        if (rows.isEmpty()) {
            // 过期或被吊销：顺手删掉，避免表无限膨胀
            jdbc.update("DELETE FROM session_token WHERE token = ?", token);
            return null;
        }
        renewIfNeeded(token);
        return rows.get(0);
    }

    /** 剩余时间不多时续期，让「一直在用」的会话不掉线 */
    private void renewIfNeeded(String token) {
        jdbc.update("UPDATE session_token SET expire_at = DATE_ADD(NOW(), INTERVAL ? MINUTE) "
                        + "WHERE token = ? AND TIMESTAMPDIFF(SECOND, NOW(), expire_at) < ?",
                TTL_MINUTES, token, RENEW_THRESHOLD_SECONDS);
    }

    /** 登出：只吊销当前这一个会话 */
    public void revoke(String token) {
        if (token != null && !token.isBlank()) {
            jdbc.update("DELETE FROM session_token WHERE token = ?", token);
        }
    }

    /** 改密码 / 账号被禁用时，把该用户的其它会话全部踢下线 */
    public void revokeAllExcept(int userId, String keepToken) {
        jdbc.update("DELETE FROM session_token WHERE user_id = ? AND token <> ?",
                userId, keepToken == null ? "" : keepToken);
    }

    public void revokeAll(int userId) {
        jdbc.update("DELETE FROM session_token WHERE user_id = ?", userId);
    }

    /** 清理过期会话，供启动时与定时任务调用 */
    public int purgeExpired() {
        return jdbc.update("DELETE FROM session_token WHERE expire_at < NOW()");
    }

    /** 当前在线会话数（后台可展示，也方便测试断言） */
    public int countActive() {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM session_token WHERE expire_at > NOW()", Integer.class);
        return n == null ? 0 : n;
    }

    private String randomToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }
}
