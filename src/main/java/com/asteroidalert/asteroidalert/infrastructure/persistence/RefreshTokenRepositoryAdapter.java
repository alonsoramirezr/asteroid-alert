package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.RefreshToken;
import com.asteroidalert.asteroidalert.domain.ports.out.RefreshTokenRepositoryPort;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.RefreshTokenEntity;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    public RefreshTokenRepositoryAdapter(RefreshTokenJpaRepository refreshTokenJpaRepository) {
        this.refreshTokenJpaRepository = refreshTokenJpaRepository;
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        return toDomain(refreshTokenJpaRepository.save(toEntity(refreshToken)));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return refreshTokenJpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    public void revokeByUserId(String userId) {
        refreshTokenJpaRepository.revokeByUserId(userId);
    }

    @Override
    public void deleteExpired(LocalDateTime now) {
        refreshTokenJpaRepository.deleteByExpiresAtBefore(now);
    }

    private RefreshTokenEntity toEntity(RefreshToken token) {
        return new RefreshTokenEntity(
                token.getId(),
                token.getUserId(),
                token.getTokenHash(),
                token.getExpiresAt(),
                token.isRevoked(),
                token.isRotated(),
                token.getCreatedAt()
        );
    }

    private RefreshToken toDomain(RefreshTokenEntity entity) {
        return new RefreshToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.isRevoked(),
                entity.isRotated(),
                entity.getCreatedAt()
        );
    }
}
