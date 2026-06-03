package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NasaDiameterRangeDto(
        @JsonProperty("estimated_diameter_min")
        double estimatedDiameterMin,

        @JsonProperty("estimated_diameter_max")
        double estimatedDiameterMax
) { }
