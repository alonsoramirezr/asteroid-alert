package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Deterministic tests for {@link NasaGatewayAdapter}: the NASA API is stubbed with
 * {@link MockRestServiceServer}, so there is no network call or DEMO_KEY rate limit involved.
 */
class NasaGatewayAdapterTest {

    private MockRestServiceServer mockServer;
    private NasaGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        adapter = new NasaGatewayAdapter(builder.build());
        ReflectionTestUtils.setField(adapter, "apiKey", "TEST_KEY");
    }

    // A single NEO as returned by the /feed endpoint: NOTE it has no "orbital_data".
    private String feedNeoJson(String id, String name) {
        return """
                {
                  "id": "%s",
                  "name": "%s",
                  "absolute_magnitude_h": 22.0,
                  "estimated_diameter": {
                    "kilometers": { "estimated_diameter_min": 0.1, "estimated_diameter_max": 0.5 }
                  },
                  "is_potentially_hazardous_asteroid": true,
                  "is_sentry_object": false,
                  "close_approach_data": [
                    {
                      "close_approach_date": "2026-07-17",
                      "relative_velocity": { "kilometers_per_hour": "50000.0" },
                      "miss_distance": { "kilometers": "1000000.0", "lunar": "5.0" }
                    }
                  ]
                }
                """.formatted(id, name);
    }

    @Test
    void fetchByDateRange_shouldSucceedEvenWhenFeedHasNoOrbitalData() {
        String body = """
                {
                  "element_count": 1,
                  "near_earth_objects": {
                    "2026-07-17": [ %s ]
                  }
                }
                """.formatted(feedNeoJson("3542519", "Apophis"));

        mockServer.expect(requestTo(containsString("/neo/rest/v1/feed")))
                .andExpect(method(GET))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        Result<List<Asteroid>> result = adapter.fetchByDateRange(
                LocalDate.of(2026, 7, 17), LocalDate.of(2026, 7, 18));

        mockServer.verify();
        assertTrue(result.isSuccess(), "feed without orbital_data must not fail");

        List<Asteroid> asteroids = ((Result.Success<List<Asteroid>>) result).value();
        assertEquals(1, asteroids.size());
        Asteroid first = asteroids.get(0);
        assertEquals("3542519", first.getId());
        assertEquals("Apophis", first.getName());
        assertNotNull(first.getAlertLevel());
        assertNotNull(first.getCloseApproach());
        // orbital_data is absent from the feed, so an empty (null-field) OrbitalData is expected
        assertNotNull(first.getOrbitalData());
        assertNull(first.getOrbitalData().meanAnomaly());
    }

    @Test
    void fetchByDateRange_shouldFailWhenNearEarthObjectsIsEmpty() {
        String body = """
                { "element_count": 0, "near_earth_objects": {} }
                """;

        mockServer.expect(requestTo(containsString("/neo/rest/v1/feed")))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        Result<List<Asteroid>> result = adapter.fetchByDateRange(
                LocalDate.of(2026, 7, 17), LocalDate.of(2026, 7, 18));

        assertFalse(result.isSuccess());
        assertEquals("NASA_EMPTY_RESPONSE", ((Result.Failure<List<Asteroid>>) result).errorCode());
    }

    // 5xx behaviour is no longer handled here: the adapter now lets HttpServerErrorException
    // propagate so Resilience4j can retry/trip the breaker. That path is covered end-to-end
    // (through the Spring proxy) in NasaGatewayResilienceIntegrationTest.
    @Test
    void fetchByDateRange_shouldPropagateServerErrorSoResilience4jCanHandleIt() {
        mockServer.expect(requestTo(containsString("/neo/rest/v1/feed")))
                .andRespond(withServerError());

        // Without the Spring proxy there is no retry/fallback, so the raw exception surfaces.
        assertThrows(HttpServerErrorException.class, () -> adapter.fetchByDateRange(
                LocalDate.of(2026, 7, 17), LocalDate.of(2026, 7, 18)));
    }

    @Test
    void fetchById_shouldMapOrbitalDataWhenPresent() {
        String body = """
                {
                  "id": "3542519",
                  "name": "Apophis",
                  "absolute_magnitude_h": 22.0,
                  "estimated_diameter": {
                    "kilometers": { "estimated_diameter_min": 0.1, "estimated_diameter_max": 0.5 }
                  },
                  "is_potentially_hazardous_asteroid": true,
                  "is_sentry_object": false,
                  "close_approach_data": [
                    {
                      "close_approach_date": "2026-07-17",
                      "relative_velocity": { "kilometers_per_hour": "50000.0" },
                      "miss_distance": { "kilometers": "1000000.0", "lunar": "5.0" }
                    }
                  ],
                  "orbital_data": {
                    "mean_anomaly": "12.3",
                    "mean_motion": "0.9",
                    "epoch_osculation": "2460000.5",
                    "semi_major_axis": "0.92",
                    "eccentricity": "0.19",
                    "inclination": "3.3",
                    "ascending_node_longitude": "204.4",
                    "perihelion_argument": "126.4"
                  }
                }
                """;

        mockServer.expect(requestTo(containsString("/neo/rest/v1/neo/3542519")))
                .andExpect(method(GET))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        Result<Asteroid> result = adapter.fetchById("3542519");

        mockServer.verify();
        assertTrue(result.isSuccess());
        Asteroid asteroid = ((Result.Success<Asteroid>) result).value();
        assertEquals("3542519", asteroid.getId());
        assertNotNull(asteroid.getOrbitalData());
        assertEquals("12.3", asteroid.getOrbitalData().meanAnomaly());
        assertEquals("126.4", asteroid.getOrbitalData().perihelionArgument());
    }

    @Test
    void fetchById_shouldReturnClientErrorWhenNasaReturns4xx() {
        mockServer.expect(requestTo(containsString("/neo/rest/v1/neo/does-not-exist")))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        Result<Asteroid> result = adapter.fetchById("does-not-exist");

        assertFalse(result.isSuccess());
        assertEquals("NASA_CLIENT_ERROR", ((Result.Failure<Asteroid>) result).errorCode());
    }
}
