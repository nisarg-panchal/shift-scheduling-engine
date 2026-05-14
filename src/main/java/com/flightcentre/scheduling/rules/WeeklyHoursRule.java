package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * RULE-03 — Weekly hours limit over any rolling 7-day (168-hour) window.
 *
 * <p>For each employee, the algorithm:
 * <ol>
 *   <li>Gathers all globally-assigned shifts sorted by start time.</li>
 *   <li>For each shift {@code s}, treats {@code [s.start, s.start + 168h)} as
 *       the candidate window and sums the duration of every shift whose
 *       start time falls within that window.</li>
 *   <li>If the sum exceeds {@code employee.maxWeeklyHours}, emits ONE
 *       violation per offending window citing every shift in that window.</li>
 * </ol>
 *
 * <p>Rationale: rolling-window maxima are attained at points where a shift
 * starts (a continuous sweep would yield the same answer at the cost of more
 * code). At assessment scale (≤ 10k shifts) the O(n²) inner scan is trivial.
 *
 * <p>Simplification: a shift is counted in full when its start time lies in
 * the window. This is slightly stricter than computing the overlap, which is
 * acceptable for an enforcement rule (no false negatives) and explicitly
 * called out in SOLUTION.md.
 */
@Component
public class WeeklyHoursRule implements Rule {

    public static final String CODE = "WEEKLY_HOURS_EXCEEDED";
    public static final Duration WINDOW = Duration.ofHours(168);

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
            if (shifts.isEmpty()) continue;

            // Track the most "expensive" window per employee to avoid spamming
            // duplicate violations for overlapping rolling windows.
            int worstCount = -1;
            double worstHours = 0;
            List<String> worstIds = List.of();

            for (Shift anchor : shifts) {
                LocalDateTime windowEnd = anchor.startDatetime().plus(WINDOW);
                double sumHours = 0;
                List<String> idsInWindow = new ArrayList<>();
                boolean touchesScope = false;
                for (Shift candidate : shifts) {
                    if (!candidate.startDatetime().isBefore(anchor.startDatetime())
                            && candidate.startDatetime().isBefore(windowEnd)) {
                        sumHours += candidate.durationHours();
                        idsInWindow.add(candidate.id());
                        if (candidate.scheduleId().equals(scheduleId)) touchesScope = true;
                    }
                }
                if (!touchesScope) continue;
                if (sumHours > employee.maxWeeklyHours() && idsInWindow.size() > worstCount) {
                    worstCount = idsInWindow.size();
                    worstHours = sumHours;
                    worstIds = idsInWindow;
                }
            }
            if (worstCount > 0) {
                String msg = "%s is scheduled for %.1fh in a 7-day window (limit %dh)"
                        .formatted(employee.name(), worstHours, employee.maxWeeklyHours());
                violations.add(Violation.error(CODE, msg, employee.id(), worstIds));
            }
        }
        return violations;
    }
}
