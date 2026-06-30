package com.hrbackend.auth.exception;

/**
 * Exception thrown when a password reset token has expired.
 */
public class TokenExpiredException extends RuntimeException {

    public TokenExpiredException(String message) {
        super(message);
    }
}
