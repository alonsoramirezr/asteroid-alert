package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.WebMvcTestAsteroidController;
import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.domain.ports.in.AsteroidUseCase;
import com.asteroidalert.asteroidalert.infrastructure.application.AsteroidApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTestAsteroidController(controllers = AsteroidController.class)
@Import(GlobalExceptionHandler.class)
class AsteroidControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsteroidApplicationService asteroidApplicationService;

    private Asteroid buildAsteroid(String id) {
        DiameterRange diameter = new DiameterRange(0.1, 0.2);
        CloseApproach approach = new CloseApproach(
                LocalDate.now(), 50000, 1000000, 150.0);
        OrbitalData orbitalData = new OrbitalData(
                "1.0", "1.0", "1.0", "1.0", "1.0", "1.0", "1.0", "1.0");
        return new Asteroid(id, "Asteroid " + id, 22.0, false, diameter, approach, orbitalData);
    }

    @Test
    void shouldReturn200WhenAsteroidsFound() throws Exception {
        List<Asteroid> asteroids = List.of(buildAsteroid("1"), buildAsteroid("2"));
        when(asteroidApplicationService.findByDateRange(any(), any(), any(), any()))
                .thenReturn(Result.ok(asteroids));

        mockMvc.perform(get("/api/asteroids")
                        .param("startDate", "2026-05-01")
                        .param("endDate", "2026-05-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("1"));
    }

    @Test
    void shouldReturn500WhenNasaFails() throws Exception {
        when(asteroidApplicationService.findByDateRange(any(), any(), any(), any()))
                .thenReturn(Result.fail("NASA error", "NASA_ERROR"));

        mockMvc.perform(get("/api/asteroids")
                        .param("startDate", "2026-05-01")
                        .param("endDate", "2026-05-05"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void shouldReturn200WhenAsteroidFoundById() throws Exception {
        when(asteroidApplicationService.findById("1"))
                .thenReturn(Result.ok(buildAsteroid("1")));

        mockMvc.perform(get("/api/asteroids/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("1"));
    }

    @Test
    void shouldReturn200WhenHazardousFound() throws Exception {
        when(asteroidApplicationService.findHazardous(any(), any()))
                .thenReturn(Result.ok(List.of()));

        mockMvc.perform(get("/api/asteroids/hazardous")
                        .param("startDate", "2026-05-01")
                        .param("endDate", "2026-05-05"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturn200WhenFilterByAlertLevel() throws Exception {
        when(asteroidApplicationService.findByAlertLevel(any(), any(), any()))
                .thenReturn(Result.ok(List.of(buildAsteroid("1"))));

        mockMvc.perform(get("/api/asteroids/alert-level/high")
                        .param("startDate", "2026-05-01")
                        .param("endDate", "2026-05-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturn200WhenFindByIds() throws Exception {
        when(asteroidApplicationService.findAsteroidsById(any()))
                .thenReturn(Result.ok(List.of(buildAsteroid("1"), buildAsteroid("2"))));

        mockMvc.perform(get("/api/asteroids/asteroids-list")
                        .param("asteroidsId", "1,2")
                        .param("withConcurrentThreads", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}