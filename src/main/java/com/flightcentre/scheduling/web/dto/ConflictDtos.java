package com.flightcentre.scheduling.web.dto;

import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.rules.Violation;
import com.flightcentre.scheduling.service.ConflictDetectionService;

import java.time.Instant;
import java.util.List;

public final class ConflictDtos {

    private ConflictDtos() {}

    public record ViolationDto(
            String rule,
            Severity severity,
            String message,
            String affectedEmployeeId,
            List<String> affectedShiftIds) {

        public static ViolationDto from(Violation v) {
            return new ViolationDto(
                    v.rule(),
                    v.severity(),
                    v.message(),
                    v.affectedEmployeeId(),
                    v.affectedShiftIds());
        }
    }

    public record ConflictReportResponse(
            String scheduleId,
            Instant evaluatedAt,
            int totalViolations,
            List<ViolationDto> violations) {

        public static ConflictReportResponse from(ConflictDetectionService.ConflictReport r) {
            return new ConflictReportResponse(
                    r.scheduleId(),
                    r.evaluatedAt(),
                    r.totalViolations(),
                    r.violations().stream().map(ViolationDto::from).toList());
        }
    }
}
