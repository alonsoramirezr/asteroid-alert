package com.asteroidalert.asteroidalert.infrastructure.persistence.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "asteroid_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsteroidHistoryEntity {

    @Id
    @Column(nullable = false, length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String idAsteroid;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "absolute_magnitude", nullable = false)
    private Double absoluteMagnitude;

    @Column(name = "potentially_hazardous", nullable = false)
    private Boolean potentiallyHazardous;

    @Column(name = "diameter_min_km", nullable = false)
    private Double diameterMinKm;

    @Column(name = "diameter_max_km", nullable = false)
    private Double diameterMaxKm;

    @Column(name = "close_approach_date")
    private String closeApproachDate;

    @Column(name = "velocity_km_per_hour", nullable = false)
    private Double velocityKmPerHour;

    @Column(name = "miss_distance_km", nullable = false)
    private Double missDistanceKm;

    @Column(name = "miss_distance_lunar", nullable = false)
    private Double missDistanceLunar;

    @Column(name = "alert_level")
    private String alertLevel;

    @Column(name = "alert_reason")
    private String alertReason;

    @Column(name = "mean_anomaly")
    private String meanAnomaly;

    @Column(name = "mean_motion")
    private String meanMotion;

    @Column(name = "epoch_osculation")
    private String epochOsculation;

    @Column(name = "semi_major_axis")
    private String semiMajorAxis;

    @Column(name = "eccentricity")
    private String eccentricity;

    @Column(name = "inclination")
    private String inclination;

    @Column(name = "ascending_node_longitud")
    private String ascendingNodeLongitud;

    @Column(name = "perihelion_argument")
    private String perihelionArgument;

    @Column(name = "searched_at", nullable = false)
    private LocalDateTime searchedAt;

}
