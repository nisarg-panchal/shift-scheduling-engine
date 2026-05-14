package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.rules.Violation;

import java.util.List;
import java.util.Objects;

/**
 * Thrown by {@link AssignmentService} when a proposed assignment would
 * introduce one or more ERROR-severity rule violations. Mapped to HTTP 400.
 */
public class RuleViolationException extends RuntimeException {

    private final List<Violation> violations;

    public RuleViolationException(List<Violation> violations) {
        super("Assignment violates business rules: " + Objects.requireNonNull(violations));
        this.violations = List.copyOf(violations);
    }

    public List<Violation> violations() {
        return violations;
    }
}
