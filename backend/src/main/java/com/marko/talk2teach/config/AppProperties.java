package com.marko.talk2teach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;

/**
 * Business values from {@code talk2teach.*} in application.yml
 * (docs/03-domain-model.md section 5).
 */
@ConfigurationProperties(prefix = "talk2teach")
public record AppProperties(
        ZoneId timezone,
        Booking booking,
        Slots slots,
        Security security,
        School school,
        Scheduler scheduler
) {

    /** BR-16, BR-19 */
    public record Booking(Duration minLeadTime, int maxPlannedPerParent) {
    }

    /** BR-10, BR-11, BR-12 */
    public record Slots(int maxDaysAhead, int maxPerBatch, Duration minLength, Duration maxLength) {
    }

    /** BR-06, BR-07 */
    public record Security(Duration jwtTtl, int maxFailedLogins, Duration lockDuration) {
    }

    /** BR-27 */
    public record School(int lastGrade) {
    }

    /** BR-24 */
    public record Scheduler(String completeMeetingsCron) {
    }
}
