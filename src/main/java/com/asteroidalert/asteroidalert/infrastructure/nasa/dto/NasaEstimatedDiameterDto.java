package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NasaEstimatedDiameterDto(
        @JsonProperty("kilometers")
        NasaDiameterRangeDto kilometers,

        @JsonProperty("meters")
        NasaDiameterRangeDto meters,

        @JsonProperty("miles")
        NasaDiameterRangeDto miles,

        @JsonProperty("feet")
        NasaDiameterRangeDto feet
) { }
