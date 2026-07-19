package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.infrastructure.config.BeanConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the read-timeout configured on the {@link BeanConfig#restClient()} bean actually fires:
 * a slow endpoint must abort with {@link ResourceAccessException} instead of hanging.
 *
 * <p>The adapter is exercised WITHOUT the Spring proxy, so no retry/fallback runs and the raw
 * timeout exception surfaces directly -- which is exactly what we want to assert here.
 */
class NasaGatewayTimeoutTest {

    private static final int READ_TIMEOUT_SECONDS = 1;

    private FakeNasaServer server;
    private NasaGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        server = new FakeNasaServer();

        // Build the RestClient through the real production config, with a short read timeout.
        BeanConfig beanConfig = new BeanConfig();
        ReflectionTestUtils.setField(beanConfig, "baseUrl", server.baseUrl());
        ReflectionTestUtils.setField(beanConfig, "connectionTimeout", 1);
        ReflectionTestUtils.setField(beanConfig, "readTimeout", READ_TIMEOUT_SECONDS);
        RestClient restClient = beanConfig.restClient();

        adapter = new NasaGatewayAdapter(restClient);
        ReflectionTestUtils.setField(adapter, "apiKey", "TEST_KEY");
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void fetchById_shouldTimeOutWhenEndpointIsSlowerThanReadTimeout() {
        // Endpoint takes longer than the 1s read timeout.
        long endpointDelayMillis = Duration.ofSeconds(READ_TIMEOUT_SECONDS + 1).toMillis();
        server.delay(endpointDelayMillis);

        long start = System.nanoTime();
        assertThrows(ResourceAccessException.class, () -> adapter.fetchById("3542519"));
        long elapsedMillis = Duration.ofNanos(System.nanoTime() - start).toMillis();

        // It must give up around the read timeout, before the endpoint would have responded.
        assertTrue(elapsedMillis < endpointDelayMillis,
                "call should abort near the read timeout, but took " + elapsedMillis + "ms");
    }
}
