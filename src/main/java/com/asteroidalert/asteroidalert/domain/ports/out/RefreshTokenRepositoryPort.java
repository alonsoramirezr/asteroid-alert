package com.asteroidalert.asteroidalert.domain.ports.out;

import com.asteroidalert.asteroidalert.domain.model.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenRepositoryPort {
    RefreshToken save(RefreshToken refreshToken);
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void revokeByUserId(String userId);
    void deleteExpired(LocalDateTime now);
}
