package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.ports.out.NasaGatewayPort;

import java.time.LocalDate;
import java.util.List;

public class InMemoryNasaGateway implements NasaGatewayPort {

    private final List<Asteroid> asteroids;

    public InMemoryNasaGateway(List<Asteroid> asteroids) {
        this.asteroids = asteroids;
    }

    @Override
    public Result<List<Asteroid>> fetchByDateRange(LocalDate start, LocalDate end) {
        return Result.ok(asteroids);
    }

    @Override
    public Result<Asteroid> fetchById(String id) {
        return asteroids.stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .map(Result::ok)
                .orElse(Result.fail("Not found", "NOT_FOUND"));
    }
}
