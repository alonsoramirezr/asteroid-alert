package com.asteroidalert.asteroidalert.infrastructure.web;

import com.asteroidalert.asteroidalert.WebMvcTestWithoutSecurity;
import com.asteroidalert.asteroidalert.infrastructure.security.JwtService;
import com.asteroidalert.asteroidalert.domain.model.User;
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

    @Test
    void shouldReturnTokenWhenLoginSuccessful() throws Exception {
        User user = new User("1", "Alonso", "alonso@mail.com",
                "encoded_pass", "ADMIN", "team-1");

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken(any())).thenReturn("jwt_token_generado");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "email": "alonso@mail.com",
                        "password": "admin123"
                    }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt_token_generado"));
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
}
