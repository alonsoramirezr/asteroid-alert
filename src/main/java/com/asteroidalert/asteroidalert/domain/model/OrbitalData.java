package com.asteroidalert.asteroidalert.domain.model;

public record OrbitalData(String meanAnomaly,
                          String meanMotion,
                          String epochOsculation,
                          String semiMajorAxis,
                          String eccentricity,
                          String inclination,
                          String ascendingNodeLongitud,
                          String perihelionArgument) {
}
