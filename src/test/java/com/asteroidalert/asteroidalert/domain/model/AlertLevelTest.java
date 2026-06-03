package com.asteroidalert.asteroidalert.domain.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;


public class AlertLevelTest {

    @Test
    void shouldBeCriticalWhenHazardousAndVeryClose() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 9);
        DiameterRange diameter = new DiameterRange(15000, 30000);
        AlertLevel alertLevel = AlertLevel.calculate(true, diameter, closeApproach);
        assertInstanceOf(AlertLevel.Critical.class, alertLevel);
    }

    @Test
    void shouldBeHighWhenHazardousAndNotVeryClose() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 100);
        DiameterRange diameter = new DiameterRange(15000, 30000);
        AlertLevel alertLevel = AlertLevel.calculate(true, diameter, closeApproach);
        assertInstanceOf(AlertLevel.High.class, alertLevel);
    }

    @Test
    void shouldBeMediumWhenLargeAsteroid() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 90);
        DiameterRange diameter = new DiameterRange(1500, 150);
        AlertLevel alertLevel = AlertLevel.calculate(false, diameter, closeApproach);
        assertInstanceOf(AlertLevel.Medium.class, alertLevel);
    }

    @Test
    void shouldBeLowWhenSmallAndFar() {
        CloseApproach closeApproach = new CloseApproach(LocalDate.now(), 3000, 8, 110);
        DiameterRange diameter = new DiameterRange(1500, 150);
        AlertLevel alertLevel = AlertLevel.calculate(false, diameter, closeApproach);
        assertInstanceOf(AlertLevel.Low.class, alertLevel);
    }
}
