package com.flightcentre.scheduling.web.dto;

import com.flightcentre.scheduling.domain.Assignment;
import com.flightcentre.scheduling.domain.Schedule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class ScheduleDtos {

    private ScheduleDtos() {}

    public record CreateRequest(
            @NotBlank String name,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate) {

        public Schedule toDomain(String id) {
            return new Schedule(id, name, startDate, endDate);
        }
    }

    public record SummaryResponse(
            String id,
            String name,
            LocalDate startDate,
            LocalDate endDate) {

        public static SummaryResponse from(Schedule s) {
            return new SummaryResponse(s.id(), s.name(), s.startDate(), s.endDate());
        }
    }

    public record FullResponse(
            String id,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            List<ShiftDtos.Response> shifts,
            List<AssignmentDto> assignments) {

        public static FullResponse of(Schedule s,
                                      List<ShiftDtos.Response> shifts,
                                      List<AssignmentDto> assignments) {
            return new FullResponse(s.id(), s.name(), s.startDate(), s.endDate(), shifts, assignments);
        }
    }

    public record AssignmentDto(String scheduleId, String shiftId, String employeeId) {
        public static AssignmentDto from(Assignment a) {
            return new AssignmentDto(a.scheduleId(), a.shiftId(), a.employeeId());
        }
    }

    public record AssignRequest(
            @NotBlank String employeeId,
            @NotBlank String shiftId) {}
}
