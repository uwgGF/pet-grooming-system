package com.pet.support;

/**
 * 密码复杂度规则（设置新密码时统一校验）
 *
 * 规则：8-20 位，须同时包含字母、数字、符号，不允许空格与中文字符。
 * 只约束「设置新密码」的场景（注册、改密、管理员建号/重置），
 * 登录不做校验 —— 否则规则上线前建的老账号会直接登不进来。
 *
 * 前端 {@code index.html} 的 {@code checkPasswordPolicy()} 是这里的镜像实现，
 * 两边规则必须同步修改，前端只负责即时提示，真正的拦截在服务端。
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 20;

    /** 展示给用户的一句话规则说明 */
    public static final String RULE_TEXT =
            MIN_LENGTH + "-" + MAX_LENGTH + " 位，须同时包含字母、数字和符号";

    private PasswordPolicy() {
    }

    /**
     * 校验密码是否符合规则。
     *
     * @return 符合规则返回 {@code null}；否则返回第一条不满足的规则说明
     */
    public static String validate(String password) {
        if (password == null || password.isEmpty()) {
            return "请输入密码";
        }
        if (password.length() < MIN_LENGTH) {
            return "密码至少 " + MIN_LENGTH + " 位";
        }
        if (password.length() > MAX_LENGTH) {
            return "密码最多 " + MAX_LENGTH + " 位";
        }

        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            // 32 是空格，33 以下为控制字符；126 以上进入全角与中文区段
            if (c < 33 || c > 126) {
                return "密码只能使用英文、数字和英文符号，不能含空格或中文";
            }
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                hasLetter = true;
            } else if (c >= '0' && c <= '9') {
                hasDigit = true;
            } else {
                hasSymbol = true;
            }
        }

        if (!hasLetter) {
            return "密码需包含至少 1 个字母";
        }
        if (!hasDigit) {
            return "密码需包含至少 1 个数字";
        }
        if (!hasSymbol) {
            return "密码需包含至少 1 个符号，例如 ! @ # _ -";
        }
        return null;
    }

    /** 合规返回 true，供只需要布尔判断的调用方使用 */
    public static boolean isAcceptable(String password) {
        return validate(password) == null;
    }
}
