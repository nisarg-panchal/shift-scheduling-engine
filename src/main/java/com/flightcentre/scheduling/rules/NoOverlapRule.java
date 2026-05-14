package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RULE-01 — An employee cannot be assigned to two shifts whose times overlap.
 *
 * <p>Operates within the schedule under evaluation. Touching shifts
 * (e.g. 14:00 end / 14:00 start) do not overlap (see {@link Shift#overlapsWith}).
 */
@Component
public class NoOverlapRule implements Rule {

    public static final String CODE = "OVERLAP";

    @Override public String code() { return CODE; }
    @Override public Severity severity() { return Severity.ERROR; }

    @Override
    public List<Violation> evaluate(EvaluationContext ctx) {
        Map<String, List<Assignment>> byEmployee = ctx.scheduleAssignments().stream()
                .collect(Collectors.groupingBy(Assignment::employeeId));

        List<Violation> violations = new ArrayList<>();
        for (Map.Entry<String, List<Assignment>> entry : byEmployee.entrySet()) {
            String employeeId = entry.getKey();
            List<Shift> shifts = entry.getValue().stream()
                    .map(a -> ctx.shift(a.shiftId()).orElse(null))
                    .filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparing(Shift::startDatetime))
                    .toList();
            for (int i = 0; i < shifts.size(); i++) {
                for (int j = i + 1; j < shifts.size(); j++) {
                    Shift a = shifts.get(i);
                    Shift b = shifts.get(j);
                    // Optimisation: once b.start >= a.end no further overlap possible.
                    if (!b.startDatetime().isBefore(a.endDatetime())) break;
                    if (a.overlapsWith(b)) {
                        String name = ctx.employee(employeeId).map(Employee::name).orElse(employeeId);
                        violations.add(Violation.error(
                                CODE,
                                "%s is assigned to overlapping shifts %s and %s".formatted(name, a.id(), b.id()),
                                employeeId,
                                List.of(a.id(), b.id())));
                    }
                }
            }
        }
        return violations;
    }
}
