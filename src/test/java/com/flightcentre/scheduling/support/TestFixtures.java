package com.flightcentre.scheduling.support;

import com.flightcentre.scheduling.domain.*;
import com.flightcentre.scheduling.rules.EvaluationContext;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Lightweight fluent helpers for building domain objects inside unit tests.
 * Keeps the rule tests focused on behaviour, not boilerplate.
 */
public final class TestFixtures {

    public static final String SCHEDULE_ID = "sch-test";
    public static final LocalDate MONDAY = LocalDate.of(2026, 3, 30);

    private TestFixtures() {}

    public static Schedule schedule() {
        return new Schedule(SCHEDULE_ID, "Test schedule", MONDAY, MONDAY.plusDays(6));
    }

    public static Schedule schedule(String id) {
        return new Schedule(id, "Test schedule " + id, MONDAY, MONDAY.plusDays(6));
    }

    public static Employee employee(String id, String name, int maxWeeklyHours,
                                    Set<String> skills,
                                    List<AvailabilityWindow> availability) {
        return new Employee(
                id, name, name.toLowerCase().replace(' ', '.') + "@example.com",
                ContractType.FULL_TIME, maxWeeklyHours, skills, availability);
    }

    public static Employee anyEmployee(String id) {
        return employee(id, id, 40, Set.of(), weekdayWindows(LocalTime.of(0, 0), LocalTime.MAX));
    }

    public static Shift shift(String id, LocalDateTime start, LocalDateTime end) {
        return shift(id, SCHEDULE_ID, start, end, 1, Set.of());
    }

    public static Shift shift(String id, String scheduleId,
                              LocalDateTime start, LocalDateTime end,
                              int headcount, Set<String> requiredSkills) {
        return new Shift(id, scheduleId, start, end, "Test location", headcount, requiredSkills);
    }

    public static Assignment assign(String shiftId, String employeeId) {
        return new Assignment(SCHEDULE_ID, shiftId, employeeId);
    }

    public static LocalDateTime monAt(int hour, int minute) {
        return LocalDateTime.of(MONDAY, LocalTime.of(hour, minute));
    }

    public static LocalDateTime at(int dayOffset, int hour, int minute) {
        return LocalDateTime.of(MONDAY.plusDays(dayOffset), LocalTime.of(hour, minute));
    }

    public static List<AvailabilityWindow> weekdayWindows(LocalTime start, LocalTime end) {
        List<AvailabilityWindow> windows = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            windows.add(new AvailabilityWindow(d, start, end));
        }
        return windows;
    }

    public static List<AvailabilityWindow> windows(AvailabilityWindow... ws) {
        return Arrays.asList(ws);
    }

    public static EvaluationContext context(Collection<Employee> employees,
                                            Collection<Shift> shifts,
                                            Collection<Assignment> assignments) {
        return new EvaluationContext(schedule(), employees, shifts, assignments);
    }

    public static EvaluationContext context(Schedule schedule,
                                            Collection<Employee> employees,
                                            Collection<Shift> shifts,
                                            Collection<Assignment> assignments) {
        return new EvaluationContext(schedule, employees, shifts, assignments);
    }
}
