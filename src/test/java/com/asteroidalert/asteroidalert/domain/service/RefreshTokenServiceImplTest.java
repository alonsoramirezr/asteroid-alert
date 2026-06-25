package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.RefreshToken;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase.RotatedToken;
import com.asteroidalert.asteroidalert.domain.ports.out.RefreshTokenRepositoryPort;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenServiceImplTest {

    private static final long SEVEN_DAYS_MS = 604_800_000L;

    /** Doble en memoria del puerto, con upsert por id (igual que el adaptador real). */
    private static class InMemoryRefreshTokenRepository implements RefreshTokenRepositoryPort {
        final Map<String, RefreshToken> store = new HashMap<>();

        @Override
        public RefreshToken save(RefreshToken token) {
            store.put(token.getId(), token);
            return token;
        }

        @Override
        public Optional<RefreshToken> findByTokenHash(String tokenHash) {
            return store.values().stream()
                    .filter(t -> t.getTokenHash().equals(tokenHash))
                    .findFirst();
        }

        @Override
        public void revokeByUserId(String userId) {
            store.replaceAll((id, t) -> t.getUserId().equals(userId)
                    ? new RefreshToken(t.getId(), t.getUserId(), t.getTokenHash(),
                                       t.getExpiresAt(), true, t.isRotated(), t.getCreatedAt())
                    : t);
        }

        @Override
        public void deleteExpired(LocalDateTime now) {
            store.values().removeIf(t -> t.isExpired(now));
        }
    }

    private static String code(Result<?> result) {
        return ((Result.Failure<?>) result).errorCode();
    }

    @Test
    void issueShouldPersistHashedTokenAndReturnRawToken() {
        var repo = new InMemoryRefreshTokenRepository();
        var service = new RefreshTokenServiceImpl(repo, SEVEN_DAYS_MS);

        Result<String> result = service.issue("user-1");

        assertTrue(result.isSuccess());
        String rawToken = result.getValueOrEmpty().orElseThrow();
        assertFalse(rawToken.isBlank());

        RefreshToken stored = repo.store.values().iterator().next();
        assertEquals("user-1", stored.getUserId());
        assertNotEquals(rawToken, stored.getTokenHash(), "se debe guardar el hash, no el token en claro");
        assertFalse(stored.isRevoked());
        assertTrue(stored.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void rotateShouldRevokeOldTokenAndIssueNewOne() {
        var repo = new InMemoryRefreshTokenRepository();
        var service = new RefreshTokenServiceImpl(repo, SEVEN_DAYS_MS);
        String oldRaw = service.issue("user-1").getValueOrEmpty().orElseThrow();

        Result<RotatedToken> result = service.rotate(oldRaw);

        assertTrue(result.isSuccess());
        RotatedToken rotated = result.getValueOrEmpty().orElseThrow();
        assertEquals("user-1", rotated.userId());
        assertNotEquals(oldRaw, rotated.newRawToken());

        // el viejo quedó revocado; existe un nuevo token activo
        assertEquals(2, repo.store.size());
        long active = repo.store.values().stream().filter(t -> !t.isRevoked()).count();
        assertEquals(1, active);
    }

    @Test
    void rotateShouldFailForUnknownToken() {
        var service = new RefreshTokenServiceImpl(new InMemoryRefreshTokenRepository(), SEVEN_DAYS_MS);

        Result<RotatedToken> result = service.rotate("token-inexistente");

        assertFalse(result.isSuccess());
        assertEquals("REFRESH_TOKEN_INVALID", code(result));
    }

    @Test
    void rotateShouldFailForExpiredToken() {
        var repo = new InMemoryRefreshTokenRepository();
        // expiración negativa → el token nace ya expirado
        var service = new RefreshTokenServiceImpl(repo, -1000L);
        String expiredRaw = service.issue("user-1").getValueOrEmpty().orElseThrow();

        Result<RotatedToken> result = service.rotate(expiredRaw);

        assertFalse(result.isSuccess());
        assertEquals("REFRESH_TOKEN_EXPIRED", code(result));
    }

    @Test
    void rotateShouldDetectReuseAndRevokeWholeFamily() {
        var repo = new InMemoryRefreshTokenRepository();
        var service = new RefreshTokenServiceImpl(repo, SEVEN_DAYS_MS);
        String oldRaw = service.issue("user-1").getValueOrEmpty().orElseThrow();

        // primer uso: rota correctamente (el viejo queda revocado)
        service.rotate(oldRaw);

        // segundo uso del MISMO token viejo → reuso detectado
        Result<RotatedToken> reuse = service.rotate(oldRaw);

        assertFalse(reuse.isSuccess());
        assertEquals("REFRESH_TOKEN_REUSE", code(reuse));
        // toda la familia del usuario quedó revocada
        assertTrue(repo.store.values().stream().allMatch(RefreshToken::isRevoked));
    }

    @Test
    void rotatingALoggedOutTokenIsRevokedNotReuse() {
        var repo = new InMemoryRefreshTokenRepository();
        var service = new RefreshTokenServiceImpl(repo, SEVEN_DAYS_MS);
        String raw = service.issue("user-1").getValueOrEmpty().orElseThrow();

        // logout (no rotación) → el token queda revocado pero NO rotado
        service.revoke(raw);

        Result<RotatedToken> result = service.rotate(raw);

        assertFalse(result.isSuccess());
        // sesión cerrada normal, no se reporta como reuso
        assertEquals("REFRESH_TOKEN_REVOKED", code(result));
    }

    @Test
    void revokeShouldRevokeFamilyAndIsIdempotent() {
        var repo = new InMemoryRefreshTokenRepository();
        var service = new RefreshTokenServiceImpl(repo, SEVEN_DAYS_MS);
        String raw = service.issue("user-1").getValueOrEmpty().orElseThrow();

        Result<Void> result = service.revoke(raw);

        assertTrue(result.isSuccess());
        assertTrue(repo.store.values().stream().allMatch(RefreshToken::isRevoked));

        // logout de un token desconocido no falla (idempotente)
        assertTrue(service.revoke("desconocido").isSuccess());
    }
}
