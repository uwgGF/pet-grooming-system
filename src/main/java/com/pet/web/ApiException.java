package com.pet.web;

/**
 * 业务异常
 *
 * 控制器不再逐处拼错误 JSON，需要拒绝请求时直接抛出，由 GlobalExceptionHandler 统一转成响应。
 * 携带 HTTP 状态码，前端据此区分「参数错 / 无权限 / 不存在」。
 */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(400, message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(401, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(403, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, message);
    }
}
