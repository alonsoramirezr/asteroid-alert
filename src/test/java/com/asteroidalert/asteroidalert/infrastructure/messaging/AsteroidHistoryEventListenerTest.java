package com.asteroidalert.asteroidalert.infrastructure.messaging;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.AsteroidFoundEvent;
import com.asteroidalert.asteroidalert.domain.model.CloseApproach;
import com.asteroidalert.asteroidalert.domain.model.DiameterRange;
import com.asteroidalert.asteroidalert.domain.model.OrbitalData;
import com.asteroidalert.asteroidalert.domain.ports.out.AsteroidHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.infrastructure.messaging.sub.AsteroidHistoryEventListener;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AsteroidHistoryEventListenerTest {

    private Asteroid buildAsteroid() {
        DiameterRange diameter = new DiameterRange(0.1, 0.5);
        CloseApproach approach = new CloseApproach(LocalDate.now(), 50000, 1000000, 5.0);
        OrbitalData orbitalData = new OrbitalData(
                "ma", "mm", "eo", "sma", "ecc", "inc", "ascNode", "periArg");
        return new Asteroid("1", "Apophis", 22.0, true, diameter, approach, orbitalData);
    }

    @Test
    void shouldSaveAsteroidHistoryUsingEventIdAndAsteroidFromEvent() {
        AsteroidHistoryRepositoryPort repositoryPort = mock(AsteroidHistoryRepositoryPort.class);
        AsteroidHistoryEventListener listener = new AsteroidHistoryEventListener(repositoryPort);

        Asteroid asteroid = buildAsteroid();
        AsteroidFoundEvent event = new AsteroidFoundEvent("event-1", asteroid);

        listener.onAsteroidFound(event);

        verify(repositoryPort).save("event-1", asteroid);
    }

    @Test
    void shouldNotTouchRepositoryWhenListenerIsNotInvoked() {
        AsteroidHistoryRepositoryPort repositoryPort = mock(AsteroidHistoryRepositoryPort.class);
        new AsteroidHistoryEventListener(repositoryPort);

        verifyNoInteractions(repositoryPort);
    }
}
