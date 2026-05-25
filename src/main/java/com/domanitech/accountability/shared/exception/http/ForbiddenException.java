package com.domanitech.accountability.shared.exception.http;


import com.domanitech.accountability.shared.exception.base.BusinessException;

public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super(message);
    }
}
