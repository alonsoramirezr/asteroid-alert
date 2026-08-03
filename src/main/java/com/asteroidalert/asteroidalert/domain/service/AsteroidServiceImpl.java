package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.domain.ports.in.AsteroidUseCase;
import com.asteroidalert.asteroidalert.domain.ports.out.EventPublisherPort;
import com.asteroidalert.asteroidalert.domain.ports.out.NasaGatewayPort;
import com.asteroidalert.asteroidalert.domain.ports.out.SearchHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.domain.shared.ContextHelper;
import com.asteroidalert.asteroidalert.domain.shared.ResultUnwrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

public class AsteroidServiceImpl implements AsteroidUseCase {

    private final NasaGatewayPort nasaGatewayPort;
    private final SearchHistoryRepositoryPort searchHistoryRepositoryPort;
    private final EventPublisherPort eventPublisherPort;

    public AsteroidServiceImpl(NasaGatewayPort nasaGatewayPort, SearchHistoryRepositoryPort searchHistoryRepositoryPort,  EventPublisherPort eventPublisherPort) {
        this.nasaGatewayPort = nasaGatewayPort;
        this.searchHistoryRepositoryPort = searchHistoryRepositoryPort;
        this.eventPublisherPort = eventPublisherPort;
    }

    @Override
    public Result<List<Asteroid>> findByDateRange(String userId, String userName, LocalDate startDate, LocalDate endDate) {
        if (ChronoUnit.DAYS.between(startDate, endDate) > 7) {
            return Result.fail("Date range cannot exceed 7 days", "INVALID_DATE_RANGE");
        }

        if (startDate.isAfter(endDate)) {
            return Result.fail("startDate should not be after endDate", "INVALID_DATE_RANGE");
        }

        Result<List<Asteroid>> fetchByDateRange = nasaGatewayPort.fetchByDateRange(startDate, endDate);
        List<Asteroid> asteroidsResult = ResultUnwrapper.unwrapOrThrow(fetchByDateRange);

        searchHistoryRepositoryPort.save(new SearchHistory(
                UUID.randomUUID().toString(),
                userId,
                userName,
                startDate,
                endDate,
                asteroidsResult.size(),
                LocalDateTime.now())
        );

        return nasaGatewayPort.fetchByDateRange(startDate, endDate);
    }

    @Override
    public Result<Asteroid> findById(String id) {
        if (id == null || id.isEmpty()) {
            return Result.fail("Id must have a value", "INVALID_ID");
        }

        Result<Asteroid> result = nasaGatewayPort.fetchById(id);

        return switch (result) {
            case Result.Success<Asteroid> s -> {
                eventPublisherPort.publish(new AsteroidFoundEvent(s.value()));
                yield result;
            }
            case Result.Failure<Asteroid> f -> f;
        };
    }

    @Override
    public Result<List<Asteroid>> findHazardous(LocalDate startDate, LocalDate endDate) {
        if (ChronoUnit.DAYS.between(startDate, endDate) > 7) {
            return Result.fail("Date range cannot exceed 7 days", "INVALID_DATE_RANGE");
        }

        if (startDate.isAfter(endDate)) {
            return Result.fail("startDate should not be after endDate", "INVALID_DATE_RANGE");
        }
        Result<List<Asteroid>> asteroidsObtained = nasaGatewayPort.fetchByDateRange(startDate, endDate);

        if (!asteroidsObtained.isSuccess())
            return asteroidsObtained;

        return switch (asteroidsObtained) {
            case Result.Failure<List<Asteroid>> f -> Result.fail(f.errorMessage(), f.errorCode());
            case Result.Success<List<Asteroid>> s -> {
                List<Asteroid> asteroids = s.value().stream()
                        .filter(Asteroid::isPotentiallyHazardous)
                        .toList();
                yield Result.ok(asteroids);
            }
        };
    }

    @Override
    public Result<List<Asteroid>> findByAlertLevel(String alertLevel, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return Result.fail("Dates must not be null", "INVALID_DATE_RANGE");
        }

        if (startDate.isAfter(endDate)) {
            return Result.fail("startDate should not be after endDate", "INVALID_DATE_RANGE");
        }

        if (ChronoUnit.DAYS.between(startDate, endDate) > 7) {
            return Result.fail("Date range cannot exceed 7 days", "INVALID_DATE_RANGE");
        }

        if (alertLevel == null || alertLevel.isBlank()) {
            return Result.fail("Alert level should not be blank or null", "INVALID_ALERT_LEVEL");
        }

        Result<List<Asteroid>> asteroidsObtained = nasaGatewayPort.fetchByDateRange(startDate, endDate);

        if (!asteroidsObtained.isSuccess()) {
            return asteroidsObtained;
        }

        List<Asteroid> filtered = asteroidsObtained.getValueOrEmpty().get().stream()
                .filter(asteroid -> matchesAlertLevel(asteroid, alertLevel))
                .toList();

        return Result.ok(filtered);
    }

    @Override
    public Result<List<Asteroid>> findAsteroidsByIdNoVirtualThreads(String asteroidsId) {
        if(asteroidsId == null || asteroidsId.isEmpty()) {
            return Result.fail("Ids must have a value", "INVALID_IDS");
        }
        List<Asteroid> asteroidsObtained = new ArrayList<>();

        String[] asteroidsIds = asteroidsId.split(",");

        for (String currentId : asteroidsIds) {
            Result<Asteroid> asteroidResult = nasaGatewayPort.fetchById(currentId);
            asteroidsObtained.add(ResultUnwrapper.unwrapOrThrow(asteroidResult));
        }

        if(asteroidsObtained.isEmpty()) {
            return Result.fail("No asteroids obtaiend", "INVALID_IDS");
        }
        return Result.ok(asteroidsObtained);
    }

    @Override
    public Result<List<SearchHistory>> findSearchHistoryByUserId(String userEmail) {
        if(userEmail == null || userEmail.isEmpty()) {
            return Result.fail("Ids must have a value", "INVALID_IDS");
        }

        List<SearchHistory> searchHistoryList = searchHistoryRepositoryPort.findByUserId(userEmail);

        return Result.ok(searchHistoryList);
    }

    @Override
    public Result<List<SearchHistory>> findSearchHistoryAll() {
        return Result.ok(searchHistoryRepositoryPort.findAllWithUsers());
    }

    @Override
    public Result<List<Asteroid>> findAsteroidsById(String asteroidsId) {
        if (asteroidsId == null || asteroidsId.isEmpty()) {
            return Result.fail("Ids must have a value", "INVALID_IDS");
        }

        List<Asteroid> asteroidsObtained;

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            asteroidsObtained = Arrays.stream(asteroidsId.split(","))
                    .map(id -> CompletableFuture
                            .supplyAsync(() -> nasaGatewayPort.fetchById(id), executor)
                            .exceptionally(ex -> Result.fail(ex.getMessage(), "FETCH_ERROR")))
                    .toList()
                    .stream()
                    .map(CompletableFuture::join)
                    .filter(Result::isSuccess)
                    .map(r -> ((Result.Success<Asteroid>) r).value())
                    .toList();

            if (asteroidsObtained.isEmpty()) {
                return Result.fail("No asteroids obtained", "INVALID_IDS");
            }
        }

        return Result.ok(asteroidsObtained);
    }

    private boolean matchesAlertLevel(Asteroid asteroid, String level) {
        return switch (level.toUpperCase()) {
            case "LOW"      -> asteroid.getAlertLevel() instanceof AlertLevel.Low;
            case "MEDIUM"   -> asteroid.getAlertLevel() instanceof AlertLevel.Medium;
            case "HIGH"     -> asteroid.getAlertLevel() instanceof AlertLevel.High;
            case "CRITICAL" -> asteroid.getAlertLevel() instanceof AlertLevel.Critical;
            default         -> false;
        };
    }
}
