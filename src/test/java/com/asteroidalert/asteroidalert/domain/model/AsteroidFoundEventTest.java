package com.asteroidalert.asteroidalert.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AsteroidFoundEventTest {

    private Asteroid buildAsteroid() {
        DiameterRange diameter = new DiameterRange(0.1, 0.5);
        CloseApproach approach = new CloseApproach(LocalDate.now(), 50000, 1000000, 5.0);
        OrbitalData orbitalData = new OrbitalData(
                "ma", "mm", "eo", "sma", "ecc", "inc", "ascNode", "periArg");
        return new Asteroid("1", "Apophis", 22.0, true, diameter, approach, orbitalData);
    }

    @Test
    void shouldGenerateANonNullEventIdWhenNotProvided() {
        Asteroid asteroid = buildAsteroid();
        AsteroidFoundEvent event = new AsteroidFoundEvent(asteroid);

        assertNotNull(event.eventId());
        assertEquals(asteroid, event.asteroid());
    }

    @Test
    void shouldGenerateDifferentEventIdsForDifferentPublications() {
        Asteroid asteroid = buildAsteroid();
        AsteroidFoundEvent first = new AsteroidFoundEvent(asteroid);
        AsteroidFoundEvent second = new AsteroidFoundEvent(asteroid);

        assertNotEquals(first.eventId(), second.eventId());
    }

    @Test
    void shouldKeepExplicitEventIdWhenProvided() {
        AsteroidFoundEvent event = new AsteroidFoundEvent("fixed-id", buildAsteroid());

        assertEquals("fixed-id", event.eventId());
    }
}
