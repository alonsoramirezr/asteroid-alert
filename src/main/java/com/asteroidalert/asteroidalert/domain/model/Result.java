package com.asteroidalert.asteroidalert.domain.model;

import java.util.Optional;

public sealed interface Result<T>
        permits Result.Success, Result.Failure {

    record Success<T>(T value) implements Result<T> {}
    record Failure<T>(String errorMessage, String errorCode) implements Result<T> {}

    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    static <T> Result<T> ok(T value) {
        return new Success<>(value);
    }

    static <T> Result<T> fail(String message, String code) {
        return new Failure<>(message, code);
    }

    default Optional<T> getValueOrEmpty() {
        if (this instanceof Success<T>(T value)) {
            return Optional.of(value);
        }
        return Optional.empty();
    }
}
