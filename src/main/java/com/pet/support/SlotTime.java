package com.pet.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 预约时段的解析工具
 *
 * 时段的文本形式是 "09:00-10:00"，日期是 "2026-12-06"。
 * 自动流转（到点开始、到点完成）要判断当前时间落在哪一段，就需要把两者拼成时间点。
 * 解析失败一律返回 null，由调用方跳过该订单，不允许抛异常把定时任务带崩。
 */
public final class SlotTime {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    private SlotTime() {
    }

    /** 时段开始时间，如 2026-12-06 09:00 */
    public static LocalDateTime start(String appointDate, String timeSlot) {
        LocalTime t = firstTime(timeSlot);
        LocalDate d = date(appointDate);
        return (t == null || d == null) ? null : LocalDateTime.of(d, t);
    }

    /** 时段结束时间，如 2026-12-06 10:00 */
    public static LocalDateTime end(String appointDate, String timeSlot) {
        LocalTime t = secondTime(timeSlot);
        LocalDate d = date(appointDate);
        return (t == null || d == null) ? null : LocalDateTime.of(d, t);
    }

    private static LocalDate date(String text) {
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalTime firstTime(String slot) {
        String[] parts = split(slot);
        return parts == null ? null : parseTime(parts[0]);
    }

    private static LocalTime secondTime(String slot) {
        String[] parts = split(slot);
        return parts == null ? null : parseTime(parts[1]);
    }

    private static String[] split(String slot) {
        if (slot == null) {
            return null;
        }
        String[] parts = slot.trim().split("-");
        return parts.length == 2 ? parts : null;
    }

    private static LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.trim(), HHMM);
        } catch (Exception e) {
            return null;
        }
    }
}
