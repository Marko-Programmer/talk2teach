package com.marko.talk2teach.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * One source of "now" for the whole backend (ADR-0009).
 * Services use {@code LocalDateTime.now(clock)}; tests replace it with {@code Clock.fixed(...)}.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(AppProperties properties) {
        return Clock.system(properties.timezone());
    }
}
