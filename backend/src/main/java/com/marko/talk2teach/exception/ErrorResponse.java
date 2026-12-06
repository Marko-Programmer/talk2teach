package com.marko.talk2teach.exception;

import java.time.LocalDateTime;
import java.util.Map;

/** Body of every non-2xx response (docs/05-api-contract.md section 2). */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        ErrorCode code,
        String error,
        String message,
        String path,
        Map<String, String> errors
) {
}
