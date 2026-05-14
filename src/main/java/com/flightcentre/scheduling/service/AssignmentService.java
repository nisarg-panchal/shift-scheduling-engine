package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Schedule;
import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import com.flightcentre.scheduling.rules.EvaluationContext;
import com.flightcentre.scheduling.rules.RuleEngine;
import com.flightcentre.scheduling.rules.Violation;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates and persists manual assignments.
 *
 * <p>Validation strategy: compute the rule engine's verdict twice — once
 * against the current state and once with the proposed assignment added.
 * The set of <i>new</i> ERROR violations attributable to the proposal blocks
 * the call with a {@link RuleViolationException}. WARNING violations
 * (UNDERSTAFFED is the only one) never block — they are coverage signals,
 * not hard rules.
 *
 * <p>Why this approach: it lets each rule remain a single, isolated
 * "evaluate over the world" function without per-assignment fast paths. New
 * rules drop in automatically and gain assignment-time enforcement for free.
 */
@Service
public class AssignmentService {

    private final EmployeeRepository employees;
    private final ShiftRepository shifts;
    private final ScheduleRepository schedules;
    private final AssignmentRepository assignments;
    private final RuleEngine ruleEngine;

    public AssignmentService(EmployeeRepository employees,
                             ShiftRepository shifts,
                             ScheduleRepository schedules,
                             AssignmentRepository assignments,
                             RuleEngine ruleEngine) {
        this.employees = employees;
        this.shifts = shifts;
        this.schedules = schedules;
        this.assignments = assignments;
        this.ruleEngine = ruleEngine;
    }

    /**
     * Assigns the employee to the shift. Throws:
     * <ul>
     *   <li>{@link NotFoundException} when any of the referenced entities are unknown
     *       (including a shift that does not belong to the given schedule)</li>
     *   <li>{@link RuleViolationException} when the assignment would introduce
     *       new ERROR-severity violations</li>
     * </ul>
     * Idempotent: re-assigning an existing (schedule, shift, employee) triple
     * is a no-op and returns the existing assignment.
     */
    public Assignment assign(String scheduleId, String shiftId, String employeeId) {
        Schedule schedule = schedules.findById(scheduleId)
                .orElseThrow(() -> NotFoundException.of("Schedule", scheduleId));
        var shift = shifts.findById(shiftId)
                .orElseThrow(() -> NotFoundException.of("Shift", shiftId));
        if (!shift.scheduleId().equals(scheduleId)) {
            throw new NotFoundException(
                    "Shift '%s' does not belong to schedule '%s'".formatted(shiftId, scheduleId));
        }
        if (!employees.existsById(employeeId)) {
            throw NotFoundException.of("Employee", employeeId);
        }
        Assignment proposed = new Assignment(scheduleId, shiftId, employeeId);
        if (assignments.exists(proposed)) {
            return proposed; // idempotent
        }

        List<Violation> blocking = computeBlockingViolations(schedule, proposed);
        if (!blocking.isEmpty()) {
            throw new RuleViolationException(blocking);
        }
        return assignments.save(proposed);
    }

    /** Removes an assignment. Returns true if something was removed. */
    public boolean remove(String scheduleId, String shiftId, String employeeId) {
        if (!schedules.existsById(scheduleId)) {
            throw NotFoundException.of("Schedule", scheduleId);
        }
        return assignments.delete(scheduleId, shiftId, employeeId);
    }

    /**
     * Returns the ERROR violations attributable to the proposed assignment
     * (i.e. those that did not exist before adding it).
     */
    public List<Violation> computeBlockingViolations(Schedule schedule, Assignment proposed) {
        List<Violation> before = ruleEngine.evaluate(new EvaluationContext(
                schedule, employees.findAll(), shifts.findAll(), assignments.findAll()));

        List<Assignment> withProposed = new ArrayList<>(assignments.findAll());
        withProposed.add(proposed);
        List<Violation> after = ruleEngine.evaluate(new EvaluationContext(
                schedule, employees.findAll(), shifts.findAll(), withProposed));

        return after.stream()
                .filter(v -> v.severity() == Severity.ERROR)
                .filter(v -> isAttributableTo(v, proposed))
                .filter(v -> !alreadyPresent(v, before))
                .toList();
    }

    private static boolean isAttributableTo(Violation v, Assignment proposed) {
        boolean employeeMatch = proposed.employeeId().equals(v.affectedEmployeeId());
        boolean shiftMatch = v.affectedShiftIds().contains(proposed.shiftId());
        return employeeMatch || shiftMatch;
    }

    private static boolean alreadyPresent(Violation candidate, List<Violation> before) {
        return before.stream().anyMatch(b ->
                b.rule().equals(candidate.rule())
                        && java.util.Objects.equals(b.affectedEmployeeId(), candidate.affectedEmployeeId())
                        && b.affectedShiftIds().equals(candidate.affectedShiftIds()));
    }
}
