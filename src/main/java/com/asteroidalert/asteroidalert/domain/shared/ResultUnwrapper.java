package com.asteroidalert.asteroidalert.domain.shared;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.exception.AsteroidNotFoundException;
import com.asteroidalert.asteroidalert.domain.model.exception.DomainException;
import com.asteroidalert.asteroidalert.domain.model.exception.InvalidDateRangeException;
import com.asteroidalert.asteroidalert.domain.model.exception.NasaApiException;

public final class ResultUnwrapper {
    private ResultUnwrapper() {}

    public static <T> T unwrapOrThrow(Result<T> result) {
        return switch (result) {
            case Result.Success<T> s -> s.value();
            case Result.Failure<T> f -> throw resolveException(f);
        };
    }

    private static DomainException resolveException(Result.Failure<?> failure) {
        return switch (failure.errorCode()) {
            case "ASTEROID_NOT_FOUND"  -> new AsteroidNotFoundException(failure.errorMessage());
            case "INVALID_DATE_RANGE",
                 "INVALID_ID",
                 "INVALID_IDS"         -> new InvalidDateRangeException(failure.errorMessage());
            case "NASA_API_ERROR",
                 "NASA_EMPTY_RESPONSE",
                 "NASA_CLIENT_ERROR",
                 "NASA_SERVER_ERROR"   -> new NasaApiException(failure.errorMessage());
            case "REFRESH_TOKEN_INVALID",
                 "REFRESH_TOKEN_EXPIRED",
                 "REFRESH_TOKEN_REVOKED",
                 "REFRESH_TOKEN_REUSE",
                 "USER_NOT_FOUND"      -> new DomainException(
                    failure.errorMessage(),
                    failure.errorCode(),
                    401);
            default                    -> new DomainException(
                    failure.errorMessage(),
                    failure.errorCode(),
                    500);
        };
    }
}
