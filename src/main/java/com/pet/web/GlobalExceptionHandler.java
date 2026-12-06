package com.pet.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 全局异常处理
 *
 * 原手写版每个处理器都要自己 try/catch 再拼错误 JSON；这里集中一处，
 * 返回体固定为 {success:false, error:说明}，前端只认这一种形状。
 *
 * 注意分层：能明确归因的异常要各归各位，不能让兜底分支把所有情况都说成
 * 「服务器内部错误」——路径写错是 404，请求体坏了是 400，只有真正没预料到
 * 的异常才是 500。否则排查时会被误导。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(fail(e.getMessage()));
    }

    /** @Valid 校验失败：取第一条字段错误信息返回 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleInvalid(MethodArgumentNotValidException e) {
        FieldError first = e.getBindingResult().getFieldError();
        String message = first == null ? "参数不合法" : first.getDefaultMessage();
        return ResponseEntity.badRequest().body(fail(message));
    }

    /** 请求体不是合法 JSON，或缺必需字段导致反序列化失败 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        return ResponseEntity.badRequest().body(fail("请求体格式错误，需为合法 JSON"));
    }

    /** 路径不存在：既没有对应 Controller，也不是静态资源 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NoResourceFoundException e) {
        log.warn("接口不存在: /{}", e.getResourcePath());
        return ResponseEntity.status(404).body(fail("接口不存在：" + e.getResourcePath()));
    }

    /** 请求没带 Content-Type 或类型不被支持（例如空请求体且无 Content-Type） */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaType(HttpMediaTypeNotSupportedException e) {
        log.warn("不支持的媒体类型: {}", e.getContentType());
        return ResponseEntity.status(415).body(fail("请求需带 Content-Type: application/json"));
    }

    /** 查询参数类型不匹配，例如 ?adminUserId=abc、?userId=1.5（不是整数） */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        String name = e.getName();
        String value = String.valueOf(e.getValue());
        log.warn("参数类型不匹配: {}={}", name, value);
        return ResponseEntity.badRequest().body(fail("参数 " + name + " 格式不正确：" + value));
    }

    /** 数据库约束失败：字段超长、唯一键冲突等。属于请求数据问题，不该回 500 */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleIntegrity(DataIntegrityViolationException e) {
        log.warn("数据约束冲突: {}", e.getMostSpecificCause().getMessage());
        String msg = "数据不符合要求：字段可能超出长度限制，或记录已存在";
        if (e instanceof DuplicateKeyException) {
            msg = "记录已存在，请勿重复提交";
        }
        return ResponseEntity.badRequest().body(fail(msg));
    }

    /** 用错 HTTP 方法，例如对只接受 POST 的接口发 GET */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethod(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(405).body(fail("该接口不支持 " + e.getMethod() + " 方法"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(fail("参数格式错误：" + e.getMessage()));
    }

    /** 真正的未知异常才落到这里，日志留完整堆栈 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        log.error("未预期异常", e);
        return ResponseEntity.internalServerError().body(fail("服务器内部错误，请稍后重试"));
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("error", message);
        return body;
    }
}
