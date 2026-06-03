package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.*;
import com.asteroidalert.asteroidalert.domain.ports.out.UserRepositoryPort;
import com.asteroidalert.asteroidalert.infrastructure.security.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class UserServiceImplTest {
    private UserServiceImpl userService;
    private UserRepositoryPort userRepository;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository   = new InMemoryUserRepository();
        passwordEncoder  = mock(PasswordEncoder.class);

        // Definís el comportamiento del mock
        when(passwordEncoder.encode(anyString()))
                .thenAnswer(invocation -> "encoded_" + invocation.getArgument(0));

        userService = new UserServiceImpl(userRepository, passwordEncoder);
    }

    @Test
    void shouldRegisterUserSuccessfully() {
        Result<User> result = userService.register(
                "Alonso", "alonso@mail.com", "admin123", "ADMIN", "team-1");

        assertTrue(result.isSuccess());
        User user = ((Result.Success<User>) result).value();
        assertEquals("Alonso", user.getName());
        assertEquals("alonso@mail.com", user.getEmail());
        // Verificamos que el password fue encodeado
        assertEquals("encoded_admin123", user.getPassword());
    }

    @Test
    void shouldFailWhenEmailAlreadyRegistered() {
        userService.register("Alonso", "alonso@mail.com", "admin123", "ADMIN", "team-1");
        Result<User> result = userService.register(
                "Otro", "alonso@mail.com", "pass123", "USER", "team-1");

        assertFalse(result.isSuccess());
        assertEquals("EMAIL_DUPLICATE",
                ((Result.Failure<User>) result).errorCode());
    }

    @Test
    void shouldFailWhenEmailIsBlank() {
        Result<User> result = userService.register(
                "Alonso", "", "admin123", "ADMIN", "team-1");

        assertFalse(result.isSuccess());
        assertEquals("EMAIL_EMPTY",
                ((Result.Failure<User>) result).errorCode());
    }

    @Test
    void shouldFailWhenPasswordIsBlank() {
        Result<User> result = userService.register(
                "Alonso", "alonso@mail.com", "", "ADMIN", "team-1");

        assertFalse(result.isSuccess());
        assertEquals("PASSWORD_EMPTY",
                ((Result.Failure<User>) result).errorCode());
    }

    @Test
    void shouldFindUserByEmail() {
        userService.register("Alonso", "alonso@mail.com", "admin123", "ADMIN", "team-1");

        Result<User> result = userService.findByEmail("alonso@mail.com");

        assertTrue(result.isSuccess());
        assertEquals("alonso@mail.com",
                ((Result.Success<User>) result).value().getEmail());
    }

    @Test
    void shouldFailWhenUserNotFound() {
        Result<User> result = userService.findByEmail("noexiste@mail.com");

        assertFalse(result.isSuccess());
        assertEquals("USER_NOT_FOUND",
                ((Result.Failure<User>) result).errorCode());
    }

    @Test
    void shouldReturnAllUsers() {
        userService.register("Alonso", "alonso@mail.com", "admin123", "ADMIN", "team-1");
        userService.register("Maria",  "maria@mail.com",  "pass123",  "USER",  "team-1");

        Result<List<User>> result = userService.findAll();

        assertTrue(result.isSuccess());
        assertEquals(2, ((Result.Success<List<User>>) result).value().size());
    }
}
