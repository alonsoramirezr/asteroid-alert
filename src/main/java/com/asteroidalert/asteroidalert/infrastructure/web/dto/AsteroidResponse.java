package com.asteroidalert.asteroidalert.infrastructure.web.dto;

import com.asteroidalert.asteroidalert.domain.model.AlertLevel;
import com.asteroidalert.asteroidalert.domain.model.Asteroid;

public record AsteroidResponse(
        String id,
        String name,
        double absoluteMagnitude,
        boolean potentiallyHazardous,
        double diameterMinKm,
        double diameterMaxKm,
        String closeApproachDate,
        double velocityKmPerHour,
        double missDistanceKm,
        double missDistanceLunar,
        String alertLevel,
        String alertReason,
        String meanAnomaly,
        String meanMotion,
        String epochOsculation,
        String semiMajorAxis,
        String eccentricity,
        String inclination,
        String ascendingNodeLongitud,
        String perihelionArgument
) {
    public static AsteroidResponse from(Asteroid asteroid) {
        AlertLevel alertLevel = asteroid.getAlertLevel();

        return new AsteroidResponse(
                asteroid.getId(),
                asteroid.getName(),
                asteroid.getAbsoluteMagnitude(),
                asteroid.isPotentiallyHazardous(),
                asteroid.getDiameter().minKm(),
                asteroid.getDiameter().maxKm(),
                asteroid.getCloseApproach().date().toString(),
                asteroid.getCloseApproach().velocityKmPerHour(),
                asteroid.getCloseApproach().missDistanceKm(),
                asteroid.getCloseApproach().missDistanceLunar(),
                alertLevel.levelName(),
                alertLevel.reason(),
                asteroid.getOrbitalData().meanAnomaly(),
                asteroid.getOrbitalData().meanMotion(),
                asteroid.getOrbitalData().epochOsculation(),
                asteroid.getOrbitalData().semiMajorAxis(),
                asteroid.getOrbitalData().eccentricity(),
                asteroid.getOrbitalData().inclination(),
                asteroid.getOrbitalData().ascendingNodeLongitud(),
                asteroid.getOrbitalData().perihelionArgument()
        );
    }
}
