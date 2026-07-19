package com.asteroidalert.asteroidalert.infrastructure.config;

import com.asteroidalert.asteroidalert.domain.ports.in.AsteroidUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import com.asteroidalert.asteroidalert.domain.ports.out.*;
import com.asteroidalert.asteroidalert.domain.service.AsteroidServiceImpl;
import com.asteroidalert.asteroidalert.domain.service.RefreshTokenServiceImpl;
import com.asteroidalert.asteroidalert.domain.service.UserServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class BeanConfig {

    @Value("${nasa.api.base-url}")
    private String baseUrl;

    @Value("${timeout-config.connection-timeout}")
    private int connectionTimeout;

    @Value("${timeout-config.read-timeout}")
    private int readTimeout;

    @Bean
    public RestClient restClient() {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(connectionTimeout));
        factory.setReadTimeout(Duration.ofSeconds(readTimeout));

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Bean
    public AsteroidUseCase asteroidUseCase(NasaGatewayPort nasaGateway, SearchHistoryRepositoryPort searchHistoryRepositoryPort, EventPublisherPort eventPublisherPort) {
        return new AsteroidServiceImpl(nasaGateway, searchHistoryRepositoryPort, eventPublisherPort);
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
