package com.flightcentre.scheduling.web;

import com.flightcentre.scheduling.repository.AssignmentRepository;
import com.flightcentre.scheduling.repository.ShiftRepository;
import com.flightcentre.scheduling.service.AssignmentService;
import com.flightcentre.scheduling.service.AutoAssignService;
import com.flightcentre.scheduling.service.ConflictDetectionService;
import com.flightcentre.scheduling.service.ScheduleService;
import com.flightcentre.scheduling.web.dto.AutoAssignDtos;
import com.flightcentre.scheduling.web.dto.ConflictDtos;
import com.flightcentre.scheduling.web.dto.ScheduleDtos;
import com.flightcentre.scheduling.web.dto.ShiftDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/schedules")
public class ScheduleController {

    private final ScheduleService schedules;
    private final ShiftRepository shifts;
    private final AssignmentRepository assignments;
    private final AssignmentService assignmentService;
    private final ConflictDetectionService conflicts;
    private final AutoAssignService autoAssign;

    public ScheduleController(ScheduleService schedules,
                              ShiftRepository shifts,
                              AssignmentRepository assignments,
                              AssignmentService assignmentService,
                              ConflictDetectionService conflicts,
                              AutoAssignService autoAssign) {
        this.schedules = schedules;
        this.shifts = shifts;
        this.assignments = assignments;
        this.assignmentService = assignmentService;
        this.conflicts = conflicts;
        this.autoAssign = autoAssign;
    }

    @PostMapping
    public ResponseEntity<ScheduleDtos.SummaryResponse> create(
            @Valid @RequestBody ScheduleDtos.CreateRequest request) {
        var created = schedules.create(request.toDomain(null));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ScheduleDtos.SummaryResponse.from(created));
    }

    @GetMapping("/{id}")
    public ScheduleDtos.FullResponse get(@PathVariable String id) {
        var schedule = schedules.get(id);
        var shiftDtos = shifts.findByScheduleId(id).stream()
                .map(ShiftDtos.Response::from)
                .toList();
        var assignmentDtos = assignments.findByScheduleId(id).stream()
                .map(ScheduleDtos.AssignmentDto::from)
                .toList();
        return ScheduleDtos.FullResponse.of(schedule, shiftDtos, assignmentDtos);
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<ScheduleDtos.AssignmentDto> assign(
            @PathVariable String id,
            @Valid @RequestBody ScheduleDtos.AssignRequest request) {
        var assignment = assignmentService.assign(id, request.shiftId(), request.employeeId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ScheduleDtos.AssignmentDto.from(assignment));
    }

    @DeleteMapping("/{id}/assign")
    public ResponseEntity<Void> unassign(
            @PathVariable String id,
            @RequestParam("employeeId") String employeeId,
            @RequestParam("shiftId") String shiftId) {
        boolean removed = assignmentService.remove(id, shiftId, employeeId);
        return removed
                ? ResponseEntity.noContent().build()
                : ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @GetMapping("/{id}/conflicts")
    public ConflictDtos.ConflictReportResponse conflicts(@PathVariable String id) {
        return ConflictDtos.ConflictReportResponse.from(conflicts.detect(id));
    }

    @PostMapping("/{id}/auto-assign")
    public AutoAssignDtos.Response autoAssign(@PathVariable String id) {
        var result = autoAssign.run(id);
        var updatedSchedule = get(id);
        return AutoAssignDtos.Response.of(result, updatedSchedule);
    }
}
