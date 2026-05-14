package com.flightcentre.scheduling.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable shift aggregate. A shift always belongs to exactly one schedule.
 *
 * <p>Time semantics: {@code [startDatetime, endDatetime)} — half-open. Two shifts
 * that touch at a single instant (e.g. 14:00 end / 14:00 start) do NOT overlap.
 */
public record Shift(String id,
                    String scheduleId,
                    LocalDateTime startDatetime,
                    LocalDateTime endDatetime,
                    String location,
                    int requiredHeadcount,
                    Set<String> requiredSkills) {

    public Shift {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(scheduleId, "scheduleId");
        Objects.requireNonNull(startDatetime, "startDatetime");
        Objects.requireNonNull(endDatetime, "endDatetime");
        Objects.requireNonNull(location, "location");
        if (!endDatetime.isAfter(startDatetime)) {
            throw new IllegalArgumentException("endDatetime must be after startDatetime");
        }
        if (requiredHeadcount < 1) {
            throw new IllegalArgumentException("requiredHeadcount must be >= 1");
        }
        requiredSkills = requiredSkills == null ? Set.of() : Set.copyOf(requiredSkills);
    }

    /**
     * Returns true when this shift and {@code other} overlap on any positive-length
     * interval (touching endpoints do not overlap).
     */
    public boolean overlapsWith(Shift other) {
        return this.startDatetime.isBefore(other.endDatetime)
                && other.startDatetime.isBefore(this.endDatetime);
    }

    public Duration duration() {
        return Duration.between(startDatetime, endDatetime);
    }

    public double durationHours() {
        return duration().toMinutes() / 60.0;
    }
}
