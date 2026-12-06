package com.marko.talk2teach.exception;

import lombok.Getter;

import java.util.Map;

/**
 * The one exception services throw for expected errors, e.g.
 * {@code throw new ApiException(ErrorCode.SLOT_BOOKED, "BR-15: slot 12 is booked")}.
 * GlobalExceptionHandler turns it into the JSON error format of docs/05.
 */
@Getter
public class ApiException extends RuntimeException {

    private final ErrorCode code;

    /** Optional details, e.g. { field: message }. Null when not needed. */
    private final Map<String, String> errors;

    public ApiException(ErrorCode code, String message) {
        this(code, message, null);
    }

    public ApiException(ErrorCode code, String message, Map<String, String> errors) {
        super(message);
        this.code = code;
        this.errors = errors;
    }
}
