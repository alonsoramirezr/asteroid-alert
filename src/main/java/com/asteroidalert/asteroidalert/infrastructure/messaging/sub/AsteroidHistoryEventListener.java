package com.asteroidalert.asteroidalert.infrastructure.messaging.sub;

import com.asteroidalert.asteroidalert.domain.model.AsteroidFoundEvent;
import com.asteroidalert.asteroidalert.domain.ports.out.AsteroidHistoryRepositoryPort;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class AsteroidHistoryEventListener {

    private final AsteroidHistoryRepositoryPort asteroidHistoryRepositoryPort;

    public AsteroidHistoryEventListener(AsteroidHistoryRepositoryPort asteroidHistoryRepositoryPort) {
        this.asteroidHistoryRepositoryPort = asteroidHistoryRepositoryPort;
    }

    @Async("asteroidEventExecutor")
    @EventListener
    public void onAsteroidFound(AsteroidFoundEvent event) {
        asteroidHistoryRepositoryPort.save(event.eventId(), event.asteroid());
    }
}
