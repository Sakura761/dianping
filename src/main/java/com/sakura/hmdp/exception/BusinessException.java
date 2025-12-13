package com.sakura.hmdp.exception;

import lombok.Getter;

/**
 * Base class for known business failures that should be surfaced to clients.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int statusCode;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

}
