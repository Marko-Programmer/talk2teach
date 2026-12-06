package com.marko.talk2teach.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Stable, machine-readable error codes (docs/05-api-contract.md section 2).
 * The frontend maps each code to a Ukrainian message.
 */
@Getter
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    BUSINESS_RULE_VIOLATION(HttpStatus.BAD_REQUEST),
    PASSWORD_POLICY(HttpStatus.BAD_REQUEST),
    OLD_PASSWORD_INCORRECT(HttpStatus.BAD_REQUEST),
    /** Request the API does not support (wrong HTTP method, wrong content type). The real HTTP status is kept. */
    BAD_REQUEST(HttpStatus.BAD_REQUEST),

    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),

    FORBIDDEN(HttpStatus.FORBIDDEN),
    PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN),

    NOT_FOUND(HttpStatus.NOT_FOUND),

    EMAIL_TAKEN(HttpStatus.CONFLICT),
    SLOT_NOT_AVAILABLE(HttpStatus.CONFLICT),
    SLOT_OVERLAP(HttpStatus.CONFLICT),
    SLOT_BOOKED(HttpStatus.CONFLICT),
    DUPLICATE_MEETING(HttpStatus.CONFLICT),
    MEETING_LIMIT(HttpStatus.CONFLICT),
    MEETING_NOT_CANCELLABLE(HttpStatus.CONFLICT),
    HOMEROOM_TAKEN(HttpStatus.CONFLICT),
    LAST_CHILD(HttpStatus.CONFLICT),
    LAST_ADMIN(HttpStatus.CONFLICT),

    ACCOUNT_LOCKED(HttpStatus.LOCKED),

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }
}
