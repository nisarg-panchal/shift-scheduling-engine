package com.flightcentre.scheduling.integration;

import com.flightcentre.scheduling.domain.*;
import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import com.flightcentre.scheduling.rules.RuleEngine;
import com.flightcentre.scheduling.service.AssignmentService;
import com.flightcentre.scheduling.service.RuleViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Service layer integration tests.
 * Tests AssignmentService interactions with repositories and rule engine.
 */
@SpringBootTest
class AssignmentServiceIntegrationTest {

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private RuleEngine ruleEngine;

    private Schedule testSchedule;
    private Employee testEmployee;
    private Shift testShift;

    @BeforeEach
    void setUp() {
        // Clear previous state to avoid test order dependencies
        assignmentRepository.findAll().forEach(a ->
            assignmentRepository.delete(a.scheduleId(), a.shiftId(), a.employeeId())
        );

        // Create test entities
        testSchedule = new Schedule("test-sch", "Test", LocalDate.of(2026, 5, 14), LocalDate.of(2026, 5, 20));
        scheduleRepository.seed(testSchedule);

        testEmployee = new Employee(
                "test-emp",
                "Test Employee",
                "test@example.com",
                ContractType.FULL_TIME,
                40,
                Set.of("SKILL_A", "SKILL_B"),
                java.util.List.of(
                        new com.flightcentre.scheduling.domain.AvailabilityWindow(
                                DayOfWeek.THURSDAY, LocalTime.of(6, 0), LocalTime.of(22, 0)
                        )
                )
        );
        employeeRepository.seed(testEmployee);

        testShift = new Shift(
                "test-shf",
                testSchedule.id(),
                LocalDateTime.of(2026, 5, 14, 9, 0),
                LocalDateTime.of(2026, 5, 14, 17, 0),
                "Test Location",
                1,
                Set.of("SKILL_A")
        );
        shiftRepository.seed(testShift);
    }

    @Test
    @DisplayName("Assignment succeeds with all rules satisfied")
    void assignmentSucceeds() {
        Assignment result = assignmentService.assign(testSchedule.id(), testShift.id(), testEmployee.id());

        assertThat(result).isNotNull();
        assertThat(result.employeeId()).isEqualTo(testEmployee.id());
        assertThat(result.shiftId()).isEqualTo(testShift.id());
    }

    @Test
    @DisplayName("Assignment is idempotent - reassigning same pair returns existing")
    void assignmentIsIdempotent() {
        Assignment first = assignmentService.assign(testSchedule.id(), testShift.id(), testEmployee.id());
        Assignment second = assignmentService.assign(testSchedule.id(), testShift.id(), testEmployee.id());

        assertThat(first).isEqualTo(second);
    }

    @Test
    @DisplayName("Assignment fails when shift doesn't belong to schedule")
    void assignmentFailsWhenShiftNotInSchedule() {
        // Create shift in different schedule
        Schedule otherSchedule = new Schedule("other-sch", "Other", LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7));
        scheduleRepository.seed(otherSchedule);

        Shift otherShift = new Shift(
                "other-shf",
                otherSchedule.id(),
                LocalDateTime.of(2026, 6, 1, 9, 0),
                LocalDateTime.of(2026, 6, 1, 17, 0),
                "Other Location",
                1,
                Set.of()
        );
        shiftRepository.seed(otherShift);

        assertThatThrownBy(() -> assignmentService.assign(testSchedule.id(), otherShift.id(), testEmployee.id()))
                .isInstanceOf(com.flightcentre.scheduling.service.NotFoundException.class);
    }

    @Test
    @DisplayName("Assignment fails when employee has missing required skills")
    void assignmentFailsWithMissingSkills() {
        Shift skillRequiringShift = new Shift(
                "skill-shf",
                testSchedule.id(),
                LocalDateTime.of(2026, 5, 14, 9, 0),
                LocalDateTime.of(2026, 5, 14, 17, 0),
                "Location",
                1,
                Set.of("SKILL_X", "SKILL_Y") // Employee doesn't have these
        );
        shiftRepository.seed(skillRequiringShift);

        assertThatThrownBy(() -> assignmentService.assign(testSchedule.id(), skillRequiringShift.id(), testEmployee.id()))
                .isInstanceOf(RuleViolationException.class)
                .hasMessageContaining("SKILL_MISMATCH");
    }

    @Test
    @DisplayName("Remove assignment works correctly")
    void removeAssignment() {
        // First assign
        assignmentService.assign(testSchedule.id(), testShift.id(), testEmployee.id());

        // Then remove
        boolean removed = assignmentService.remove(testSchedule.id(), testShift.id(), testEmployee.id());

        assertThat(removed).isTrue();
        assertThat(assignmentRepository.findByShiftId(testShift.id())).isEmpty();
    }

    @Test
    @DisplayName("Remove non-existent assignment returns false")
    void removeNonExistentAssignment() {
        boolean removed = assignmentService.remove(testSchedule.id(), testShift.id(), testEmployee.id());

        assertThat(removed).isFalse();
    }

    @Test
    @DisplayName("Calculate blocking violations correctly")
    void calculateBlockingViolations() {
        // Assign employee first
        assignmentService.assign(testSchedule.id(), testShift.id(), testEmployee.id());

        // Create overlapping shift
        Shift overlappingShift = new Shift(
                "overlap-shf",
                testSchedule.id(),
                LocalDateTime.of(2026, 5, 14, 16, 0), // 16:00-20:00 (overlaps with 9:00-17:00)
                LocalDateTime.of(2026, 5, 14, 20, 0),
                "Location",
                1,
                Set.of("SKILL_A")
        );
        shiftRepository.seed(overlappingShift);

        // Try to propose overlapping assignment
        Assignment proposed = new Assignment(testSchedule.id(), overlappingShift.id(), testEmployee.id());
        var violations = assignmentService.computeBlockingViolations(testSchedule, proposed);

        assertThat(violations).isNotEmpty();
        assertThat(violations.get(0).rule()).isEqualTo("OVERLAP");
    }
}
