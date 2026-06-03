package com.asteroidalert.asteroidalert.domain.model.exception;

public class UserNotFoundException extends DomainException{
    public UserNotFoundException(String message) {
        super(message, "USER_NOT_FOUND", 404);
    }
}
