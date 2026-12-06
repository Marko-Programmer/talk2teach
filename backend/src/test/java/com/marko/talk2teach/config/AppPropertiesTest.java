package com.marko.talk2teach.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that talk2teach.* values from application.yml are bound and the Clock uses the school time zone.
 * Starts only the config classes, so no database is needed.
 */
class AppPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(AppProperties.class)
    @Import(ClockConfig.class)
    static class TestConfig {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(TestConfig.class);

    @Test
    @DisplayName("Default business values from application.yml are bound to AppProperties")
    void appProperties_whenDefaultConfig_bindsDocumentedDefaults() {
        contextRunner.run(context -> {
            AppProperties properties = context.getBean(AppProperties.class);

            assertThat(properties.timezone()).isEqualTo(ZoneId.of("Europe/Kyiv"));
            assertThat(properties.booking().minLeadTime()).isEqualTo(Duration.ofHours(2));
            assertThat(properties.booking().maxPlannedPerParent()).isEqualTo(10);
            assertThat(properties.slots().maxDaysAhead()).isEqualTo(60);
            assertThat(properties.slots().maxPerBatch()).isEqualTo(30);
            assertThat(properties.slots().minLength()).isEqualTo(Duration.ofMinutes(5));
            assertThat(properties.slots().maxLength()).isEqualTo(Duration.ofMinutes(60));
            assertThat(properties.security().jwtTtl()).isEqualTo(Duration.ofHours(8));
            assertThat(properties.security().maxFailedLogins()).isEqualTo(5);
            assertThat(properties.security().lockDuration()).isEqualTo(Duration.ofMinutes(15));
            assertThat(properties.school().lastGrade()).isEqualTo(11);
            assertThat(properties.scheduler().completeMeetingsCron()).isEqualTo("0 */15 * * * *");
        });
    }

    @Test
    @DisplayName("Clock uses the time zone from talk2teach.timezone")
    void clock_whenTimezoneConfigured_usesThatZone() {
        contextRunner
                .withPropertyValues("talk2teach.timezone=Europe/Warsaw")
                .run(context -> assertThat(context.getBean(Clock.class).getZone())
                        .isEqualTo(ZoneId.of("Europe/Warsaw")));
    }

    @Test
    @DisplayName("Clock uses Europe/Kyiv by default")
    void clock_whenDefaultConfig_usesKyivZone() {
        contextRunner.run(context -> assertThat(context.getBean(Clock.class).getZone())
                .isEqualTo(ZoneId.of("Europe/Kyiv")));
    }
}
