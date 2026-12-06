package com.pet.view;

/**
 * 控制台美化工具类
 * 提供ANSI颜色、分隔线、卡片式布局等格式化方法
 */
public class ConsoleUtils {

    // ==================== ANSI颜色代码 ====================
    public static final String RESET  = "\u001B[0m";
    public static final String RED    = "\u001B[31m";
    public static final String GREEN  = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE   = "\u001B[34m";
    public static final String PURPLE = "\u001B[35m";
    public static final String CYAN   = "\u001B[36m";
    public static final String WHITE  = "\u001B[37m";
    public static final String BOLD   = "\u001B[1m";

    // ==================== 分隔线 ====================
    public static final String LINE = "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
    public static final String LINE_DOUBLE = "════════════════════════════════════════";

    /** 彩色标题 */
    public static String title(String text) {
        return BOLD + CYAN + "【 " + text + " 】" + RESET;
    }

    /** 成功提示 */
    public static String success(String text) {
        return GREEN + text + RESET;
    }

    /** 错误提示 */
    public static String error(String text) {
        return RED + text + RESET;
    }

    /** 警告提示 */
    public static String warn(String text) {
        return YELLOW + text + RESET;
    }

    /** 高亮文字 */
    public static String highlight(String text) {
        return BOLD + WHITE + text + RESET;
    }

    /** 标签 */
    public static String tag(String label, String value) {
        return CYAN + label + RESET + " " + value;
    }

    /** 状态标签 */
    public static String statusTag(String status) {
        switch (status) {
            case "PENDING":     return YELLOW + "[待接单]" + RESET;
            case "IN_SERVICE":  return BLUE + "[服务中]" + RESET;
            case "COMPLETED":   return GREEN + "[已完成]" + RESET;
            case "CANCELLED":   return RED + "[已取消]" + RESET;
            case "ACTIVE":      return GREEN + "[正常]" + RESET;
            case "DISABLED":    return RED + "[已禁用]" + RESET;
            case "ON_DUTY":     return GREEN + "[在岗]" + RESET;
            case "OFF_DUTY":    return RED + "[离岗]" + RESET;
            case "上架":         return GREEN + "[上架]" + RESET;
            case "下架":         return RED + "[下架]" + RESET;
            default:            return "[" + status + "]";
        }
    }

    /** 角色标签 */
    public static String roleTag(String role) {
        switch (role) {
            case "OWNER":       return CYAN + "宠主" + RESET;
            case "TECHNICIAN":  return PURPLE + "洗护技师" + RESET;
            case "ADMIN":       return RED + BOLD + "门店管理员" + RESET;
            default:            return role;
        }
    }

    /** 菜单项 */
    public static String menuItem(String num, String text) {
        return "  " + BOLD + GREEN + num + RESET + ". " + text;
    }

    /** 欢迎横幅 */
    public static void printBanner() {
        System.out.println();
        System.out.println(BOLD + CYAN + "  ╔══════════════════════════════════════════╗" + RESET);
        System.out.println(BOLD + CYAN + "  ║                                          ║" + RESET);
        System.out.println(BOLD + CYAN + "  ║    🐾 线上宠物洗护预约服务系统          ║" + RESET);
        System.out.println(BOLD + CYAN + "                                            ║" + RESET);
        System.out.println(BOLD + CYAN + "  ║       Online Pet Grooming System         ║" + RESET);
        System.out.println(BOLD + CYAN + "  ║                                          ║" + RESET);
        System.out.println(BOLD + CYAN + "  ╚══════════════════════════════════════════╝" + RESET);
        System.out.println();
    }

    /** 卡片分隔 */
    public static void cardDivider() {
        System.out.println("  " + LINE);
    }

    /** 小分隔 */
    public static void smallDivider() {
        System.out.println("  ───────────────────────────────────────");
    }

    /** 空行 */
    public static void blankLine() {
        System.out.println();
    }

    /** 输入提示 */
    public static String prompt(String text) {
        return YELLOW + "  ▶ " + RESET + text;
    }

    /** 编号列表项 */
    public static String listItem(String text) {
        return "    " + CYAN + "●" + RESET + " " + text;
    }
}
