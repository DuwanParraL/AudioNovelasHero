package com.audionovelashero.api.common.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends DomainException {

    public static final String ERROR_CODE = "conflict";
    private static final String DEFAULT_TITLE = "Conflicto de estado";

    public ConflictException(String detail) {
        super(HttpStatus.CONFLICT, ERROR_CODE, DEFAULT_TITLE, detail);
    }

    public ConflictException(String errorCode, String detail) {
        super(HttpStatus.CONFLICT, errorCode, DEFAULT_TITLE, detail);
    }
}
