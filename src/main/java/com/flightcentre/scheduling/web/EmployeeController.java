package com.flightcentre.scheduling.web;

import com.flightcentre.scheduling.service.EmployeeService;
import com.flightcentre.scheduling.web.dto.EmployeeDtos;
import com.flightcentre.scheduling.web.dto.ShiftDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employees;

    public EmployeeController(EmployeeService employees) {
        this.employees = employees;
    }

    @PostMapping
    public ResponseEntity<EmployeeDtos.Response> create(@Valid @RequestBody EmployeeDtos.CreateRequest request) {
        var created = employees.create(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(EmployeeDtos.Response.from(created));
    }

    @GetMapping("/{id}")
    public EmployeeDtos.Response get(@PathVariable String id) {
        return EmployeeDtos.Response.from(employees.get(id));
    }

    @GetMapping("/{id}/schedule")
    public List<ShiftDtos.Response> schedule(@PathVariable String id,
                                             @RequestParam(value = "week", required = false) String week) {
        return employees.employeeShifts(id, week).stream()
                .map(ShiftDtos.Response::from)
                .toList();
    }
}
