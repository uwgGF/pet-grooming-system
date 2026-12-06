package com.pet.web;

import com.pet.support.CaptchaRenderer;
import com.pet.support.CaptchaStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 图形验证码
 *
 * 前端点「看不清」就重新 GET 一次，每次都是一张新图 + 新标识。
 * 答案只留在服务端（captcha 表），前端拿不到明文，否则等于没做。
 */
@RestController
@RequestMapping("/api")
public class CaptchaController {

    private final CaptchaStore captchaStore;

    public CaptchaController(CaptchaStore captchaStore) {
        this.captchaStore = captchaStore;
    }

    @GetMapping("/captcha")
    public Map<String, Object> captcha() {
        String[] created = captchaStore.create();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("captchaId", created[0]);
        result.put("image", CaptchaRenderer.dataUrl(created[1]));
        result.put("expireIn", captchaStore.ttlSeconds());
        return result;
    }
}
