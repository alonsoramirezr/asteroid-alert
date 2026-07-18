package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.CloseApproach;
import com.asteroidalert.asteroidalert.domain.model.DiameterRange;
import com.asteroidalert.asteroidalert.domain.model.OrbitalData;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.AsteroidHistoryEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AsteroidHistoryRepositoryAdapterTest {

    private AsteroidHistoryJpaRepository jpaRepository;
    private AsteroidHistoryRepositoryAdapter adapter;

    private Asteroid buildAsteroid() {
        DiameterRange diameter = new DiameterRange(0.1, 0.5);
        CloseApproach approach = new CloseApproach(LocalDate.of(2026, 1, 1), 50000, 1000000, 5.0);
        OrbitalData orbitalData = new OrbitalData(
                "ma", "mm", "eo", "sma", "ecc", "inc", "ascNode", "periArg");
        return new Asteroid("3542519", "Apophis", 22.0, true, diameter, approach, orbitalData);
    }

    @BeforeEach
    void setUp() {
        jpaRepository = mock(AsteroidHistoryJpaRepository.class);
        adapter = new AsteroidHistoryRepositoryAdapter(jpaRepository);
    }

    @Test
    void shouldSaveNewAsteroidHistoryWhenEventIdNotYetProcessed() {
        Asteroid asteroid = buildAsteroid();
        when(jpaRepository.existsById("event-1")).thenReturn(false);
        when(jpaRepository.save(any(AsteroidHistoryEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Asteroid result = adapter.save("event-1", asteroid);

        ArgumentCaptor<AsteroidHistoryEntity> captor = ArgumentCaptor.forClass(AsteroidHistoryEntity.class);
        verify(jpaRepository).save(captor.capture());

        AsteroidHistoryEntity saved = captor.getValue();
        assertEquals("event-1", saved.getId());
        assertEquals("3542519", saved.getIdAsteroid());
        assertEquals("Apophis", saved.getName());
        assertEquals(22.0, saved.getAbsoluteMagnitude());
        assertTrue(saved.getPotentiallyHazardous());
        assertEquals(0.1, saved.getDiameterMinKm());
        assertEquals(0.5, saved.getDiameterMaxKm());
        assertEquals("2026-01-01", saved.getCloseApproachDate());
        assertEquals(50000, saved.getVelocityKmPerHour());
        assertEquals(1000000, saved.getMissDistanceKm());
        assertEquals(5.0, saved.getMissDistanceLunar());
        assertEquals("CRITICAL", saved.getAlertLevel());
        assertEquals("ma", saved.getMeanAnomaly());
        assertEquals("mm", saved.getMeanMotion());
        assertEquals("eo", saved.getEpochOsculation());
        assertEquals("sma", saved.getSemiMajorAxis());
        assertEquals("ecc", saved.getEccentricity());
        assertEquals("inc", saved.getInclination());
        assertEquals("ascNode", saved.getAscendingNodeLongitud());
        assertEquals("periArg", saved.getPerihelionArgument());
        assertNotNull(saved.getSearchedAt());

        // the returned domain asteroid must keep the real NASA id, not the eventId
        assertEquals("3542519", result.getId());
    }

    @Test
    void shouldNotInsertDuplicateWhenEventIdAlreadyProcessed() {
        when(jpaRepository.existsById("event-1")).thenReturn(true);

        Asteroid result = adapter.save("event-1", buildAsteroid());

        verify(jpaRepository, never()).save(any());
        assertEquals("3542519", result.getId());
    }

    @Test
    void toDomain_shouldMapEntityBackToAsteroidCorrectly() {
        AsteroidHistoryEntity entity = AsteroidHistoryEntity.builder()
                .id("event-1")
                .idAsteroid("42")
                .name("Bennu")
                .absoluteMagnitude(20.5)
                .potentiallyHazardous(false)
                .diameterMinKm(0.2)
                .diameterMaxKm(0.4)
                .closeApproachDate("2026-05-01")
                .velocityKmPerHour(40000.0)
                .missDistanceKm(500000.0)
                .missDistanceLunar(50.0)
                .alertLevel("LOW")
                .alertReason("no threat")
                .meanAnomaly("ma")
                .meanMotion("mm")
                .epochOsculation("eo")
                .semiMajorAxis("sma")
                .eccentricity("ecc")
                .inclination("inc")
                .ascendingNodeLongitud("asc")
                .perihelionArgument("peri")
                .searchedAt(LocalDateTime.now())
                .build();

        Asteroid asteroid = AsteroidHistoryRepositoryAdapter.toDomain(entity);

        assertEquals("42", asteroid.getId());
        assertEquals("Bennu", asteroid.getName());
        assertEquals(20.5, asteroid.getAbsoluteMagnitude());
        assertFalse(asteroid.isPotentiallyHazardous());
        assertEquals(0.2, asteroid.getDiameter().minKm());
        assertEquals(0.4, asteroid.getDiameter().maxKm());
        assertEquals(LocalDate.of(2026, 5, 1), asteroid.getCloseApproach().date());
        assertEquals("ma", asteroid.getOrbitalData().meanAnomaly());
        assertEquals("peri", asteroid.getOrbitalData().perihelionArgument());
    }
}
