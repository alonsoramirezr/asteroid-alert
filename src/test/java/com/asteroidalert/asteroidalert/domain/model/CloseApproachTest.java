package com.asteroidalert.asteroidalert.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;


public class CloseApproachTest {

    @Test
    void shouldBeVeryCloseWhenUnder10Lunar() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 9);
        assertTrue(closeApproach.isVeryClose());
    }

    @Test
    void shouldNotBeVeryCloseWhenOver10Lunar() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 11);
        assertFalse(closeApproach.isVeryClose());
    }
}
