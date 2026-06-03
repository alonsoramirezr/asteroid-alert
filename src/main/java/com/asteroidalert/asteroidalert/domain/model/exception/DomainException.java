package com.asteroidalert.asteroidalert.domain.model.exception;

public class DomainException extends RuntimeException{
    private final String errorCode;
    private final int httpStatus;

    public DomainException(String message, String errorCode, int httpStatus) {
        super(message);
        this.errorCode  = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode()  { return errorCode; }
    public int getHttpStatus()    { return httpStatus; }
}
