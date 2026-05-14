package com.flightcentre.scheduling.web.dto;

import com.flightcentre.scheduling.domain.Shift;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.Set;

public final class ShiftDtos {

    private ShiftDtos() {}

    public record CreateRequest(
            @NotBlank String scheduleId,
            @NotNull LocalDateTime startDatetime,
            @NotNull LocalDateTime endDatetime,
            @NotBlank String location,
            @Min(1) int requiredHeadcount,
            Set<String> requiredSkills) {

        public Shift toDomain(String id) {
            return new Shift(
                    id,
                    scheduleId,
                    startDatetime,
                    endDatetime,
                    location,
                    requiredHeadcount,
                    requiredSkills == null ? Set.of() : requiredSkills);
        }
    }

    public record Response(
            String id,
            String scheduleId,
            LocalDateTime startDatetime,
            LocalDateTime endDatetime,
            String location,
            int requiredHeadcount,
            Set<String> requiredSkills) {

        public static Response from(Shift s) {
            return new Response(
                    s.id(),
                    s.scheduleId(),
                    s.startDatetime(),
                    s.endDatetime(),
                    s.location(),
                    s.requiredHeadcount(),
                    s.requiredSkills());
        }
    }
}
