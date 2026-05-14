package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * RULE-04 — Skill match. The assigned employee must possess every skill the
 * shift requires. A shift with no required skills is open to anyone.
 */
@Component
public class SkillMatchRule implements Rule {

    public static final String CODE = "SKILL_MISMATCH";

    @Override public String code() { return CODE; }
    @Override public Severity severity() { return Severity.ERROR; }

    @Override
    public List<Violation> evaluate(EvaluationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        for (Assignment a : ctx.scheduleAssignments()) {
            Shift shift = ctx.shift(a.shiftId()).orElse(null);
            Employee employee = ctx.employee(a.employeeId()).orElse(null);
            if (shift == null || employee == null) continue;
            if (shift.requiredSkills().isEmpty()) continue;
            if (!employee.skills().containsAll(shift.requiredSkills())) {
                Set<String> missing = new HashSet<>(shift.requiredSkills());
                missing.removeAll(employee.skills());
                violations.add(Violation.error(
                        CODE,
                        "%s is missing required skills %s for shift %s"
                                .formatted(employee.name(), missing, shift.id()),
                        employee.id(),
                        List.of(shift.id())));
            }
        }
        return violations;
    }
}
