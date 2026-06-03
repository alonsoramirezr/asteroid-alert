package com.asteroidalert.asteroidalert.domain.model.exception;

public class AsteroidNotFoundException extends DomainException{
    public AsteroidNotFoundException(String message) {
        super(message, "ASTEROID_NOT_FOUND", 404);
    }
}
