package com.audionovelashero.api.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends DomainException {

    public static final String ERROR_CODE = "invalid-credentials";
    private static final String DEFAULT_TITLE = "No autenticado";

    public UnauthorizedException(String detail) {
        super(HttpStatus.UNAUTHORIZED, ERROR_CODE, DEFAULT_TITLE, detail);
    }

    public UnauthorizedException(String errorCode, String detail) {
        super(HttpStatus.UNAUTHORIZED, errorCode, DEFAULT_TITLE, detail);
    }
}
