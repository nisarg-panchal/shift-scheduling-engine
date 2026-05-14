package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Schedule;
import com.flightcentre.scheduling.domain.Shift;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Immutable snapshot of the data needed to evaluate the rule engine against a
 * specific schedule.
 *
 * <p>Holds two scopes:
 * <ul>
 *   <li><b>Schedule-scoped:</b> shifts and assignments belonging to {@link #schedule()}.
 *       Used by rules that report violations within a single schedule (overlap,
 *       skill, headcount, availability).</li>
 *   <li><b>Global:</b> all known shifts and assignments. Used by rules that need
 *       cross-schedule visibility (rest, weekly hours).</li>
 * </ul>
 *
 * <p>Indexes are computed eagerly in the canonical constructor so rules don't
 * pay the cost on every lookup.
 */
public final class EvaluationContext {

    private final Schedule schedule;
    private final List<Shift> scheduleShifts;
    private final List<Assignment> scheduleAssignments;
    private final Map<String, Employee> employeesById;
    private final Map<String, Shift> allShiftsById;
    private final Map<String, List<Assignment>> globalAssignmentsByEmployee;

    public EvaluationContext(Schedule schedule,
                             Collection<Employee> employees,
                             Collection<Shift> allShifts,
                             Collection<Assignment> allAssignments) {
        this.schedule = Objects.requireNonNull(schedule);
        this.employeesById = employees.stream()
                .collect(Collectors.toUnmodifiableMap(Employee::id, e -> e));
        this.allShiftsById = allShifts.stream()
                .collect(Collectors.toUnmodifiableMap(Shift::id, s -> s));
        this.scheduleShifts = allShifts.stream()
                .filter(s -> s.scheduleId().equals(schedule.id()))
                .toList();
        this.scheduleAssignments = allAssignments.stream()
                .filter(a -> a.scheduleId().equals(schedule.id()))
                .toList();
        Map<String, List<Assignment>> byEmp = new HashMap<>();
        for (Assignment a : allAssignments) {
            byEmp.computeIfAbsent(a.employeeId(), k -> new java.util.ArrayList<>()).add(a);
        }
        this.globalAssignmentsByEmployee = byEmp.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        e -> List.copyOf(e.getValue())));
    }

    public Schedule schedule() { return schedule; }
    public List<Shift> scheduleShifts() { return scheduleShifts; }
    public List<Assignment> scheduleAssignments() { return scheduleAssignments; }

    public Optional<Employee> employee(String id) {
        return Optional.ofNullable(employeesById.get(id));
    }

    public Optional<Shift> shift(String id) {
        return Optional.ofNullable(allShiftsById.get(id));
    }

    public Collection<Employee> employees() {
        return employeesById.values();
    }

    /** All assignments for the employee across every schedule. */
    public List<Assignment> globalAssignmentsForEmployee(String employeeId) {
        return globalAssignmentsByEmployee.getOrDefault(employeeId, List.of());
    }

    /** Schedule-scoped assignments for the employee. */
    public List<Assignment> scheduleAssignmentsForEmployee(String employeeId) {
        return scheduleAssignments.stream()
                .filter(a -> a.employeeId().equals(employeeId))
                .toList();
    }

    /** Returns all shifts the employee is currently assigned to (across all schedules). */
    public List<Shift> globalShiftsForEmployee(String employeeId) {
        return globalAssignmentsForEmployee(employeeId).stream()
                .map(a -> allShiftsById.get(a.shiftId()))
                .filter(Objects::nonNull)
                .toList();
    }
}
