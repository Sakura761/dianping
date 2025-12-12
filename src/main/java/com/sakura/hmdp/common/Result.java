package com.sakura.hmdp.common;

import lombok.Data;

/**
 * Simple generic response wrapper to keep controller return values consistent.
 */
@Data
public class Result<T> {

    private Integer code;
    private String message;
    private T data;
    private boolean success;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        return ok(data, "success");
    }

    public static <T> Result<T> ok(T data, String message) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        result.setSuccess(true);
        return result;
    }

    public static <T> Result<T> fail(String message) {
        return fail(500, message);
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setSuccess(false);
        return result;
    }
}
