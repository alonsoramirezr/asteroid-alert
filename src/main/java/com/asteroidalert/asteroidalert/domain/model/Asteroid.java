package com.asteroidalert.asteroidalert.domain.model;

import lombok.Getter;

@Getter
public class Asteroid {

    private final String id;
    private final String name;
    private double absoluteMagnitude;
    private boolean potentiallyHazardous;
    private final DiameterRange diameter;
    private final CloseApproach closeApproach;
    private final AlertLevel alertLevel;
    private final OrbitalData orbitalData;

    public Asteroid(String id, String name, double absoluteMagnitude, boolean potentiallyHazardous, DiameterRange diameter,
                    CloseApproach closeApproach, OrbitalData orbitalData) {
        this.id = id;
        this.name = name;
        this.absoluteMagnitude = absoluteMagnitude;
        this.potentiallyHazardous = potentiallyHazardous;
        this.diameter = diameter;
        this.closeApproach = closeApproach;
        this.alertLevel = AlertLevel.calculate(potentiallyHazardous, diameter, closeApproach);
        this.orbitalData = orbitalData;
    }
}
