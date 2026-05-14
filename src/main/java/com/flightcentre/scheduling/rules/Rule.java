package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Severity;

import java.util.List;

/**
 * A single, isolated, testable business rule.
 *
 * <p>Each implementation is a Spring bean. The {@link RuleEngine} composes all
 * beans implementing this interface — adding a new rule means dropping in a
 * new class, no wiring changes.
 */
public interface Rule {

    /** Stable code that appears in conflict responses (e.g. "OVERLAP"). */
    String code();

    /** ERROR for hard rules, WARNING for coverage concerns. */
    Severity severity();

    /** Evaluate the rule against the given snapshot. */
    List<Violation> evaluate(EvaluationContext ctx);
}
