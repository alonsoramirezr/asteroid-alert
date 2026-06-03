package com.asteroidalert.asteroidalert.infrastructure.persistence;

import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import com.asteroidalert.asteroidalert.domain.model.exception.UserNotFoundException;
import com.asteroidalert.asteroidalert.domain.ports.out.SearchHistoryRepositoryPort;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.SearchHistoryEntity;
import com.asteroidalert.asteroidalert.infrastructure.persistence.entities.UserEntity;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class SearchHistoryRepositoryAdapter implements SearchHistoryRepositoryPort {

    private final SearchHistoryJpaRepository searchHistoryJpaRepository;
    private final UserJpaRepository userJpaRepository;

    public SearchHistoryRepositoryAdapter(SearchHistoryJpaRepository jpaRepository, UserJpaRepository userJpaRepository) {
        this.searchHistoryJpaRepository = jpaRepository;
        this.userJpaRepository = userJpaRepository;
    }


    @Override
    public SearchHistory save(SearchHistory searchHistory) {
        UserEntity userEntity = userJpaRepository.findById(searchHistory.getUserId())
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found: " + searchHistory.getUserId()));

        return toDomain(searchHistoryJpaRepository.save(toEntity(searchHistory, userEntity)));
    }

    @Override
    public List<SearchHistory> findByUserId(String userId) {
        return searchHistoryJpaRepository.findByUserId(userId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<SearchHistory> findAllWithUsers() {
        return searchHistoryJpaRepository.findAll()
                .stream()
                .map(entity -> {
                    String userName = entity.getUser().getName();
                    return toDomain(entity);
                })
                .toList();
    }


    private SearchHistoryEntity toEntity(SearchHistory searchHistory, UserEntity user) {
        return new SearchHistoryEntity(
                searchHistory.getId(),
                user,
                searchHistory.getStartDate(),
                searchHistory.getEndDate(),
                searchHistory.getResultCount(),
                searchHistory.getSearchedAt()
        );
    }

    private SearchHistory toDomain(SearchHistoryEntity searchHistoryEntity) {
        return new SearchHistory(
                searchHistoryEntity.getId(),
                searchHistoryEntity.getUser().getId(),
                searchHistoryEntity.getUser().getName(),
                searchHistoryEntity.getStartDate(),
                searchHistoryEntity.getEndDate(),
                searchHistoryEntity.getResultCount(),
                searchHistoryEntity.getSearchedAt()
        );
    }
}
