package com.asteroidalert.asteroidalert.domain.ports.in;

import com.asteroidalert.asteroidalert.domain.model.Result;

public interface RefreshTokenUseCase {
    Result<String> issue(String userId);
    Result<RotatedToken> rotate(String rawToken);
    Result<Void> revoke(String rawToken);
    Result<Void> revokeAllForUser(String userId);
    record RotatedToken(String userId, String newRawToken) {}
}
