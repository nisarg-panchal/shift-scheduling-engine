package com.flightcentre.scheduling.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable schedule metadata. The collection of shifts belonging to a schedule
 * is resolved at query time from the {@link com.flightcentre.scheduling.repository.ShiftRepository}
 * keyed by {@code scheduleId}. Keeping membership in the shift (and not duplicated
 * on the Schedule) avoids consistency drift between the two views.
 */
public record Schedule(String id,
                       String name,
                       LocalDate startDate,
                       LocalDate endDate) {

    public Schedule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must be on or after startDate");
        }
    }
}
