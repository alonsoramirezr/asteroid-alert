package com.asteroidalert.asteroidalert.domain.ports.out;

public interface EventPublisherPort {
    void publish(Object event);
}
