package com.asteroidalert.asteroidalert.domain.ports.out;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;

import java.time.LocalDate;
import java.util.List;

public interface NasaGatewayPort {
    Result<List<Asteroid>> fetchByDateRange(LocalDate startDate, LocalDate endDate);
    Result<Asteroid> fetchById(String id);
}
