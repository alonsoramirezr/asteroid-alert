package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NasaCloseApproachDto(
        @JsonProperty("close_approach_date")
        String closeApproachDate,

        @JsonProperty("close_approach_date_full")
        String closeApproachDateFull,

        @JsonProperty("relative_velocity")
        NasaVelocityDto relativeVelocity,

        @JsonProperty("miss_distance")
        NasaMissDistanceDto missDistance,

        @JsonProperty("orbiting_body")
        String orbitingBody
) { }
