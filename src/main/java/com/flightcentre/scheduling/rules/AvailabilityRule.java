package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.*;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * RULE-06 — Availability matching. The shift must fall entirely within the
 * employee's availability windows.
 *
 * <p>Shifts that cross midnight are split into per-day segments and each
 * segment must be covered by an availability window for the corresponding
 * day-of-week.
 */
@Component
public class AvailabilityRule implements Rule {

    public static final String CODE = "AVAILABILITY_VIOLATION";

    @Override public String code() { return CODE; }
    @Override public Severity severity() { return Severity.ERROR; }

    @Override
    public List<Violation> evaluate(EvaluationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        for (Assignment a : ctx.scheduleAssignments()) {
            Shift shift = ctx.shift(a.shiftId()).orElse(null);
            Employee employee = ctx.employee(a.employeeId()).orElse(null);
            if (shift == null || employee == null) continue;
            if (!covers(employee, shift)) {
                violations.add(Violation.error(
                        CODE,
                        "%s is not available for shift %s (%s to %s)"
                                .formatted(employee.name(), shift.id(),
                                        shift.startDatetime(), shift.endDatetime()),
                        employee.id(),
                        List.of(shift.id())));
            }
        }
        return violations;
    }

    /** True when every per-day segment of the shift is covered by some window. */
    public static boolean covers(Employee employee, Shift shift) {
        List<DaySegment> segments = splitByDay(shift.startDatetime(), shift.endDatetime());
        for (DaySegment seg : segments) {
            boolean covered = false;
            for (AvailabilityWindow w : employee.availabilityWindows()) {
                if (w.covers(seg.start(), seg.end())) {
                    covered = true;
                    break;
                }
            }
            if (!covered) return false;
        }
        return true;
    }

    /** Splits [start, end) into one segment per calendar day. */
    static List<DaySegment> splitByDay(LocalDateTime start, LocalDateTime end) {
        List<DaySegment> segments = new ArrayList<>();
        LocalDateTime cursor = start;
        while (cursor.toLocalDate().isBefore(end.toLocalDate())) {
            LocalDateTime nextMidnight = cursor.toLocalDate().plusDays(1).atStartOfDay();
            segments.add(new DaySegment(cursor, nextMidnight));
            cursor = nextMidnight;
        }
        if (cursor.isBefore(end)) {
            segments.add(new DaySegment(cursor, end));
        }
        return segments;
    }

    public record DaySegment(LocalDateTime start, LocalDateTime end) {}
}
