package com.asteroidalert.asteroidalert.domain.shared;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.exception.AsteroidNotFoundException;
import com.asteroidalert.asteroidalert.domain.model.exception.DomainException;
import com.asteroidalert.asteroidalert.domain.model.exception.InvalidDateRangeException;
import com.asteroidalert.asteroidalert.domain.model.exception.NasaApiException;
import org.springframework.security.core.context.SecurityContextHolder;

public final class ContextHelper {
    private ContextHelper() {}

    public static String getCurrentUserEmail() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
}
