package com.asteroidalert.asteroidalert;

import com.asteroidalert.asteroidalert.infrastructure.config.SecurityConfig;
import com.asteroidalert.asteroidalert.infrastructure.security.filter.JwtAuthFilter;
import com.asteroidalert.asteroidalert.infrastructure.web.AuthController;
import com.asteroidalert.asteroidalert.infrastructure.web.GlobalExceptionHandler;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@WebMvcTest(
        excludeAutoConfiguration = {
                SecurityAutoConfiguration.class,
                SecurityFilterAutoConfiguration.class
        },
        excludeFilters = {
                @ComponentScan.Filter(
                        type = FilterType.ASSIGNABLE_TYPE,
                        classes = {
                                JwtAuthFilter.class,
                                SecurityConfig.class,
                                AuthController.class,
                                GlobalExceptionHandler.class
                        }
                )
        }
)
public @interface WebMvcTestAsteroidController {
    Class<?>[] controllers() default {};
}
