package com.domanitech.accountability.shared.exception.http;

import com.domanitech.accountability.shared.exception.base.BusinessException;

public class BadRequestException extends BusinessException {
    public BadRequestException(String message) {
        super(message);
    }
}
