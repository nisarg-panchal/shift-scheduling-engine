package com.flightcentre.scheduling.web.dto;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error payload returned by {@link com.flightcentre.scheduling.web.GlobalExceptionHandler}.
 * Never exposes stack traces. {@code violations} is populated for 400 responses
 * caused by rule rejection on POST {@code /schedules/{id}/assign}; otherwise null.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<ConflictDtos.ViolationDto> violations) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message, null);
    }

    public static ErrorResponse of(int status, String error, String message,
                                   List<ConflictDtos.ViolationDto> violations) {
        return new ErrorResponse(Instant.now(), status, error, message, violations);
    }
}
