package com.asteroidalert.asteroidalert.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;


public class SearchHistory {
    private final String id;
    private final String userId;
    private final String userName;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final int resultCount;
    private final LocalDateTime searchedAt;

    public SearchHistory(String id, String userId, String userName, LocalDate startDate, LocalDate endDate, int resultCount, LocalDateTime searchedAt) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.resultCount = resultCount;
        this.searchedAt = searchedAt;
    }

    public String getId()     { return id; }
    public String getUserId()   { return userId; }
    public String getUserName() { return userName; }
    public LocalDate getStartDate()  { return startDate; }
    public LocalDate getEndDate()   { return endDate; }
    public int getResultCount() { return resultCount; }
    public LocalDateTime getSearchedAt()   { return searchedAt; }

}
