package com.asteroidalert.asteroidalert.infrastructure.nasa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OrbitalDataAsteroidDto(

        @JsonProperty("mean_anomaly")
        String meanAnomaly,

        @JsonProperty("mean_motion")
        String meanMotion,

        @JsonProperty("epoch_osculation")
        String epochOsculation,

        @JsonProperty("semi_major_axis")
        String semiMajorAxis,

        @JsonProperty("eccentricity")
        String eccentricity,

        @JsonProperty("inclination")
        String inclination,

        @JsonProperty("ascending_node_longitude")
        String ascendingNodeLongitud,

        @JsonProperty("perihelion_argument")
        String perihelionArgument
) { }
