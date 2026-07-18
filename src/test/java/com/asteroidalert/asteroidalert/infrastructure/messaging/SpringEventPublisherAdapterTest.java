package com.asteroidalert.asteroidalert.infrastructure.messaging;

import com.asteroidalert.asteroidalert.infrastructure.messaging.pub.SpringEventPublisherAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SpringEventPublisherAdapterTest {

    @Test
    void shouldDelegateToSpringApplicationEventPublisher() {
        ApplicationEventPublisher springPublisher = mock(ApplicationEventPublisher.class);
        SpringEventPublisherAdapter adapter = new SpringEventPublisherAdapter(springPublisher);

        Object event = new Object();
        adapter.publish(event);

        verify(springPublisher).publishEvent(event);
    }
}
