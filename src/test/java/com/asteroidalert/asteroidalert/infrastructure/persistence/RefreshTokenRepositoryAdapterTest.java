package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.RefreshToken;
import com.asteroidalert.asteroidalert.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class RefreshTokenRepositoryAdapterTest {

    @Autowired
    private RefreshTokenJpaRepository refreshTokenJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private SearchHistoryJpaRepository searchHistoryJpaRepository;

    private RefreshTokenRepositoryAdapter adapter;
    private String userId;

    @BeforeEach
    void setUp() {
        adapter = new RefreshTokenRepositoryAdapter(refreshTokenJpaRepository);

        // Orden importa por las FK a users: primero las tablas hijas.
        refreshTokenJpaRepository.deleteAll();
        searchHistoryJpaRepository.deleteAll();
        userJpaRepository.deleteAll();

        // El refresh token tiene FK a users; creamos primero un usuario.
        userId = UUID.randomUUID().toString();
        new UserRepositoryAdapter(userJpaRepository).save(
                new User(userId, "Alonso", "alonso@mail.com", "encoded", "ADMIN", "team-1"));
    }

    private RefreshToken buildToken(String tokenHash, LocalDateTime expiresAt, boolean revoked) {
        return new RefreshToken(
                UUID.randomUUID().toString(), userId, tokenHash, expiresAt, revoked, false, LocalDateTime.now());
    }

    @Test
    void shouldSaveAndFindByTokenHash() {
        RefreshToken token = buildToken("hash-abc", LocalDateTime.now().plusDays(7), false);

        adapter.save(token);
        Optional<RefreshToken> found = adapter.findByTokenHash("hash-abc");

        assertTrue(found.isPresent());
        assertEquals(userId, found.get().getUserId());
        assertFalse(found.get().isRevoked());
    }

    @Test
    void shouldReturnEmptyWhenTokenHashNotFound() {
        assertTrue(adapter.findByTokenHash("does-not-exist").isEmpty());
    }

    @Test
    void revokeByUserIdShouldMarkAllUserTokensRevoked() {
        adapter.save(buildToken("hash-1", LocalDateTime.now().plusDays(7), false));
        adapter.save(buildToken("hash-2", LocalDateTime.now().plusDays(7), false));

        adapter.revokeByUserId(userId);

        assertTrue(adapter.findByTokenHash("hash-1").get().isRevoked());
        assertTrue(adapter.findByTokenHash("hash-2").get().isRevoked());
    }

    @Test
    void deleteExpiredShouldRemoveOnlyExpiredTokens() {
        adapter.save(buildToken("expired", LocalDateTime.now().minusDays(1), false));
        adapter.save(buildToken("active", LocalDateTime.now().plusDays(7), false));

        adapter.deleteExpired(LocalDateTime.now());

        assertTrue(adapter.findByTokenHash("expired").isEmpty());
        assertTrue(adapter.findByTokenHash("active").isPresent());
    }
}
