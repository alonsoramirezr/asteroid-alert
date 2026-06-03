package com.asteroidalert.asteroidalert.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;


public class DiameterRangeTest {

    @Test
    void shouldCalculateAverage() {
        DiameterRange diameter = new DiameterRange(15000, 30000);
        assertEquals(0.25, diameter.average());
    }
}
