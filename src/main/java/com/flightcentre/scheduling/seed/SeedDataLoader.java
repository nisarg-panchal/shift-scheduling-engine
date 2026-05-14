package com.flightcentre.scheduling.seed;

import com.flightcentre.scheduling.domain.*;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Populates the seed data described in {@code TECH_TEST.md} on startup so the
 * API is immediately testable without manual setup.
 *
 * <p>Availability assumptions (not specified by the spec — see SOLUTION.md):
 * <ul>
 *   <li>emp-01..emp-04: Mon-Fri 06:00-22:00 (typical daytime workforce)</li>
 *   <li>emp-05 (Eva, the most flexible part-timer with two skills): Mon-Sun
 *       full-day availability so the overnight shift shf-05 has at least one
 *       eligible candidate.</li>
 * </ul>
 *
 * <p>The schedule {@code sch-001} covers the week of Monday 2026-03-30.
 */
@Configuration
public class SeedDataLoader {

    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);

    private static final LocalDate MONDAY = LocalDate.of(2026, 3, 30);
    private static final String SCHEDULE_ID = "sch-001";

    @Bean
    ApplicationRunner seedRunner(EmployeeRepository employees,
                                 ScheduleRepository schedules,
                                 ShiftRepository shifts) {
        return args -> {
            seedEmployees(employees);
            seedSchedule(schedules);
            seedShifts(shifts);
            log.info("Seed data loaded: {} employees, {} schedule, {} shifts",
                    employees.findAll().size(),
                    schedules.findAll().size(),
                    shifts.findAll().size());
        };
    }

    private void seedEmployees(EmployeeRepository employees) {
        employees.seed(employee("emp-01", "Alice Johnson", "alice.johnson@example.com",
                ContractType.FULL_TIME, 40,
                Set.of("SUPERVISOR", "FIRST_AID"),
                weekdays(LocalTime.of(6, 0), LocalTime.of(22, 0))));

        employees.seed(employee("emp-02", "Bob Smith", "bob.smith@example.com",
                ContractType.FULL_TIME, 40,
                Set.of("FORKLIFT_CERTIFIED"),
                weekdays(LocalTime.of(6, 0), LocalTime.of(22, 0))));

        employees.seed(employee("emp-03", "Carol White", "carol.white@example.com",
                ContractType.PART_TIME, 20,
                Set.of("FIRST_AID"),
                weekdays(LocalTime.of(6, 0), LocalTime.of(22, 0))));

        employees.seed(employee("emp-04", "David Brown", "david.brown@example.com",
                ContractType.FULL_TIME, 40,
                Set.of("FORKLIFT_CERTIFIED", "SUPERVISOR"),
                weekdays(LocalTime.of(6, 0), LocalTime.of(22, 0))));

        employees.seed(employee("emp-05", "Eva Martinez", "eva.martinez@example.com",
                ContractType.PART_TIME, 20,
                Set.of("FIRST_AID", "FORKLIFT_CERTIFIED"),
                allDays(LocalTime.of(0, 0), LocalTime.MAX)));
    }

    private Employee employee(String id, String name, String email,
                              ContractType contract, int maxWeeklyHours,
                              Set<String> skills,
                              List<AvailabilityWindow> windows) {
        return new Employee(id, name, email, contract, maxWeeklyHours, skills, windows);
    }

    private void seedSchedule(ScheduleRepository schedules) {
        schedules.seed(new Schedule(
                SCHEDULE_ID,
                "Week of 2026-03-30",
                MONDAY,
                MONDAY.plusDays(6)));
    }

    private void seedShifts(ShiftRepository shifts) {
        shifts.seed(shift("shf-01", at(MONDAY, 6, 0), at(MONDAY, 14, 0),
                "Warehouse A", 2, Set.of("FORKLIFT_CERTIFIED")));
        shifts.seed(shift("shf-02", at(MONDAY, 14, 0), at(MONDAY, 22, 0),
                "Warehouse A", 2, Set.of("FORKLIFT_CERTIFIED")));
        shifts.seed(shift("shf-03", at(MONDAY, 8, 0), at(MONDAY, 16, 0),
                "Office", 1, Set.of("SUPERVISOR")));
        shifts.seed(shift("shf-04", at(MONDAY.plusDays(1), 6, 0), at(MONDAY.plusDays(1), 14, 0),
                "Warehouse A", 1, Set.of("FORKLIFT_CERTIFIED")));
        shifts.seed(shift("shf-05", at(MONDAY.plusDays(1), 22, 0), at(MONDAY.plusDays(2), 6, 0),
                "Warehouse B", 2, Set.of("FIRST_AID")));
    }

    private Shift shift(String id, LocalDateTime start, LocalDateTime end,
                        String location, int headcount, Set<String> skills) {
        return new Shift(id, SCHEDULE_ID, start, end, location, headcount, skills);
    }

    private static LocalDateTime at(LocalDate date, int hour, int minute) {
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }

    private static List<AvailabilityWindow> weekdays(LocalTime start, LocalTime end) {
        List<AvailabilityWindow> windows = new ArrayList<>();
        for (DayOfWeek d : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            windows.add(new AvailabilityWindow(d, start, end));
        }
        return windows;
    }

    private static List<AvailabilityWindow> allDays(LocalTime start, LocalTime end) {
        List<AvailabilityWindow> windows = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            windows.add(new AvailabilityWindow(d, start, end));
        }
        return windows;
    }
}
