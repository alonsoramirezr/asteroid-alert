package com.asteroidalert.asteroidalert.domain.model;

public sealed interface AlertLevel
        permits AlertLevel.Low, AlertLevel.Medium, AlertLevel.High, AlertLevel.Critical {

    record Low(String reason) implements AlertLevel {}
    record Medium(String reason) implements AlertLevel {}
    record High(String reason) implements AlertLevel {}
    record Critical(String reason) implements AlertLevel {}

    static AlertLevel calculate(boolean hazardous, DiameterRange diameterRange, CloseApproach approach) {
        if(hazardous && approach.missDistanceLunar() < 10) {
            return new Critical("Lunar distance less than 10 and hazardous is true");
        }

        if(hazardous || approach.missDistanceLunar() < 30) {
            return new High("Lunar distance is less than 30 and hazardous is true");
        }

        if(diameterRange.average() > 0.5 && approach.missDistanceLunar() < 100) {
            return new Medium("the diameter is higher than 0.5KM and the lunar distance is less than 100 moons");
        }

        return new AlertLevel.Low("no threat");
    }

    default String levelName() {
        return switch (this) {
            case Low l      -> "LOW";
            case Medium m   -> "MEDIUM";
            case High h     -> "HIGH";
            case Critical c -> "CRITICAL";
        };
    }

    default String reason() {
        return switch (this) {
            case Low l      -> l.reason();
            case Medium m   -> m.reason();
            case High h     -> h.reason();
            case Critical c -> c.reason();
        };
    }
}
