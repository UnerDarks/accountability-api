package com.domanitech.accountability.shared.exception.http;


import com.domanitech.accountability.shared.exception.base.BusinessException;

public class ConflictException extends BusinessException {
    public ConflictException(String message) {
        super(message);
    }

    public static class UnauthorizedException extends BusinessException {

        public UnauthorizedException(String message) {
            super(message);
        }
    }
}
