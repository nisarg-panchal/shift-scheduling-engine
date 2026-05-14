package com.flightcentre.scheduling.rules;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Composes every {@link Rule} discovered by Spring and evaluates them against
 * a snapshot. Rules are evaluated in stable order (errors first, then warnings,
 * then by code name) so violation lists are deterministic across runs.
 */
@Component
public class RuleEngine {

    private final List<Rule> rules;

    public RuleEngine(List<Rule> rules) {
        this.rules = rules.stream()
                .sorted(Comparator.<Rule, Integer>comparing(r -> r.severity().ordinal())
                        .thenComparing(Rule::code))
                .toList();
    }

    public List<Violation> evaluate(EvaluationContext ctx) {
        return rules.stream()
                .flatMap(r -> r.evaluate(ctx).stream())
                .toList();
    }

    /** Exposed for diagnostics / tests. */
    public List<Rule> rules() {
        return rules;
    }
}
