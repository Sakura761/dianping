package com.sakura.hmdp.exception;

/**
 * Indicates the requested resource does not exist.
 */
public class NotFoundException extends BusinessException {

    public NotFoundException(String message) {
        super(404, message);
    }
}
