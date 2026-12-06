package com.pet.support;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * 图形验证码的生成与校验
 *
 * 为什么存数据库而不是放内存 Map：
 *   1) 「一次性消费」用 DELETE 的受影响行数判定，是原子的。并发提交同一验证码时
 *      只有一个请求能把那行删掉，另一个必然拿到 0，不会出现双花。
 *   2) 过期判断交给数据库时钟（NOW()），不受应用服务器时间漂移影响。
 *   3) 重启后未过期的验证码仍然有效，不会出现「刷新页面提示验证码错误」的割裂感。
 *
 * 生命周期：有效期 2 分钟，输错 5 次作废，校验成功即刻删除。
 */
@Component
public class CaptchaStore {

    /** 刻意去掉 0 / O / 1 / I / 2 / Z / 5 / S 这类易混淆字符，减少用户看错 */
    private static final char[] ALPHABET = "346789ABCDEFGHJKMNPQRTUVWXY".toCharArray();

    private static final int LENGTH = 4;
    private static final int TTL_SECONDS = 120;
    private static final int MAX_ATTEMPTS = 5;

    private final JdbcTemplate jdbc;
    private final Random random = new Random();

    public CaptchaStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 生成一条验证码记录，返回 [id, 明文答案] */
    public String[] create() {
        // 顺手清理过期记录，避免表无限增长（成本极低，无需单独定时任务）
        jdbc.update("DELETE FROM captcha WHERE expire_at < NOW()");

        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        String code = sb.toString();
        String id = UUID.randomUUID().toString();

        jdbc.update("INSERT INTO captcha (captcha_id, code, expire_at) "
                        + "VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? SECOND))",
                id, code, TTL_SECONDS);

        // 控制台留一份明文，方便本机演示时不依赖肉眼识图、也便于自动化测试
        System.out.println("[验证码] " + id + " = " + code);
        return new String[]{id, code};
    }

    /**
     * 校验并消费验证码
     *
     * @return true 表示验证码正确且尚未过期（此时该记录已被删除，不能复用）
     */
    public boolean verify(String captchaId, String input) {
        if (captchaId == null || captchaId.isBlank() || input == null || input.isBlank()) {
            return false;
        }
        String id = captchaId.trim();
        String answer = input.trim().toUpperCase();

        // 原子消费：条件里同时卡「答案正确」与「未过期」，删到 1 行才算通过
        int consumed = jdbc.update(
                "DELETE FROM captcha WHERE captcha_id = ? AND code = ? AND expire_at > NOW()",
                id, answer);
        if (consumed > 0) {
            return true;
        }

        // 答案错误：累计次数，超过上限直接作废（防暴力猜解 4 位码）
        jdbc.update("UPDATE captcha SET attempts = attempts + 1 WHERE captcha_id = ?", id);
        jdbc.update("DELETE FROM captcha WHERE captcha_id = ? AND attempts >= ?", id, MAX_ATTEMPTS);
        return false;
    }

    /** 便于定位问题：某条验证码当前状态（仅调试用，不对外暴露） */
    public List<String> describe(String captchaId) {
        return jdbc.query("SELECT CONCAT(code, '|', expire_at, '|', attempts) FROM captcha "
                        + "WHERE captcha_id = ?",
                (rs, rowNum) -> rs.getString(1), captchaId);
    }

    public int ttlSeconds() {
        return TTL_SECONDS;
    }
}
