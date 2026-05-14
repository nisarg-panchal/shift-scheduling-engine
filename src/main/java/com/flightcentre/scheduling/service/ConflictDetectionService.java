package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Schedule;
import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ScheduleRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import com.flightcentre.scheduling.rules.EvaluationContext;
import com.flightcentre.scheduling.rules.RuleEngine;
import com.flightcentre.scheduling.rules.Violation;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ConflictDetectionService {

    private final ScheduleRepository schedules;
    private final EmployeeRepository employees;
    private final ShiftRepository shifts;
    private final AssignmentRepository assignments;
    private final RuleEngine ruleEngine;

    public ConflictDetectionService(ScheduleRepository schedules,
                                    EmployeeRepository employees,
                                    ShiftRepository shifts,
                                    AssignmentRepository assignments,
                                    RuleEngine ruleEngine) {
        this.schedules = schedules;
        this.employees = employees;
        this.shifts = shifts;
        this.assignments = assignments;
        this.ruleEngine = ruleEngine;
    }

    public record ConflictReport(String scheduleId,
                                 Instant evaluatedAt,
                                 int totalViolations,
                                 List<Violation> violations) {}

    public ConflictReport detect(String scheduleId) {
        Schedule schedule = schedules.findById(scheduleId)
                .orElseThrow(() -> NotFoundException.of("Schedule", scheduleId));
        var ctx = new EvaluationContext(
                schedule, employees.findAll(), shifts.findAll(), assignments.findAll());
        List<Violation> violations = ruleEngine.evaluate(ctx);
        return new ConflictReport(
                schedule.id(),
                Instant.now(),
                violations.size(),
                violations);
    }
}
