package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.infrastructure.messaging.InMemoryEventPublisher;
import com.asteroidalert.asteroidalert.infrastructure.nasa.InMemoryNasaGateway;
import com.asteroidalert.asteroidalert.infrastructure.nasa.InMemorySearchHistoryGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AsteroidServiceImplTest {
    private AsteroidServiceImpl service;
    private InMemoryEventPublisher eventPublisher;

    private Asteroid buildAsteroid(String id, boolean hazardous,
                                   double lunar, double diameterAvg) {
        DiameterRange diameter = new DiameterRange(diameterAvg * 0.8, diameterAvg * 1.2);
        CloseApproach approach = new CloseApproach(LocalDate.now(), 50000, 1000000, lunar);
        OrbitalData orbitalData = new OrbitalData(
                "1.0", "1.0", "1.0", "1.0", "1.0", "1.0", "1.0", "1.0");
        return new Asteroid(id, "Asteroid " + id, 22.0, hazardous, diameter, approach, orbitalData);
    }

    private SearchHistory buildSearchHistory(String id, String userId, String userName, LocalDate startDate, LocalDate endDate, int resultCount, LocalDateTime searchedAt) {
        return new SearchHistory(id, userId, userName, startDate, endDate, resultCount, searchedAt);
    }

    @BeforeEach
    void setUp() {
        List<Asteroid> testData = List.of(
                buildAsteroid("1", true,  5.0,  1.0),  // CRITICAL
                buildAsteroid("2", true,  25.0, 0.1),  // HIGH
                buildAsteroid("3", false, 80.0, 0.6),  // MEDIUM
                buildAsteroid("4", false, 150.0, 0.05) // LOW
        );

        List<SearchHistory> testDataSearchHistory = List.of(
                buildSearchHistory("1", "user1",  "John", LocalDate.now(), LocalDate.now().plusDays(1), 3, LocalDateTime.now()),
                buildSearchHistory("2", "user1",  "John", LocalDate.now(), LocalDate.now().plusDays(1), 3, LocalDateTime.now()),
                buildSearchHistory("3", "user2",  "Bob", LocalDate.now(), LocalDate.now().plusDays(2), 4, LocalDateTime.now()),
                buildSearchHistory("4", "user2",  "Bob", LocalDate.now(), LocalDate.now().plusDays(2), 4, LocalDateTime.now())
        );
        eventPublisher = new InMemoryEventPublisher();
        service = new AsteroidServiceImpl(new InMemoryNasaGateway(testData), new InMemorySearchHistoryGateway(testDataSearchHistory), eventPublisher);
    }

    @Test
    void shouldReturnAllAsteroids() {
        Result<List<Asteroid>> result = service.findByDateRange(
                "1", "Bob", LocalDate.now(), LocalDate.now().plusDays(3));
        assertTrue(result.isSuccess());
        assertEquals(4, ((Result.Success<List<Asteroid>>) result).value().size());
    }

    @Test
    void shouldReturnOnlyHazardousAsteroids() {
        Result<List<Asteroid>> result = service.findHazardous(
                LocalDate.now(), LocalDate.now().plusDays(3));
        assertTrue(result.isSuccess());
        List<Asteroid> hazardous = ((Result.Success<List<Asteroid>>) result).value();
        assertEquals(2, hazardous.size());
        assertTrue(hazardous.stream().allMatch(Asteroid::isPotentiallyHazardous));
    }

    @Test
    void shouldFilterByCriticalAlertLevel() {
        Result<List<Asteroid>> result = service.findByAlertLevel(
                "CRITICAL", LocalDate.now(), LocalDate.now().plusDays(3));
        assertTrue(result.isSuccess());
        List<Asteroid> critical = ((Result.Success<List<Asteroid>>) result).value();
        assertEquals(1, critical.size());
        assertInstanceOf(AlertLevel.Critical.class, critical.get(0).getAlertLevel());
    }

    @Test
    void shouldFailWhenDateRangeExceeds7Days() {
        Result<List<Asteroid>> result = service.findByDateRange(
                "1", "Bob", LocalDate.now(), LocalDate.now().plusDays(8));
        assertFalse(result.isSuccess());
        assertEquals("INVALID_DATE_RANGE",
                ((Result.Failure<List<Asteroid>>) result).errorCode());
    }

    @Test
    void shouldFailWhenStartDateIsAfterEndDate() {
        Result<List<Asteroid>> result = service.findByDateRange(
                "1", "Bob", LocalDate.now().plusDays(3), LocalDate.now());
        assertFalse(result.isSuccess());
        assertEquals("INVALID_DATE_RANGE",
                ((Result.Failure<List<Asteroid>>) result).errorCode());
    }

    @Test
    void shouldFailWhenIdIsBlank() {
        Result<Asteroid> result = service.findById("");
        assertFalse(result.isSuccess());
        assertEquals("INVALID_ID", ((Result.Failure<Asteroid>) result).errorCode());
    }

    @Test
    void shouldReturnAsteroidById() {
        Result<Asteroid> result = service.findById("1");
        assertTrue(result.isSuccess());
        assertEquals("1", ((Result.Success<Asteroid>) result).value().getId());
    }

    @Test
    void shouldPublishAsteroidFoundEventWhenFindByIdSucceeds() {
        service.findById("1");

        List<Object> publishedEvents = eventPublisher.getPublishedEvents();
        assertEquals(1, publishedEvents.size());
        assertInstanceOf(AsteroidFoundEvent.class, publishedEvents.get(0));

        AsteroidFoundEvent event = (AsteroidFoundEvent) publishedEvents.get(0);
        assertEquals("1", event.asteroid().getId());
        assertNotNull(event.eventId());
    }

    @Test
    void shouldNotPublishEventWhenFindByIdFails() {
        service.findById("does-not-exist");

        assertTrue(eventPublisher.getPublishedEvents().isEmpty());
    }

    @Test
    void shouldNotPublishEventWhenIdIsBlank() {
        service.findById("");

        assertTrue(eventPublisher.getPublishedEvents().isEmpty());
    }

    @Test
    void shouldFindByIds() {
        Result<List<Asteroid>> result = service.findAsteroidsById("1,2,3,4"
                );
        assertTrue(result.isSuccess());
        List<Asteroid> critical = ((Result.Success<List<Asteroid>>) result).value();
        assertEquals(4, critical.size());
    }

    @Test
    void shouldFindByIdsWithoutVirtualThrads() {
        Result<List<Asteroid>> result = service.findAsteroidsByIdNoVirtualThreads("1,2,3,4"
        );
        assertTrue(result.isSuccess());
        List<Asteroid> critical = ((Result.Success<List<Asteroid>>) result).value();
        assertEquals(4, critical.size());
    }

    @Test
    void shouldResultErrorIdsNotFound() {
        Result<List<Asteroid>> result = service.findAsteroidsById("5");
        assertFalse(result.isSuccess());
    }
}
