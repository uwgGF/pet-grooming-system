package com.pet.support;

/**
 * 业务层提示文案
 *
 * 控制台版用彩色前缀把提示打在终端上；Web 版没有终端可看，
 * 这里只保留纯文本形式，业务层仍用同一套文案，改动收敛在此。
 */
public final class MsgUtils {

    private MsgUtils() {
    }

    public static String error(String msg) {
        return "[错误] " + msg;
    }

    public static String success(String msg) {
        return "[成功] " + msg;
    }

    public static String warn(String msg) {
        return "[提示] " + msg;
    }

    public static String title(String msg) {
        return "== " + msg + " ==";
    }

    /* ---------- 控制台版用于排版的分隔与标记，Web 版保留纯文本形态 ---------- */


    public static String listItem(String msg) {
        return "  · " + msg;
    }

    public static String tag(String label, String value) {
        return "[" + label + "] " + value;
    }

    public static String tag(String msg) {
        return "[" + msg + "]";
    }

    public static String roleTag(String role) {
        return "[" + role + "]";
    }

    public static String statusTag(String status) {
        return "[" + status + "]";
    }

    public static String highlight(String msg) {
        return msg;
    }

    public static String cardDivider() {
        return "------------------------------------------------------------";
    }

    public static String smallDivider() {
        return "----------------------";
    }

    public static String blankLine() {
        return "";
    }
}
