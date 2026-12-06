package com.pet.web;

import java.util.Map;

/**
 * 请求体读取工具
 *
 * 前端提交的 JSON 字段类型混杂：id 与价格是数字，账号与文本是字符串，
 * 这里统一按「有可能是 String 也有可能是 Number / Boolean」处理，避免控制器里到处强转。
 */
public final class Body {

    private final Map<String, Object> data;

    private Body(Map<String, Object> data) {
        this.data = data;
    }

    public static Body of(Map<String, Object> data) {
        return new Body(data == null ? Map.of() : data);
    }

    public String str(String key) {
        Object v = data.get(key);
        return v == null ? null : String.valueOf(v);
    }

    public String str(String key, String defaultValue) {
        String v = str(key);
        return v == null || v.isBlank() ? defaultValue : v;
    }

    /**
     * 取整数字段
     *
     * JSON 里 1.9 也会被解析成 Double，直接 intValue() 会静默截断成 1 ——
     * 前端传错值时不该「猜测意图」，一律按参数错误拒绝，避免用错误的 id 落库。
     */
    public Integer integer(String key) {
        Object v = data.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof Boolean) {
            throw ApiException.badRequest("参数 " + key + " 应为整数");
        }
        if (v instanceof Number n) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d)) {
                throw ApiException.badRequest("参数 " + key + " 应为整数，不能带小数");
            }
            return n.intValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("参数 " + key + " 应为整数：" + s);
        }
    }

    public int intOr(String key, int defaultValue) {
        Integer v = integer(key);
        return v == null ? defaultValue : v;
    }

    public Double decimal(String key) {
        Object v = data.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof Boolean) {
            throw ApiException.badRequest("参数 " + key + " 应为数字");
        }
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("参数 " + key + " 应为数字：" + s);
        }
    }

    public boolean has(String key) {
        return data.get(key) != null;
    }
}
