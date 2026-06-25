package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.RefreshToken;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase;
import com.asteroidalert.asteroidalert.domain.ports.out.RefreshTokenRepositoryPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

public class RefreshTokenServiceImpl implements RefreshTokenUseCase {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 32; // 256 bits de entropía

    private final RefreshTokenRepositoryPort  refreshTokenRepositoryPort;
    private final long refreshTokenExpirationMs;

    public RefreshTokenServiceImpl(RefreshTokenRepositoryPort refreshTokenRepositoryPort, long refreshTokenExpirationMs) {
        this.refreshTokenRepositoryPort = refreshTokenRepositoryPort;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }


    @Override
    public Result<String> issue(String userId) {
        String rawToken = generateRawToken();
        LocalDateTime now = LocalDateTime.now();
        RefreshToken token = new RefreshToken(
                UUID.randomUUID().toString(),
                userId,
                sha256(rawToken),
                now.plus(Duration.ofMillis(refreshTokenExpirationMs)),
                false,
                false,
                now
        );
        refreshTokenRepositoryPort.save(token);
        return Result.ok(rawToken);
    }

    @Override
    public Result<RotatedToken> rotate(String rawToken) {
        LocalDateTime now = LocalDateTime.now();
        var found = refreshTokenRepositoryPort.findByTokenHash(sha256(rawToken));

        if (found.isEmpty())
            return Result.fail("Invalid refresh token", "REFRESH_TOKEN_INVALID");

        RefreshToken token = found.get();

        if (!token.isActive(now)) {
            if (token.isRevoked()) {
                if (token.isRotated()) {
                    refreshTokenRepositoryPort.revokeByUserId(token.getUserId());
                    return Result.fail("Refresh token reuse detected", "REFRESH_TOKEN_REUSE");
                }
                return Result.fail("Refresh token revoked", "REFRESH_TOKEN_REVOKED");
            }
            return Result.fail("Refresh token expired", "REFRESH_TOKEN_EXPIRED");
        }

        refreshTokenRepositoryPort.save(revokedCopyOf(token));
        Result<String> newRaw = issue(token.getUserId());
        return Result.ok(new RotatedToken(token.getUserId(), newRaw.getValueOrEmpty().get()));
    }

    @Override
    public Result<Void> revoke(String rawToken) {
        refreshTokenRepositoryPort.findByTokenHash(sha256(rawToken))
                .ifPresent(token -> refreshTokenRepositoryPort.revokeByUserId(token.getUserId()));
        return Result.ok(null);
    }

    @Override
    public Result<Void> revokeAllForUser(String userId) {
        refreshTokenRepositoryPort.revokeByUserId(userId);
        return Result.ok(null);
    }

    private String generateRawToken() {
        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private String sha256(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private RefreshToken revokedCopyOf(RefreshToken token) {
        return new RefreshToken(
                token.getId(),
                token.getUserId(),
                token.getTokenHash(),
                token.getExpiresAt(),
                true,
                true,
                token.getCreatedAt()
        );
    }
}
