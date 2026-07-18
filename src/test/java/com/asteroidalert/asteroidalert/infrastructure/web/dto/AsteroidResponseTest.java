package com.asteroidalert.asteroidalert.infrastructure.web.dto;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.CloseApproach;
import com.asteroidalert.asteroidalert.domain.model.DiameterRange;
import com.asteroidalert.asteroidalert.domain.model.OrbitalData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AsteroidResponseTest {

    private Asteroid buildAsteroid() {
        DiameterRange diameter = new DiameterRange(0.1, 0.5);
        CloseApproach approach = new CloseApproach(LocalDate.of(2026, 1, 1), 50000, 1000000, 5.0);
        OrbitalData orbitalData = new OrbitalData(
                "ma", "mm", "eo", "sma", "ecc", "inc", "ascNode", "periArg");
        return new Asteroid("3542519", "Apophis", 22.0, true, diameter, approach, orbitalData);
    }

    @Test
    void from_shouldMapAllFieldsIncludingOrbitalData() {
        AsteroidResponse response = AsteroidResponse.from(buildAsteroid());

        assertEquals("3542519", response.id());
        assertEquals("Apophis", response.name());
        assertEquals(22.0, response.absoluteMagnitude());
        assertTrue(response.potentiallyHazardous());
        assertEquals(0.1, response.diameterMinKm());
        assertEquals(0.5, response.diameterMaxKm());
        assertEquals("2026-01-01", response.closeApproachDate());
        assertEquals(50000, response.velocityKmPerHour());
        assertEquals(1000000, response.missDistanceKm());
        assertEquals(5.0, response.missDistanceLunar());
        assertEquals("CRITICAL", response.alertLevel());
        assertNotNull(response.alertReason());

        // orbital fields added in this change
        assertEquals("ma", response.meanAnomaly());
        assertEquals("mm", response.meanMotion());
        assertEquals("eo", response.epochOsculation());
        assertEquals("sma", response.semiMajorAxis());
        assertEquals("ecc", response.eccentricity());
        assertEquals("inc", response.inclination());
        assertEquals("ascNode", response.ascendingNodeLongitud());
        assertEquals("periArg", response.perihelionArgument());
    }
}
