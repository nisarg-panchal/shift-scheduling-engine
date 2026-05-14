package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Schedule;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Greedy auto-assignment.
 *
 * <p>Algorithm:
 * <ol>
 *   <li>List all shifts in the schedule that are below their required headcount.</li>
 *   <li>Sort them by (1) most-understaffed first (largest gap), then (2) earliest
 *       start time — a deterministic tie-break.</li>
 *   <li>For each open slot of the most-urgent shift, iterate employees in
 *       deterministic order (lowest current weekly load → fewer skills → ID)
 *       and attempt to assign. The first employee that the {@link AssignmentService}
 *       accepts gets the slot.</li>
 * </ol>
 *
 * <p>Why greedy: it is deterministic, easy to reason about, easy to test, and
 * matches the spec's expectation ("It should prioritize filling shifts that
 * are currently understaffed"). Trade-offs (e.g. inability to backtrack out
 * of a locally-optimal assignment that prevents a later shift from being
 * filled) are documented in SOLUTION.md.
 */
@Service
public class AutoAssignService {

    private final ScheduleRepository schedules;
    private final ShiftRepository shifts;
    private final EmployeeRepository employees;
    private final AssignmentRepository assignments;
    private final AssignmentService assignmentService;

    public AutoAssignService(ScheduleRepository schedules,
                             ShiftRepository shifts,
                             EmployeeRepository employees,
                             AssignmentRepository assignments,
                             AssignmentService assignmentService) {
        this.schedules = schedules;
        this.shifts = shifts;
        this.employees = employees;
        this.assignments = assignments;
        this.assignmentService = assignmentService;
    }

    public record AutoAssignResult(int slotsRequested,
                                   int slotsFilled,
                                   List<Assignment> newAssignments) {}

    public AutoAssignResult run(String scheduleId) {
        Schedule schedule = schedules.findById(scheduleId)
                .orElseThrow(() -> NotFoundException.of("Schedule", scheduleId));

        List<Shift> openShifts = new ArrayList<>(shifts.findByScheduleId(schedule.id()));
        // Sort: most-understaffed first, then earliest start time.
        openShifts.sort(Comparator
                .comparingInt((Shift s) -> openSlots(s))
                .reversed()
                .thenComparing(Shift::startDatetime)
                .thenComparing(Shift::id));

        int requested = openShifts.stream().mapToInt(this::openSlots).sum();
        List<Assignment> created = new ArrayList<>();

        for (Shift shift : openShifts) {
            int remaining = openSlots(shift);
            while (remaining > 0) {
                Employee picked = pickCandidate(schedule, shift);
                if (picked == null) break; // no viable employee for this slot
                try {
                    Assignment a = assignmentService.assign(schedule.id(), shift.id(), picked.id());
                    created.add(a);
                    remaining--;
                } catch (RuleViolationException ex) {
                    // Defensive: pickCandidate already filtered, but if the rule
                    // engine still rejects, stop trying this shift to avoid
                    // infinite loops.
                    break;
                }
            }
        }
        return new AutoAssignResult(requested, created.size(), List.copyOf(created));
    }

    private int openSlots(Shift shift) {
        long assigned = assignments.findByShiftId(shift.id()).size();
        return Math.max(0, shift.requiredHeadcount() - (int) assigned);
    }

    /**
     * Returns the best candidate for the given shift that passes the full rule
     * engine, or {@code null} if no viable employee exists.
     *
     * <p>Order of preference (deterministic):
     * <ol>
     *   <li>Lowest current weekly hours (load-balance across employees)</li>
     *   <li>Fewer skills overall (prefer specialists for less-skilled work
     *       — keeps senior staff free for harder shifts)</li>
     *   <li>Employee ID lexicographically (final tie-break)</li>
     * </ol>
     */
    private Employee pickCandidate(Schedule schedule, Shift shift) {
        List<String> alreadyAssigned = assignments.findByShiftId(shift.id()).stream()
                .map(Assignment::employeeId)
                .toList();

        List<Employee> ordered = employees.findAll().stream()
                .filter(e -> !alreadyAssigned.contains(e.id()))
                .filter(e -> e.hasAllSkills(shift.requiredSkills()))
                .sorted(Comparator
                        .comparingDouble((Employee e) -> hoursAssigned(e))
                        .thenComparingInt(e -> e.skills().size())
                        .thenComparing(Employee::id))
                .toList();

        for (Employee candidate : ordered) {
            Assignment proposed = new Assignment(schedule.id(), shift.id(), candidate.id());
            if (assignmentService.computeBlockingViolations(schedule, proposed).isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    private double hoursAssigned(Employee employee) {
        return assignments.findByEmployeeId(employee.id()).stream()
                .map(Assignment::shiftId)
                .map(id -> shifts.findById(id).orElse(null))
                .filter(java.util.Objects::nonNull)
                .mapToDouble(Shift::durationHours)
                .sum();
    }
}
