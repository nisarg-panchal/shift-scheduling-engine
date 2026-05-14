package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * RULE-05 — Minimum headcount. Reported as WARNING (the spec classifies
 * coverage gaps as warnings rather than blocking errors).
 */
@Component
public class MinimumHeadcountRule implements Rule {

    public static final String CODE = "UNDERSTAFFED";

    @Override public String code() { return CODE; }
    @Override public Severity severity() { return Severity.WARNING; }

    @Override
    public List<Violation> evaluate(EvaluationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        for (Shift shift : ctx.scheduleShifts()) {
            long count = ctx.scheduleAssignments().stream()
                    .filter(a -> a.shiftId().equals(shift.id()))
                    .count();
            if (count < shift.requiredHeadcount()) {
                violations.add(Violation.warning(
                        CODE,
                        "Shift %s requires %d employees but only %d %s assigned"
                                .formatted(shift.id(),
                                        shift.requiredHeadcount(),
                                        count,
                                        count == 1 ? "is" : "are"),
                        List.of(shift.id())));
            }
        }
        return violations;
    }
}
