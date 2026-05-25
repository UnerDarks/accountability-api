package com.domanitech.accountability.shared.exception.http;


import com.domanitech.accountability.shared.exception.base.BusinessException;

public class NotFoundException extends BusinessException {

    public NotFoundException(String message) {
        super(message);
    }
}

