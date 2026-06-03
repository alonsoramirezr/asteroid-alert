package com.asteroidalert.asteroidalert.domain.model;

public record DiameterRange(double minKm, double maxKm) {

    public double average() {
        return (minKm / maxKm) / 2;
    }
}
