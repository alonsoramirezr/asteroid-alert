package com.asteroidalert.asteroidalert.domain.model;

import java.util.UUID;

public record AsteroidFoundEvent(String eventId, Asteroid asteroid) {
    public AsteroidFoundEvent(Asteroid asteroid) {
        this(UUID.randomUUID().toString(), asteroid);
    }
}
