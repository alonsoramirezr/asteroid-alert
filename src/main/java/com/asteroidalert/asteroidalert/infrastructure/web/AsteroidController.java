package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.model.exception.AsteroidNotFoundException;
import com.asteroidalert.asteroidalert.domain.model.exception.DomainException;
import com.asteroidalert.asteroidalert.domain.model.exception.InvalidDateRangeException;
import com.asteroidalert.asteroidalert.domain.model.exception.NasaApiException;
import com.asteroidalert.asteroidalert.infrastructure.application.AsteroidApplicationService;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.AsteroidResponse;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.ErrorResponse;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.SearchHistoryResponse;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Asteroids", description = "NASA Near Earth Objects monitoring")
@RestController
@RequestMapping("/api/asteroids")
@Bulkhead(name = "asteroidsEndpoint")
public class AsteroidController {

    private final AsteroidApplicationService asteroidApplicationService;

    private AsteroidController(AsteroidApplicationService asteroidApplicationService) {
        this.asteroidApplicationService = asteroidApplicationService;
    }

    @Operation(summary = "Get asteroids by date range",
            description = "Returns all near-Earth asteroids for a given date range. Max 7 days.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asteroids found"),
            @ApiResponse(responseCode = "400", description = "Invalid date range",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "NASA API unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping
    public ResponseEntity<?> findByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @AuthenticationPrincipal User user) {
        List<Asteroid> asteroids = unwrapOrThrow(
                asteroidApplicationService.findByDateRange(user.getId(), user.getName(), startDate, endDate));
        return ResponseEntity.ok(toResponse(asteroids));
    }

    @Operation(summary = "Get asteroid by ID",
            description = "Returns a specific asteroid by its NASA JPL ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asteroid found"),
            @ApiResponse(responseCode = "404", description = "Asteroid not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable String id) {
        Asteroid asteroid = unwrapOrThrow(asteroidApplicationService.findById(id));
        return ResponseEntity.ok(AsteroidResponse.from(asteroid));
    }

    @Operation(summary = "Get potentially hazardous asteroids",
            description = "Returns only asteroids classified as potentially hazardous by NASA")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Hazardous asteroids found"),
            @ApiResponse(responseCode = "400", description = "Invalid date range",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/hazardous")
    public ResponseEntity<?> findHazardous(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        List<Asteroid> asteroids = unwrapOrThrow(
                asteroidApplicationService.findHazardous(startDate, endDate));
        return ResponseEntity.ok(toResponse(asteroids));
    }

    @Operation(summary = "Get asteroids by alert level",
            description = "Returns asteroids filtered by alert level (LOW, MEDIUM, HIGH, CRITICAL). CRITICAL requires ADMIN role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asteroids found"),
            @ApiResponse(responseCode = "400", description = "Invalid parameters",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN role required for CRITICAL",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/alert-level/{level}")
    public ResponseEntity<?> findByAlertLevel(
            @PathVariable String level,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        List<Asteroid> asteroids = unwrapOrThrow(
                asteroidApplicationService.findByAlertLevel(level, startDate, endDate));
        return ResponseEntity.ok(toResponse(asteroids));
    }

    @Operation(summary = "Get multiple asteroids by IDs",
            description = "Returns information for multiple asteroids in parallel using Virtual Threads")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asteroids found"),
            @ApiResponse(responseCode = "400", description = "Invalid IDs",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/asteroids-list")
    public ResponseEntity<?> findAsteroidsList(@RequestParam String asteroidsId, @RequestParam boolean withConcurrentThreads) {
        Result<List<Asteroid>> asteroidsObtained = withConcurrentThreads ?
                asteroidApplicationService.findAsteroidsById(asteroidsId) : asteroidApplicationService.findAsteroidsByIdNoVirtualThreads(asteroidsId);
        return ResponseEntity.ok(toResponse(unwrapOrThrow(asteroidsObtained)));
    }

    @Operation(summary = "Get search history by user ID",
            description = "Returns the search history for a specific user by their ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search history found"),
            @ApiResponse(responseCode = "400", description = "Invalid user ID",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/search-history-by-user-id")
    public ResponseEntity<?> findSearchHistory(@RequestParam String userId) {
        Result<List<SearchHistory>> searchHistory = asteroidApplicationService.findSearchHistoryByUserId(userId);
        return ResponseEntity.ok(toResponseSearchHistory(unwrapOrThrow(searchHistory)));
    }

    @Operation(summary = "Get all search history",
            description = "Returns all search history records with user information. Resolves N+1 with @EntityGraph")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search history found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/search-history-find-all")
    public ResponseEntity<?> findAllSearchHistory() {
        Result<List<SearchHistory>> searchHistory = asteroidApplicationService.findSearchHistoryAll();
        return ResponseEntity.ok(toResponseSearchHistory(unwrapOrThrow(searchHistory)));
    }

    @Operation(summary = "Test transactional rollback",
            description = "Fetches asteroids and attempts to save search history, then forces a rollback. " +
                    "Used to demonstrate @Transactional behavior. Not intended for production use.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Should not reach here — rollback is forced"),
            @ApiResponse(responseCode = "500", description = "Expected — rollback triggered",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/test-rollback")
    public ResponseEntity<?> testRollback(@RequestParam LocalDate startDate,
                                          @RequestParam LocalDate endDate,
                                          @AuthenticationPrincipal User user) {
        List<Asteroid> asteroids = unwrapOrThrow(
                asteroidApplicationService.findByDateRangeAndFail(user.getId(), user.getName(), startDate, endDate));
        return ResponseEntity.ok(toResponse(asteroids));
    }

    private List<AsteroidResponse> toResponse(List<Asteroid> asteroids) {
        return asteroids.stream()
                .map(AsteroidResponse::from)
                .toList();
    }

    private List<SearchHistoryResponse> toResponseSearchHistory(List<SearchHistory> response) {
        return response.stream()
                .map(SearchHistoryResponse::from)
                .toList();
    }

    private <T> T unwrapOrThrow(Result<T> result) {
        return switch (result) {
            case Result.Success<T> s -> s.value();
            case Result.Failure<T> f -> throw resolveException(f);
        };
    }

    private DomainException resolveException(Result.Failure<?> failure) {
        return switch (failure.errorCode()) {
            case "ASTEROID_NOT_FOUND"  -> new AsteroidNotFoundException(failure.errorMessage());
            case "INVALID_DATE_RANGE",
                 "INVALID_ID",
                 "INVALID_IDS"         -> new InvalidDateRangeException(failure.errorMessage());
            case "NASA_API_ERROR",
                 "NASA_EMPTY_RESPONSE",
                 "NASA_CLIENT_ERROR",
                 "NASA_SERVER_ERROR"   -> new NasaApiException(failure.errorMessage());
            default                    -> new DomainException(
                    failure.errorMessage(),
                    failure.errorCode(),
                    500);
        };
    }
}
