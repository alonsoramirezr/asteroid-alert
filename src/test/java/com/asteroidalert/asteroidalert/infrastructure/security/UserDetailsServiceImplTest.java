package com.asteroidalert.asteroidalert.infrastructure.security;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class UserDetailsServiceImplTest {
    private UserDetailsServiceImpl userDetailsService;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        userUseCase = mock(UserUseCase.class);
        userDetailsService = new UserDetailsServiceImpl(userUseCase);
    }

    @Test
    void shouldLoadUserByUsername() {
        User user = new User("1", "Alonso", "alonso@mail.com",
                "encoded_pass", "ADMIN", "team-1");
        when(userUseCase.findByEmail("alonso@mail.com"))
                .thenReturn(Result.ok(user));

        UserDetails result = userDetailsService.loadUserByUsername("alonso@mail.com");

        assertEquals("alonso@mail.com", result.getUsername());
        assertEquals("encoded_pass", result.getPassword());
    }

    @Test
    void shouldThrowWhenUserNotFound() {
        when(userUseCase.findByEmail("noexiste@mail.com"))
                .thenReturn(Result.fail("User not found", "USER_NOT_FOUND"));

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("noexiste@mail.com"));
    }

    @Test
    void shouldReturnCorrectAuthorities() {
        User user = new User("1", "Alonso", "alonso@mail.com",
                "encoded_pass", "ADMIN", "team-1");
        when(userUseCase.findByEmail("alonso@mail.com"))
                .thenReturn(Result.ok(user));

        UserDetails result = userDetailsService.loadUserByUsername("alonso@mail.com");

        assertTrue(result.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }
}
