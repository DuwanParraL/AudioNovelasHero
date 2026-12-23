package com.audionovelashero.api.common.exception;

import java.util.Objects;
import org.springframework.http.HttpStatus;

public abstract class DomainException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final String title;

    protected DomainException(HttpStatus status, String errorCode, String title, String detail) {
        super(detail);
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
    }

    protected DomainException(
            HttpStatus status,
            String errorCode,
            String title,
            String detail,
            Throwable cause
    ) {
        super(detail, cause);
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getTitle() {
        return title;
    }
}
