package com.asteroidalert.asteroidalert.infrastructure.application;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.model.exception.AsteroidNotFoundException;
import com.asteroidalert.asteroidalert.domain.model.exception.DomainException;
import com.asteroidalert.asteroidalert.domain.model.exception.InvalidDateRangeException;
import com.asteroidalert.asteroidalert.domain.model.exception.NasaApiException;
import com.asteroidalert.asteroidalert.domain.ports.in.AsteroidUseCase;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.AsteroidResponse;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.ErrorResponse;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.SearchHistoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class AsteroidApplicationService {

    private final AsteroidUseCase asteroidUseCase;

    public AsteroidApplicationService(AsteroidUseCase asteroidUseCase) {
        this.asteroidUseCase = asteroidUseCase;
    }

    public Result<List<Asteroid>> findByDateRange(String userId, String userName, LocalDate startDate, LocalDate endDate) {
        return asteroidUseCase.findByDateRange(userId, userName, startDate, endDate);
    }

    public Result<Asteroid> findById(String id) {
        return asteroidUseCase.findById(id);
    }

    public Result<List<Asteroid>> findHazardous(LocalDate startDate, LocalDate endDate) {
        return asteroidUseCase.findHazardous(startDate, endDate);
    }

    public Result<List<Asteroid>> findByAlertLevel(String alertLevel,
                                            LocalDate startDate, LocalDate endDate) {
        return asteroidUseCase.findByAlertLevel(alertLevel, startDate, endDate);
    }

    public Result<List<Asteroid>> findAsteroidsById(String asteroidsId){
        return asteroidUseCase.findAsteroidsById(asteroidsId);
    }

    public Result<List<Asteroid>> findAsteroidsByIdNoVirtualThreads(String asteroidsId){
        return asteroidUseCase.findAsteroidsByIdNoVirtualThreads(asteroidsId);
    }

    @Transactional(readOnly = true)
    public Result<List<SearchHistory>> findSearchHistoryByUserId(String userId) {
        return asteroidUseCase.findSearchHistoryByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Result<List<SearchHistory>> findSearchHistoryAll() {
        return asteroidUseCase.findSearchHistoryAll();
    }

    @Transactional
    public Result<List<Asteroid>> findByDateRangeAndFail(String userId, String userName, LocalDate start, LocalDate end) {
        Result<List<Asteroid>> result = asteroidUseCase.findByDateRange(userId, userName, start, end);
        throw new RuntimeException("Forced error testing rollback of transactional method");
    }
}
