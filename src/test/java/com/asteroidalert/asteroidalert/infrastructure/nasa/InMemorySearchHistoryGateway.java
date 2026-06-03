package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.asteroidalert.asteroidalert.domain.model.SearchHistory;
import com.asteroidalert.asteroidalert.domain.ports.out.SearchHistoryRepositoryPort;
import java.util.List;

public class InMemorySearchHistoryGateway implements SearchHistoryRepositoryPort {

    private final List<SearchHistory> searchHistoryList;

    public InMemorySearchHistoryGateway(List<SearchHistory> searchHistoryList) {
        this.searchHistoryList = searchHistoryList;
    }

    @Override
    public SearchHistory save(SearchHistory searchHistory) {
        return null;
    }

    @Override
    public List<SearchHistory> findByUserId(String userId) {
        return searchHistoryList
                .stream()
                .filter(searchHistory -> searchHistory.getUserId().equals(userId))
                .toList();
    }

    @Override
    public List<SearchHistory> findAllWithUsers() {
        return searchHistoryList;
    }
}
