package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.infrastructure.nasa.InMemorySearchHistoryGateway;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class SearchHistoryRepositoryAdapterTest {

    @Autowired
    private SearchHistoryJpaRepository searchHistoryJpaRepository;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private RefreshTokenJpaRepository refreshTokenJpaRepository;

    private SearchHistoryRepositoryAdapter adapter;

    private UserEntity savedUser;

    @BeforeEach
    void setUp() {
        adapter = new SearchHistoryRepositoryAdapter(searchHistoryJpaRepository, userJpaRepository);
        // delete children before users to respect FK constraints
        refreshTokenJpaRepository.deleteAll();
        searchHistoryJpaRepository.deleteAll();
        userJpaRepository.deleteAll();

        UserEntity user1 = userJpaRepository.save(new UserEntity(
                "user-1", "John", "john@mail.com", "encoded_pass", "USER", "team-1", new ArrayList<>()
        ));

        UserEntity user2 = userJpaRepository.save(new UserEntity(
                "user-2", "Bob", "bob@mail.com", "encoded_pass", "USER", "team-1", new ArrayList<>()
        ));

        savedUser = user1;

        adapter.save(new SearchHistory("sh-1", user1.getId(), user1.getName(),
                LocalDate.now(), LocalDate.now().plusDays(1), 3, LocalDateTime.now()));
        adapter.save(new SearchHistory("sh-2", user1.getId(), user1.getName(),
                LocalDate.now(), LocalDate.now().plusDays(1), 3, LocalDateTime.now()));
        adapter.save(new SearchHistory("sh-3", user2.getId(), user2.getName(),
                LocalDate.now(), LocalDate.now().plusDays(2), 4, LocalDateTime.now()));
        adapter.save(new SearchHistory("sh-4", user2.getId(), user2.getName(),
                LocalDate.now(), LocalDate.now().plusDays(2), 4, LocalDateTime.now()));
    }

    @Test
    void shouldSaveSearchHistorySuccessfully() {
        SearchHistory searchHistory = new SearchHistory(
                "sh-5",
                savedUser.getId(),      // ← ID, no email
                savedUser.getName(),
                LocalDate.now(),
                LocalDate.now().plusDays(3),
                5,
                LocalDateTime.now()
        );

        SearchHistory saved = adapter.save(searchHistory);

        assertEquals("sh-5", saved.getId());
        assertEquals(savedUser.getId(), saved.getUserId());
        assertEquals(5, saved.getResultCount());
    }

    @Test
    void shouldFindSearchHistoryByUserId() {
        adapter.save(new SearchHistory("sh-5", savedUser.getId(), savedUser.getName(),
                LocalDate.now(), LocalDate.now().plusDays(3), 5, LocalDateTime.now()));
        adapter.save(new SearchHistory("sh-6", savedUser.getId(), savedUser.getName(),
                LocalDate.now(), LocalDate.now().plusDays(5), 10, LocalDateTime.now()));

        // El setUp ya guardó 2 búsquedas para user1, más estas 2 = 4 en total
        List<SearchHistory> result = adapter.findByUserId(savedUser.getId());

        assertEquals(4, result.size());
        assertTrue(result.stream().allMatch(sh -> sh.getUserId().equals(savedUser.getId())));
    }

    @Test
    void shouldReturnEmptyWhenNoSearchHistoryForUser() {
        List<SearchHistory> result = adapter.findByUserId("id-inexistente");
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindAllWithUsers() {
        // El setUp ya guardó 4 búsquedas
        List<SearchHistory> result = adapter.findAllWithUsers();
        assertEquals(4, result.size());
    }

    @Test
    void shouldMapUserNameCorrectlyOnSave() {
        SearchHistory searchHistory = new SearchHistory(
                "sh-5", savedUser.getId(), savedUser.getName(),
                LocalDate.now(), LocalDate.now().plusDays(3), 5, LocalDateTime.now()
        );

        SearchHistory saved = adapter.save(searchHistory);
        assertEquals(savedUser.getName(), saved.getUserName());
    }
}
