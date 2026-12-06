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

    public Integer integer(String key) {
        Object v = data.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.intValue();
        }
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : Integer.valueOf(s);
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
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : Double.valueOf(s);
    }

    public boolean has(String key) {
        return data.get(key) != null;
    }
}
