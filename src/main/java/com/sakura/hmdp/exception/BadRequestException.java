package com.sakura.hmdp.exception;

/**
 * Indicates the request is invalid or violates business constraints.
 */
public class BadRequestException extends BusinessException {

    public BadRequestException(String message) {
        super(400, message);
    }
}
