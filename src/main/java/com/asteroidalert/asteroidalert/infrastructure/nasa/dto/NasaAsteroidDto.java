package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record NasaAsteroidDto(

        @JsonProperty("id")
        String id,

        @JsonProperty("name")
        String name,

        @JsonProperty("absolute_magnitude_h")
        double absoluteMagnitudeH,

        @JsonProperty("estimated_diameter")
        NasaEstimatedDiameterDto estimatedDiameter,

        @JsonProperty("is_potentially_hazardous_asteroid")
        boolean isPotentiallyHazardousAsteroid,

        @JsonProperty("close_approach_data")
        List<NasaCloseApproachDto> closeApproachData,

        @JsonProperty("is_sentry_object")
        boolean isSentryObject,

        @JsonProperty("orbital_data")
        OrbitalDataAsteroidDto orbitalDataAsteroidDto

) { }
