package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.Asteroid;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.ports.out.NasaGatewayPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class NasaGatewayAdapterTest {


    @Autowired
    private NasaGatewayPort nasaGateway;

    @Test
    void shouldFetchAsteroidsByDateRange() {
        Result<List<Asteroid>> result = nasaGateway.fetchByDateRange(
                LocalDate.now().minusDays(1),
                LocalDate.now()
        );

        assertTrue(result.isSuccess());
        Result.Success<List<Asteroid>> success = (Result.Success<List<Asteroid>>) result;
        assertFalse(success.value().isEmpty());

        // Verificar que el mapeo al dominio fue correcto
        Asteroid first = success.value().get(0);
        assertNotNull(first.getId());
        assertNotNull(first.getName());
        assertNotNull(first.getAlertLevel());
        assertNotNull(first.getCloseApproach());
    }

    @Test
    void shouldFetchAsteroidsById() {
        Result<Asteroid> result = nasaGateway.fetchById("3152318");

        assertTrue(result.isSuccess());
        Result.Success<Asteroid> success = (Result.Success<Asteroid>) result;
        assertNotNull(success.value());

        // Verificar que el mapeo al dominio fue correcto
        Asteroid first = success.value();
        assertNotNull(first.getId());
        assertNotNull(first.getName());
        assertNotNull(first.getAlertLevel());
        assertNotNull(first.getCloseApproach());
    }
}
