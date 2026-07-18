package com.asteroidalert.asteroidalert.domain.shared;

import org.springframework.security.core.context.SecurityContextHolder;

public final class ContextHelper {
    private ContextHelper() {}

    public static String getCurrentUserEmail() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
}
