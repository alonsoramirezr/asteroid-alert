package com.asteroidalert.asteroidalert.domain.model.exception;

public class InvalidDateRangeException extends DomainException{
    public InvalidDateRangeException(String message) {
        super(message, "INVALID_DATE_RANGE", 400);
    }
}
