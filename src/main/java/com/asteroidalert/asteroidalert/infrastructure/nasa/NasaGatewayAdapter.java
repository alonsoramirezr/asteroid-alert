package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.domain.ports.out.NasaGatewayPort;
import com.asteroidalert.asteroidalert.infrastructure.nasa.dto.*;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import java.time.LocalDate;
import java.util.List;

@Component
public class NasaGatewayAdapter implements NasaGatewayPort {

    private final RestClient restClient;

    @Value("${nasa.api.key}")
    private String apiKey;

    public NasaGatewayAdapter(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    @CircuitBreaker(name = "nasaApi")
    @Retry(name = "nasaApi", fallbackMethod = "fetchNasaApiFallback")
    public Result<List<Asteroid>> fetchByDateRange(LocalDate startDate, LocalDate endDate) {
        try {
            NasaFeedResponse response = restClient.get()
                    .uri("/neo/rest/v1/feed?api_key={apiKey}&start_date={startDate}&end_date={endDate}",
                            apiKey, startDate, endDate)
                    .retrieve()
                    .body(NasaFeedResponse.class);

            if (response == null || response.nearEarthObjects() == null
                    || response.nearEarthObjects().isEmpty()) {
                return Result.fail("No asteroids found", "NASA_EMPTY_RESPONSE");
            }

            List<Asteroid> asteroids = response.nearEarthObjects().values().stream()
                    .flatMap(List::stream)
                    .map(this::toDomain)
                    .toList();

            return Result.ok(asteroids);

        } catch (HttpClientErrorException e) {
            return Result.fail("NASA API client error: " + e.getMessage(), "NASA_CLIENT_ERROR");
        }
    }

    @Override
    @CircuitBreaker(name = "nasaApi")
    @Retry(name = "nasaApi", fallbackMethod = "fetchNasaApiFallback")
    public Result<Asteroid> fetchById(String id) {

        try {
            NasaAsteroidDto response = restClient.get()
                    .uri("/neo/rest/v1/neo/{idAsteroid}?api_key={apiKey}", id, apiKey)
                    .retrieve()
                    .body(NasaAsteroidDto.class);

            if (response == null) {
                return Result.fail("No asteroids found", "NASA_EMPTY_RESPONSE");
            }

            Asteroid asteroid = toDomain(response);
            return Result.ok(asteroid);

        } catch (HttpClientErrorException e) {
            return Result.fail("NASA API client error: " + e.getMessage(), "NASA_CLIENT_ERROR");
        }
    }

    private <T> Result<T> fetchNasaApiFallback(Throwable t) {
        return mapFailure(t);
    }

    private <T> Result<T> mapFailure(Throwable t) {
        return switch (t) {
            case CallNotPermittedException f -> Result.fail("NASA endpoint temporarily unavailable (circuit open)", "NASA_CIRCUIT_OPEN");
            case HttpServerErrorException f -> Result.fail("NASA API server error", "NASA_SERVER_ERROR");
            case ResourceAccessException f -> Result.fail("NASA API timeout or connection error", "NASA_TIMEOUT");
            default         -> Result.fail("Unexpected error: " + t.getMessage(), "NASA_UNEXPECTED_ERROR");
        };
    }

    private Asteroid toDomain(NasaAsteroidDto dto) {

        CloseApproach closeApproach = toDomain(dto.closeApproachData().getFirst());
        DiameterRange diameterRange = toDomain(dto.estimatedDiameter().kilometers());
        OrbitalData orbitalData = toDomain(dto.orbitalDataAsteroidDto());

        return new Asteroid(dto.id(),
                dto.name(),
                dto.absoluteMagnitudeH(),
                dto.isPotentiallyHazardousAsteroid(),
                diameterRange,
                closeApproach,
                orbitalData
                );
    }

    private DiameterRange toDomain(NasaDiameterRangeDto dto) {
        return new DiameterRange(dto.estimatedDiameterMin(), dto.estimatedDiameterMax());
    }

    private OrbitalData toDomain(OrbitalDataAsteroidDto dto) {
        // The /feed endpoint does not include orbital_data per NEO (only /neo/{id} does),
        // so this is null for date-range results. Map to an empty OrbitalData instead of NPE.
        if (dto == null) {
            return new OrbitalData(null, null, null, null, null, null, null, null);
        }
        return new OrbitalData(
                dto.meanAnomaly(),
                dto.meanMotion(),
                dto.epochOsculation(),
                dto.semiMajorAxis(),
                dto.eccentricity(),
                dto.inclination(),
                dto.ascendingNodeLongitud(),
                dto.perihelionArgument());
    }

    private CloseApproach toDomain(NasaCloseApproachDto dto) {

        return new CloseApproach(LocalDate.parse(dto.closeApproachDate()),
                Double.parseDouble(dto.relativeVelocity().kilometersPerHour()),
                Double.parseDouble(dto.missDistance().kilometers()),
                Double.parseDouble(dto.missDistance().lunar()));
    }
}
