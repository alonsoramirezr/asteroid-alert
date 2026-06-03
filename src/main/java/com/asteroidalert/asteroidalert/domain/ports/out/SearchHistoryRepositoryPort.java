package com.asteroidalert.asteroidalert.domain.ports.out;

import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import java.util.List;


public interface SearchHistoryRepositoryPort {
    SearchHistory save(SearchHistory searchHistory);
    List<SearchHistory> findByUserId(String userId);
    List<SearchHistory> findAllWithUsers();
}
