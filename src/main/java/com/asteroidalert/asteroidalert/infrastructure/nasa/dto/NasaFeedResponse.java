package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public record NasaFeedResponse(

        @JsonProperty("element_count")
        int elementCount,

        @JsonProperty("near_earth_objects")
        Map<String, List<NasaAsteroidDto>> nearEarthObjects
) {}
