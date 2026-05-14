package com.flightcentre.scheduling.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.flightcentre.scheduling.domain.AvailabilityWindow;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilityWindowDto(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull @JsonFormat(pattern = "HH:mm[:ss]") LocalTime startTime,
        @NotNull @JsonFormat(pattern = "HH:mm[:ss]") LocalTime endTime) {

    public AvailabilityWindow toDomain() {
        return new AvailabilityWindow(dayOfWeek, startTime, endTime);
    }

    public static AvailabilityWindowDto from(AvailabilityWindow w) {
        return new AvailabilityWindowDto(w.dayOfWeek(), w.startTime(), w.endTime());
    }
}
