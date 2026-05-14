package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Severity;

import java.util.List;
import java.util.Objects;

/**
 * A single rule violation. The {@code affectedEmployeeId} is omitted for
 * coverage rules that don't pertain to a specific employee (e.g. UNDERSTAFFED).
 */
public record Violation(String rule,
                        Severity severity,
                        String message,
                        String affectedEmployeeId,
                        List<String> affectedShiftIds) {

    public Violation {
        Objects.requireNonNull(rule);
        Objects.requireNonNull(severity);
        Objects.requireNonNull(message);
        affectedShiftIds = affectedShiftIds == null ? List.of() : List.copyOf(affectedShiftIds);
    }

    public static Violation error(String rule, String message, String employeeId, List<String> shiftIds) {
        return new Violation(rule, Severity.ERROR, message, employeeId, shiftIds);
    }

    public static Violation warning(String rule, String message, List<String> shiftIds) {
        return new Violation(rule, Severity.WARNING, message, null, shiftIds);
    }
}
