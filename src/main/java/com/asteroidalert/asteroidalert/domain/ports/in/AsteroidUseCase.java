package com.asteroidalert.asteroidalert.domain.ports.in;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.SearchHistory;

import java.time.LocalDate;
import java.util.List;

public interface AsteroidUseCase {
    Result<List<Asteroid>> findByDateRange(String userId, String userName, LocalDate startDate, LocalDate endDate);
    Result<Asteroid> findById(String id);
    Result<List<Asteroid>> findHazardous(LocalDate startDate, LocalDate endDate);
    Result<List<Asteroid>> findByAlertLevel(String alertLevel,
                                            LocalDate startDate, LocalDate endDate);
    Result<List<Asteroid>> findAsteroidsById(String asteroidsId);
    Result<List<Asteroid>> findAsteroidsByIdNoVirtualThreads(String asteroidsId);
    Result<List<SearchHistory>> findSearchHistoryByUserId(String userId);
    Result<List<SearchHistory>> findSearchHistoryAll();
}
