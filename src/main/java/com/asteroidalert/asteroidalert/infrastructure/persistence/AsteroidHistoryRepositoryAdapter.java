package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.domain.model.exception.UserNotFoundException;
import com.asteroidalert.asteroidalert.domain.ports.out.AsteroidHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.domain.ports.out.SearchHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.AsteroidHistoryEntity;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.SearchHistoryEntity;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.UserEntity;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class AsteroidHistoryRepositoryAdapter implements AsteroidHistoryRepositoryPort {

    private final AsteroidHistoryJpaRepository asteroidHistoryJpaRepository;

    public AsteroidHistoryRepositoryAdapter(AsteroidHistoryJpaRepository asteroidHistoryJpaRepository) {
        this.asteroidHistoryJpaRepository = asteroidHistoryJpaRepository;
    }


    @Override
    public Asteroid save(String eventId, Asteroid asteroid) {
        if (asteroidHistoryJpaRepository.existsById(eventId)) {
            return asteroid;
        }
        return toDomain(asteroidHistoryJpaRepository.save(toEntity(eventId, asteroid)));
    }

    public static AsteroidHistoryEntity toEntity(String eventId, Asteroid asteroid) {
        return AsteroidHistoryEntity.builder()
                .id(eventId)
                .idAsteroid(asteroid.getId())
                .name(asteroid.getName())
                .absoluteMagnitude(asteroid.getAbsoluteMagnitude())
                .potentiallyHazardous(asteroid.isPotentiallyHazardous())
                .diameterMinKm(asteroid.getDiameter().minKm())
                .diameterMaxKm(asteroid.getDiameter().maxKm())
                .closeApproachDate(asteroid.getCloseApproach().date().toString())
                .velocityKmPerHour(asteroid.getCloseApproach().velocityKmPerHour())
                .missDistanceKm(asteroid.getCloseApproach().missDistanceKm())
                .missDistanceLunar(asteroid.getCloseApproach().missDistanceLunar())
                .alertLevel(asteroid.getAlertLevel().levelName())
                .alertReason(asteroid.getAlertLevel().reason())
                .meanAnomaly(asteroid.getOrbitalData().meanAnomaly())
                .meanMotion(asteroid.getOrbitalData().meanMotion())
                .epochOsculation(asteroid.getOrbitalData().epochOsculation())
                .semiMajorAxis(asteroid.getOrbitalData().semiMajorAxis())
                .eccentricity(asteroid.getOrbitalData().eccentricity())
                .inclination(asteroid.getOrbitalData().inclination())
                .ascendingNodeLongitud(asteroid.getOrbitalData().ascendingNodeLongitud())
                .perihelionArgument(asteroid.getOrbitalData().perihelionArgument())
                .searchedAt(LocalDateTime.now())
                .build();
    }

    public static Asteroid toDomain(AsteroidHistoryEntity e) {
        return new Asteroid(
                e.getIdAsteroid(),
                e.getName(),
                e.getAbsoluteMagnitude(),
                e.getPotentiallyHazardous(),
                new DiameterRange(
                        e.getDiameterMinKm(),
                        e.getDiameterMaxKm()
                ),
                new CloseApproach(
                        LocalDate.parse(e.getCloseApproachDate()),
                        e.getVelocityKmPerHour(),
                        e.getMissDistanceKm(),
                        e.getMissDistanceLunar()
                ),
                new OrbitalData(
                        e.getMeanAnomaly(),
                        e.getMeanMotion(),
                        e.getEpochOsculation(),
                        e.getSemiMajorAxis(),
                        e.getEccentricity(),
                        e.getInclination(),
                        e.getAscendingNodeLongitud(),
                        e.getPerihelionArgument()
                )
        );
    }
}
