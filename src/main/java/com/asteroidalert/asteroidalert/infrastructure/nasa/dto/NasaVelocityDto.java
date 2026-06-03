package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NasaVelocityDto(
        @JsonProperty("kilometers_per_second")
        String kilometersPerSecond,

        @JsonProperty("kilometers_per_hour")
        String kilometersPerHour,

        @JsonProperty("miles_per_hour")
        String milesPerHour
) { }
