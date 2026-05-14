package com.flightcentre.scheduling.domain;

import java.util.Objects;

/**
 * Links an employee to a shift within a schedule. The triple
 * (scheduleId, shiftId, employeeId) is unique — the same employee cannot
 * be assigned to the same shift twice. {@link #compositeKey()} produces
 * a deterministic ID derived from that triple.
 */
public record Assignment(String scheduleId,
                         String shiftId,
                         String employeeId) {

    public Assignment {
        Objects.requireNonNull(scheduleId, "scheduleId");
        Objects.requireNonNull(shiftId, "shiftId");
        Objects.requireNonNull(employeeId, "employeeId");
    }

    public String compositeKey() {
        return scheduleId + ":" + shiftId + ":" + employeeId;
    }
}
