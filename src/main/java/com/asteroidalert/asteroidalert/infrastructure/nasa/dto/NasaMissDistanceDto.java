package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NasaMissDistanceDto(
        @JsonProperty("astronomical")
        String astronomical,

        @JsonProperty("lunar")
        String lunar,

        @JsonProperty("kilometers")
        String kilometers,

        @JsonProperty("miles")
        String miles
) { }
