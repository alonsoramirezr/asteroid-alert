package com.asteroidalert.asteroidalert.infrastructure.config;

import com.asteroidalert.asteroidalert.domain.ports.in.AsteroidUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import com.asteroidalert.asteroidalert.domain.ports.out.NasaGatewayPort;
import com.asteroidalert.asteroidalert.domain.ports.out.RefreshTokenRepositoryPort;
import com.asteroidalert.asteroidalert.domain.ports.out.SearchHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.domain.ports.out.UserRepositoryPort;
import com.asteroidalert.asteroidalert.domain.service.AsteroidServiceImpl;
import com.asteroidalert.asteroidalert.domain.service.RefreshTokenServiceImpl;
import com.asteroidalert.asteroidalert.domain.service.UserServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

@Configuration
public class BeanConfig {

    @Value("${nasa.api.base-url}")
    private String baseUrl;

    @Bean
    public RestClient restClient() {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Bean
    public AsteroidUseCase asteroidUseCase(NasaGatewayPort nasaGateway, SearchHistoryRepositoryPort searchHistoryRepositoryPort) {
        return new AsteroidServiceImpl(nasaGateway, searchHistoryRepositoryPort);
    }

    @Bean
    public UserUseCase userUseCase(UserRepositoryPort userRepository, PasswordEncoder passwordEncoder) {
        return new UserServiceImpl(userRepository, passwordEncoder);
    }

    @Bean
    public RefreshTokenUseCase refreshTokenUseCase(
            RefreshTokenRepositoryPort refreshTokenRepository,
            @Value("${jwt-properties.refresh-token-expiration}") long refreshTokenExpirationMs) {
        return new RefreshTokenServiceImpl(refreshTokenRepository, refreshTokenExpirationMs);
    }
}
