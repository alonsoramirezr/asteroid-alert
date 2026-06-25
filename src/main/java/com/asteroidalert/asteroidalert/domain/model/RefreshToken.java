package com.asteroidalert.asteroidalert.domain.model;
import java.time.LocalDateTime;

public class RefreshToken {

    private final String id;
    private final String userId;
    private final String tokenHash;
    private final LocalDateTime expiresAt;
    private final boolean revoked;
    private final boolean rotated;
    private final LocalDateTime createdAt;

    public RefreshToken(String id, String userId, String tokenHash,
                        LocalDateTime expiresAt, boolean revoked, boolean rotated, LocalDateTime createdAt) {
        this.id        = id;
        this.userId    = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.revoked   = revoked;
        this.rotated   = rotated;
        this.createdAt = createdAt;
    }

    public String getId()                { return id; }
    public String getUserId()            { return userId; }
    public String getTokenHash()         { return tokenHash; }
    public LocalDateTime getExpiresAt()  { return expiresAt; }
    public boolean isRevoked()           { return revoked; }
    public boolean isRotated()           { return rotated; }
    public LocalDateTime getCreatedAt()  { return createdAt; }

    public boolean isExpired(LocalDateTime now) {
        return now.isAfter(expiresAt);
    }

    public boolean isActive(LocalDateTime now) {
        return !revoked && !isExpired(now);
    }
}

