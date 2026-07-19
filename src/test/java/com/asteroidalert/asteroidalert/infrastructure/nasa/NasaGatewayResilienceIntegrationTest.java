package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot3.retry.autoconfigure.RetryAutoConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests for the resilience behaviour of {@link NasaGatewayAdapter}, driven through the
 * real Spring/Resilience4j proxy (so {@code @Retry} and {@code @CircuitBreaker} actually apply).
 *
 * <p>The context is intentionally minimal -- only AOP + the two Resilience4j auto-configurations and
 * the adapter -- so there is no database, security or web layer to boot. Retry timing is overridden
 * to be tiny and deterministic; every other resilience value comes from the real {@code application.yaml}.
 */
@SpringBootTest(
        classes = NasaGatewayResilienceIntegrationTest.TestConfig.class,
        properties = {
                "spring.main.web-application-type=none",
                // fast, deterministic retries (behaviour under test, not timing)
                "resilience4j.retry.instances.nasaApi.wait-duration=10ms",
                "resilience4j.retry.instances.nasaApi.enable-exponential-backoff=false",
                "resilience4j.retry.instances.nasaApi.enable-randomized-wait=false"
        }
)
class NasaGatewayResilienceIntegrationTest {

    private static final int MAX_ATTEMPTS = 3; // resilience4j.retry ... max-attempts in application.yaml

    private static final String VALID_ASTEROID_JSON = """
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
              ]
            }
            """;

    private static final FakeNasaServer SERVER = new FakeNasaServer();

    @DynamicPropertySource
    static void nasaProperties(DynamicPropertyRegistry registry) {
        registry.add("nasa.api.base-url", SERVER::baseUrl);
        registry.add("nasa.api.key", () -> "TEST_KEY");
    }

    @Autowired
    private NasaGatewayAdapter adapter;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeAll
    static void ensureServerReady() {
        // SERVER is started in its constructor; nothing else to do.
    }

    @AfterAll
    static void stopServer() {
        SERVER.stop();
    }

    @BeforeEach
    void reset() {
        SERVER.reset();
        // Start every test from a clean, CLOSED circuit so tests are independent of ordering.
        circuitBreakerRegistry.circuitBreaker("nasaApi").reset();
    }

    // ---------------------------------------------------------------------------------------------
    // Retry
    // ---------------------------------------------------------------------------------------------

    @Test
    void retry_shouldReattemptOnServerErrorUpToMaxAttempts() {
        SERVER.alwaysFail();

        Result<Asteroid> result = adapter.fetchById("3542519");

        assertFalse(result.isSuccess());
        assertEquals("NASA_SERVER_ERROR", ((Result.Failure<Asteroid>) result).errorCode());
        assertEquals(MAX_ATTEMPTS, SERVER.hitCount(),
                "the endpoint should have been called once per attempt");
    }

    @Test
    void retry_shouldSucceedOnceTheEndpointRecovers() {
        // Fail the first two attempts, succeed on the third.
        SERVER.failThenSucceed(MAX_ATTEMPTS - 1, VALID_ASTEROID_JSON);

        Result<Asteroid> result = adapter.fetchById("3542519");

        assertTrue(result.isSuccess(), "the third attempt succeeds, so the call must succeed");
        assertEquals("3542519", ((Result.Success<Asteroid>) result).value().getId());
        assertEquals(MAX_ATTEMPTS, SERVER.hitCount());
    }

    @Test
    void retry_fetchByDateRange_shouldMapToServerErrorAfterRetries() {
        SERVER.alwaysFail();

        Result<java.util.List<Asteroid>> result = adapter.fetchByDateRange(
                java.time.LocalDate.of(2026, 7, 17), java.time.LocalDate.of(2026, 7, 18));

        assertFalse(result.isSuccess());
        assertEquals("NASA_SERVER_ERROR", ((Result.Failure<java.util.List<Asteroid>>) result).errorCode());
        assertEquals(MAX_ATTEMPTS, SERVER.hitCount());
    }

    // ---------------------------------------------------------------------------------------------
    // Circuit breaker
    // ---------------------------------------------------------------------------------------------

    @Test
    void circuitBreaker_shouldOpenAndShortCircuitAfterSustainedFailures() {
        SERVER.alwaysFail();
        CircuitBreaker breaker = circuitBreakerRegistry.circuitBreaker("nasaApi");

        // Keep calling until the breaker trips (each call records MAX_ATTEMPTS failures).
        Result<Asteroid> lastResult = null;
        for (int i = 0; i < 10 && breaker.getState() != CircuitBreaker.State.OPEN; i++) {
            lastResult = adapter.fetchById("3542519");
        }

        assertEquals(CircuitBreaker.State.OPEN, breaker.getState(),
                "sustained 5xx failures should trip the circuit");
        assertEquals("NASA_CIRCUIT_OPEN", ((Result.Failure<Asteroid>) lastResult).errorCode(),
                "the call that trips/finds the open circuit is mapped to the fallback code");

        // Once open, further calls must NOT reach the endpoint.
        int hitsWhenOpen = SERVER.hitCount();
        Result<Asteroid> whileOpen = adapter.fetchById("3542519");

        assertEquals("NASA_CIRCUIT_OPEN", ((Result.Failure<Asteroid>) whileOpen).errorCode());
        assertEquals(hitsWhenOpen, SERVER.hitCount(),
                "an open circuit must short-circuit without calling the NASA endpoint");
    }

    // ---------------------------------------------------------------------------------------------
    // Minimal context: AOP + Resilience4j + the adapter, nothing else.
    // ---------------------------------------------------------------------------------------------

    @Configuration
    @ImportAutoConfiguration({
            AopAutoConfiguration.class,
            RetryAutoConfiguration.class,
            CircuitBreakerAutoConfiguration.class
    })
    static class TestConfig {

        @Bean
        RestClient restClient(org.springframework.core.env.Environment env) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(1));
            factory.setReadTimeout(Duration.ofSeconds(2));
            return RestClient.builder()
                    .baseUrl(env.getProperty("nasa.api.base-url"))
                    .requestFactory(factory)
                    .build();
        }

        @Bean
        NasaGatewayAdapter nasaGatewayAdapter(RestClient restClient) {
            NasaGatewayAdapter adapter = new NasaGatewayAdapter(restClient);
            ReflectionTestUtils.setField(adapter, "apiKey", "TEST_KEY");
            return adapter;
        }
    }
}
