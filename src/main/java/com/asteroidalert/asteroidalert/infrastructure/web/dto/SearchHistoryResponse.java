package com.asteroidalert.asteroidalert.infrastructure.web.dto;

import com.asteroidalert.asteroidalert.domain.model.SearchHistory;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SearchHistoryResponse(
        String id,
        String userId,
        String userName,
        LocalDate startDate,
        LocalDate endDate,
        int resultCount,
        LocalDateTime searchedAt

) {
    public static SearchHistoryResponse from(SearchHistory searchHistory) {

        return new SearchHistoryResponse(
                searchHistory.getId(),
                searchHistory.getUserId(),
                searchHistory.getUserName(),
                searchHistory.getStartDate(),
                searchHistory.getEndDate(),
                searchHistory.getResultCount(),
                searchHistory.getSearchedAt()
        );
    }
}
