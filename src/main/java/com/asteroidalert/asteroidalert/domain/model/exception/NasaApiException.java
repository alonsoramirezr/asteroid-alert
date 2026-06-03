package com.asteroidalert.asteroidalert.domain.model.exception;

public class NasaApiException extends DomainException{
    public NasaApiException(String message) {
        super(message, "NASA_API_ERROR", 503);
    }
}
