package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class UserRepositoryAdapterTest {

    @Autowired
    private UserJpaRepository jpaRepository;

    @Autowired
    private SearchHistoryJpaRepository searchHistoryJpaRepository;

    @Autowired
    private RefreshTokenJpaRepository refreshTokenJpaRepository;

    private UserRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new UserRepositoryAdapter(jpaRepository);

        // delete children before users to respect FK constraints
        refreshTokenJpaRepository.deleteAll();
        searchHistoryJpaRepository.deleteAll();
        jpaRepository.deleteAll();
    }

    @Test
    void shouldSaveUserSuccessfully() {
        User user = new User("1", "Alonso", "alonso@mail.com", "encoded_pass", "ADMIN", "team-1");

        User saved = adapter.save(user);

        assertEquals("Alonso", saved.getName());
        assertEquals("alonso@mail.com", saved.getEmail());
        assertEquals("ADMIN", saved.getRole());
    }

    @Test
    void shouldFindUserByEmail() {
        User user = new User("1", "Alonso", "alonso@mail.com", "encoded_pass", "ADMIN", "team-1");
        adapter.save(user);

        Optional<User> result = adapter.findByEmail("alonso@mail.com");

        assertTrue(result.isPresent());
        assertEquals("alonso@mail.com", result.get().getEmail());
        assertEquals("Alonso", result.get().getName());
    }

    @Test
    void shouldReturnEmpy() {
        User user = new User("1", "Alonso", "alonso@mail.com", "encoded_pass", "ADMIN", "team-1");
        Optional<User> result = adapter.findByEmail("alonso@mail.com");
        assertFalse(result.isPresent());
    }

    @Test
    void shouldReturnAllUsers() {
        User user1 = new User("1", "Alonso", "alonso@mail.com", "encoded_pass", "ADMIN", "team-1");
        User user2 = new User("2", "John", "john@mail.com", "encoded_pass", "USER", "team-2");
        adapter.save(user1);
        adapter.save(user2);
        List<User> result = adapter.findAll();
        assertFalse(result.isEmpty());
        assertEquals(2, result.size());
    }
}
