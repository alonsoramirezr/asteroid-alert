package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import com.asteroidalert.asteroidalert.infrastructure.security.JwtService;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.LoginRequest;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.RefreshRequest;
import com.asteroidalert.asteroidalert.infrastructure.web.dto.TokenPairResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.asteroidalert.asteroidalert.domain.shared.ResultUnwrapper.unwrapOrThrow;

@Tag(name = "Authentication", description = "JWT authentication endpoints")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final UserUseCase userUseCase;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtService jwtService,
                          RefreshTokenUseCase refreshTokenUseCase,
                          UserUseCase userUseCase) {
        this.authenticationManager = authenticationManager;
        this.jwtService            = jwtService;
        this.refreshTokenUseCase   = refreshTokenUseCase;
        this.userUseCase           = userUseCase;
    }

    @Operation(summary = "Login",
            description = "Authenticate with email and password to receive an access token and a refresh token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful — returns access + refresh tokens"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping("/login")
    public ResponseEntity<TokenPairResponse> login(@RequestBody LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        User user = (User) auth.getPrincipal();

        String accessToken  = jwtService.generateAccessToken(user);
        String refreshToken = unwrapOrThrow(refreshTokenUseCase.issue(user.getId()));

        return ResponseEntity.ok(new TokenPairResponse(accessToken, refreshToken));
    }

    @Operation(summary = "Refresh tokens",
            description = "Exchange a valid refresh token for a new access token and a rotated refresh token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Returns a new access + refresh token pair"),
            @ApiResponse(responseCode = "401", description = "Refresh token invalid, expired or reused")
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenPairResponse> refresh(@RequestBody RefreshRequest request) {
        RefreshTokenUseCase.RotatedToken rotated =
            unwrapOrThrow(refreshTokenUseCase.rotate(request.refreshToken()));

        User user = unwrapOrThrow(userUseCase.findById(rotated.userId()));
        String accessToken = jwtService.generateAccessToken(user);

        return ResponseEntity.ok(new TokenPairResponse(accessToken, rotated.newRawToken()));
    }

    @Operation(summary = "Logout",
            description = "Revoke the refresh token (and the whole token family) so it can no longer be used")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logout successful — token revoked")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody RefreshRequest request) {
        unwrapOrThrow(refreshTokenUseCase.revoke(request.refreshToken()));
        return ResponseEntity.noContent().build();
    }
}
