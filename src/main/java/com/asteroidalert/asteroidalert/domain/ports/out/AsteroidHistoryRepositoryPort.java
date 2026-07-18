package com.asteroidalert.asteroidalert.domain.ports.out;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import java.util.List;


public interface AsteroidHistoryRepositoryPort {
    Asteroid save(String eventId, Asteroid asteroidHistory);
}
