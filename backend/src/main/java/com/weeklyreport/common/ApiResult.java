package com.weeklyreport.common;

import lombok.Data;

/**
 * 统一 API 响应封装
 * { "code": 200, "msg": "success", "data": {...} }
 */
@Data
public class ApiResult<T> {

    private int code;
    private String msg;
    private T data;

    private ApiResult(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(200, "success", data);
    }

    public static <T> ApiResult<T> ok() {
        return new ApiResult<>(200, "success", null);
    }

    public static <T> ApiResult<T> fail(int code, String msg) {
        return new ApiResult<>(code, msg, null);
    }

    public static <T> ApiResult<T> fail(String msg) {
        return new ApiResult<>(400, msg, null);
    }
}
