package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * RULE-02 — Minimum 11h rest between consecutive shifts for the same employee.
 *
 * <p>Looks at the employee's GLOBAL shift list (across schedules) sorted by
 * start time; for each adjacent pair where the gap (next.start - prev.end) is
 * strictly less than 11 hours, emits a violation. Pairs that overlap are
 * skipped here (NoOverlapRule already covers them).
 *
 * <p>A violation is only reported when at least one of the two adjacent shifts
 * belongs to the schedule being evaluated.
 */
@Component
public class MinimumRestRule implements Rule {

    public static final String CODE = "REST_VIOLATION";
    public static final Duration MIN_REST = Duration.ofHours(11);

    @Override public String code() { return CODE; }
    @Override public Severity severity() { return Severity.ERROR; }

    @Override
    public List<Violation> evaluate(EvaluationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        String scheduleId = ctx.schedule().id();

        for (Employee employee : ctx.employees()) {
            List<Shift> shifts = ctx.globalShiftsForEmployee(employee.id()).stream()
                    .sorted(Comparator.comparing(Shift::startDatetime))
                    .toList();
            for (int i = 1; i < shifts.size(); i++) {
                Shift prev = shifts.get(i - 1);
                Shift next = shifts.get(i);
                if (prev.overlapsWith(next)) continue; // overlap rule handles this
                Duration gap = Duration.between(prev.endDatetime(), next.startDatetime());
                if (gap.compareTo(MIN_REST) < 0) {
                    boolean inScope = prev.scheduleId().equals(scheduleId)
                            || next.scheduleId().equals(scheduleId);
                    if (!inScope) continue;
                    long hours = gap.toMinutes() / 60;
                    long minutes = gap.toMinutes() % 60;
                    String msg = "%s has only %dh %02dm rest before shift %s (minimum 11h)"
                            .formatted(employee.name(), hours, minutes, next.id());
                    violations.add(Violation.error(CODE, msg, employee.id(),
                            List.of(prev.id(), next.id())));
                }
            }
            Objects.requireNonNull(employee);
        }
        return violations;
    }
}
