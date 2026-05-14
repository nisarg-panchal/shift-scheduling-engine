package com.flightcentre.scheduling.web;

import com.flightcentre.scheduling.service.ShiftService;
import com.flightcentre.scheduling.web.dto.ShiftDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/shifts")
public class ShiftController {

    private final ShiftService shifts;

    public ShiftController(ShiftService shifts) {
        this.shifts = shifts;
    }

    @PostMapping
    public ResponseEntity<ShiftDtos.Response> create(@Valid @RequestBody ShiftDtos.CreateRequest request) {
        var created = shifts.create(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED).body(ShiftDtos.Response.from(created));
    }

    @GetMapping("/{id}")
    public ShiftDtos.Response get(@PathVariable String id) {
        return ShiftDtos.Response.from(shifts.get(id));
    }

    @GetMapping
    public List<ShiftDtos.Response> listByScheduleId(@RequestParam("scheduleId") String scheduleId) {
        return shifts.listByScheduleId(scheduleId).stream()
                .map(ShiftDtos.Response::from)
                .toList();
    }
}
