package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.SearchHistoryEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SearchHistoryJpaRepository extends JpaRepository<SearchHistoryEntity, String> {
    List<SearchHistoryEntity> findByUserId(String userId);

    @EntityGraph(attributePaths = {"user"})
    List<SearchHistoryEntity> findAll();
}
