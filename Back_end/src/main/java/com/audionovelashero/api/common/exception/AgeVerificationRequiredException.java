package com.audionovelashero.api.common.exception;

import org.springframework.http.HttpStatus;

public class AgeVerificationRequiredException extends DomainException {

    public static final String ERROR_CODE = "age-verification-required";
    private static final String DEFAULT_TITLE = "Verificación de edad requerida";
    private static final String DEFAULT_DETAIL =
            "Este contenido requiere verificación de mayoría de edad (+18).";

    public AgeVerificationRequiredException() {
        super(HttpStatus.FORBIDDEN, ERROR_CODE, DEFAULT_TITLE, DEFAULT_DETAIL);
    }

    public AgeVerificationRequiredException(String detail) {
        super(HttpStatus.FORBIDDEN, ERROR_CODE, DEFAULT_TITLE, detail);
    }
}
