package com.audionovelashero.api.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends DomainException {

    public static final String ERROR_CODE = "resource-not-found";
    private static final String DEFAULT_TITLE = "Recurso no encontrado";

    public ResourceNotFoundException(String detail) {
        super(HttpStatus.NOT_FOUND, ERROR_CODE, DEFAULT_TITLE, detail);
    }

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(
                HttpStatus.NOT_FOUND,
                ERROR_CODE,
                DEFAULT_TITLE,
                "%s con identificador '%s' no encontrado.".formatted(resourceName, identifier)
        );
    }
}
