package com.audionovelashero.api.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends DomainException {

    public static final String ERROR_CODE = "business-rule-violation";
    private static final String DEFAULT_TITLE = "Regla de negocio incumplida";

    public BusinessRuleException(String detail) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, ERROR_CODE, DEFAULT_TITLE, detail);
    }

    public BusinessRuleException(String errorCode, String title, String detail) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, errorCode, title, detail);
    }

    public BusinessRuleException(HttpStatus status, String errorCode, String title, String detail) {
        super(status, errorCode, title, detail);
    }
}
