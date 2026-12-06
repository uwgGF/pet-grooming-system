package com.pet.support;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * 输入格式校验
 *
 * 只做「格式是否合法」的判断，不碰业务规则（技师是否在岗、时段是否被占）。
 * 之所以要单独一层：原先把用户输入直接塞进 SQL 的 DATE 列，非法日期会触发
 * 数据库异常并被兜底成 500，看起来像服务端崩溃，实际是参数问题。
 */
public final class Validators {

    /** HH:mm-HH:mm，小时 00-23，分钟 00-59 */
    private static final Pattern SLOT =
            Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d-([01]\\d|2[0-3]):[0-5]\\d$");

    /** 中国大陆手机号 */
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");

    private Validators() {
    }

    /** 严格 ISO 日期（yyyy-MM-dd），且能构成真实存在的日期 */
    public static boolean isIsoDate(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        try {
            LocalDate.parse(text.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /** 时段格式合法，且开始时间早于结束时间 */
    public static boolean isValidSlot(String text) {
        if (text == null) {
            return false;
        }
        String s = text.trim();
        if (!SLOT.matcher(s).matches()) {
            return false;
        }
        int start = hhmm(s.substring(0, 5));
        int end = hhmm(s.substring(6, 11));
        return start < end;
    }

    private static int hhmm(String hm) {
        return Integer.parseInt(hm.substring(0, 2)) * 60 + Integer.parseInt(hm.substring(3));
    }

    /** 是否早于今天（过去的日期不接受预约） */
    public static boolean isPastDate(String text) {
        return LocalDate.parse(text.trim()).isBefore(LocalDate.now());
    }

    public static boolean isPhone(String text) {
        return text != null && PHONE.matcher(text.trim()).matches();
    }

    /** 是否超出字段长度上限（null 视为未填，不算超长） */
    public static boolean tooLong(String text, int max) {
        return text != null && text.trim().length() > max;
    }
}
