package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.WebMvcTestWithoutSecurity;
import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase;
import com.asteroidalert.asteroidalert.domain.ports.in.RefreshTokenUseCase.RotatedToken;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import com.asteroidalert.asteroidalert.infrastructure.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTestWithoutSecurity(controllers = AuthController.class)
@Import(GlobalExceptionHandler.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private RefreshTokenUseCase refreshTokenUseCase;

    @MockitoBean
    private UserUseCase userUseCase;

    @Test
    void shouldReturnTokenPairWhenLoginSuccessful() throws Exception {
        User user = new User("1", "Alonso", "alonso@mail.com",
                "encoded_pass", "ADMIN", "team-1");

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateAccessToken(any())).thenReturn("access_token_generado");
        when(refreshTokenUseCase.issue("1")).thenReturn(Result.ok("refresh_token_generado"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "email": "alonso@mail.com",
                        "password": "admin123"
                    }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access_token_generado"))
                .andExpect(jsonPath("$.refreshToken").value("refresh_token_generado"));
    }

    @Test
    void shouldReturn401WhenCredentialsInvalid() throws Exception {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "email": "alonso@mail.com",
                        "password": "wrongpassword"
                    }
                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnNewTokenPairWhenRefreshValid() throws Exception {
        User user = new User("1", "Alonso", "alonso@mail.com",
                "encoded_pass", "ADMIN", "team-1");

        when(refreshTokenUseCase.rotate("old_refresh"))
                .thenReturn(Result.ok(new RotatedToken("1", "new_refresh")));
        when(userUseCase.findById("1")).thenReturn(Result.ok(user));
        when(jwtService.generateAccessToken(any())).thenReturn("new_access");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    { "refreshToken": "old_refresh" }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new_access"))
                .andExpect(jsonPath("$.refreshToken").value("new_refresh"));
    }

    @Test
    void shouldReturn401WhenRefreshTokenInvalid() throws Exception {
        when(refreshTokenUseCase.rotate(any()))
                .thenReturn(Result.fail("Invalid refresh token", "REFRESH_TOKEN_INVALID"));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    { "refreshToken": "garbage" }
                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn204WhenLogout() throws Exception {
        when(refreshTokenUseCase.revoke(any())).thenReturn(Result.ok(null));

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    { "refreshToken": "some_refresh" }
                """))
                .andExpect(status().isNoContent());
    }
}
