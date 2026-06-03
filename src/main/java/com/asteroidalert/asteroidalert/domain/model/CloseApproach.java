package com.asteroidalert.asteroidalert.domain.model;

import java.time.LocalDate;

public record CloseApproach(LocalDate date, double velocityKmPerHour, double missDistanceKm, double missDistanceLunar) {

    public boolean isVeryClose() {
        return missDistanceLunar < 10;
    }
}
