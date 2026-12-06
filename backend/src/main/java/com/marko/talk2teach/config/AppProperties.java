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
        Scheduler scheduler,
        Cors cors,
        BootstrapAdmin bootstrapAdmin
) {

    /** BR-16, BR-19 */
    public record Booking(Duration minLeadTime, int maxPlannedPerParent) {
    }

    /** BR-10, BR-11, BR-12 */
    public record Slots(int maxDaysAhead, int maxPerBatch, Duration minLength, Duration maxLength) {
    }

    /** BR-06, BR-07. {@code jwtSecret} is base64 of at least 32 random bytes (T2T_JWT_SECRET). */
    public record Security(String jwtSecret, Duration jwtTtl, int maxFailedLogins, Duration lockDuration) {
    }

    /** BR-27 */
    public record School(int lastGrade) {
    }

    /** BR-24 */
    public record Scheduler(String completeMeetingsCron) {
    }

    /** The only origin the browser may call the API from (docs/08 section 4). */
    public record Cors(String allowedOrigin) {
    }

    /**
     * First admin created on startup when no admin exists (FR-ADM-10, docs/06 section 5.4).
     * Empty values mean "not configured".
     */
    public record BootstrapAdmin(String email, String password) {
    }
}
