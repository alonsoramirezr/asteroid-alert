package com.asteroidalert.asteroidalert.infrastructure.config;

import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner loadData(UserUseCase userUseCase) {
        return args -> {
            userUseCase.register("Admin", "admin@asteroidalert.com", "admin123", "ADMIN", "team-1");
            userUseCase.register("User",  "user@asteroidalert.com",  "user123",  "USER",  "team-1");
        };
    }
}
