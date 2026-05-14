package com.flightcentre.scheduling.service;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.EmployeeRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class EmployeeService {

    private final EmployeeRepository employees;
    private final AssignmentRepository assignments;
    private final ShiftRepository shifts;

    public EmployeeService(EmployeeRepository employees,
                           AssignmentRepository assignments,
                           ShiftRepository shifts) {
        this.employees = employees;
        this.assignments = assignments;
        this.shifts = shifts;
    }

    public Employee create(Employee draft) {
        String id = draft.id() != null && !draft.id().isBlank()
                ? draft.id()
                : employees.nextId();
        Employee toSave = new Employee(
                id,
                draft.name(),
                draft.email(),
                draft.contractType(),
                draft.maxWeeklyHours(),
                draft.skills(),
                draft.availabilityWindows());
        return employees.save(toSave);
    }

    public Employee get(String id) {
        return employees.findById(id)
                .orElseThrow(() -> NotFoundException.of("Employee", id));
    }

    /**
     * Returns the shifts an employee is assigned to, filtered to the given ISO
     * week (e.g. "2026-W14") if provided. Sorted by start time.
     */
    public List<Shift> employeeShifts(String employeeId, String weekFilter) {
        Employee employee = get(employeeId);
        WeekParser.WeekRange range = weekFilter == null ? null : WeekParser.parse(weekFilter);
        return assignments.findByEmployeeId(employee.id()).stream()
                .map(Assignment::shiftId)
                .map(id -> shifts.findById(id).orElse(null))
                .filter(Objects::nonNull)
                .filter(s -> range == null || range.contains(s.startDatetime().toLocalDate()))
                .sorted(Comparator.comparing(Shift::startDatetime))
                .toList();
    }
}
