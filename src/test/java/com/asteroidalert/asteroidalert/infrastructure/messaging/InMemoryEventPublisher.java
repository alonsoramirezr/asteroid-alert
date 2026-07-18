package com.asteroidalert.asteroidalert.infrastructure.messaging;

import com.asteroidalert.asteroidalert.domain.ports.out.EventPublisherPort;

import java.util.ArrayList;
import java.util.List;

public class InMemoryEventPublisher implements EventPublisherPort {

    private final List<Object> publishedEvents = new ArrayList<>();

    @Override
    public void publish(Object event) {
        publishedEvents.add(event);
    }

    public List<Object> getPublishedEvents() {
        return publishedEvents;
    }
}
