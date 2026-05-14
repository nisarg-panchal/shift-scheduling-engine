package com.flightcentre.scheduling.domain;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/**
 * A single-day availability window for an employee.
 *
 * <p>Modelled as a (dayOfWeek, startTime, endTime) triple where the window
 * lies entirely within one weekday. Multiple windows can be combined per
 * employee. The {@link com.flightcentre.scheduling.rules.AvailabilityRule}
 * handles shifts that span midnight by splitting them by day and checking
 * each segment against the windows for its day-of-week.
 *
 * <p>Convention: to represent "available until end of day", use
 * {@link LocalTime#MAX} as {@code endTime}. To represent a full day,
 * use {@code startTime = 00:00} and {@code endTime = LocalTime.MAX}.
 *
 * <p>Invariants:
 * <ul>
 *   <li>{@code startTime < endTime} (no zero-length windows)</li>
 * </ul>
 */
public record AvailabilityWindow(DayOfWeek dayOfWeek,
                                 LocalTime startTime,
                                 LocalTime endTime) {

    public AvailabilityWindow {
        Objects.requireNonNull(dayOfWeek, "dayOfWeek");
        Objects.requireNonNull(startTime, "startTime");
        Objects.requireNonNull(endTime, "endTime");
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException(
                    "endTime (%s) must be strictly after startTime (%s)"
                            .formatted(endTime, startTime));
        }
    }

    /**
     * Returns true when the half-open interval {@code [segmentStart, segmentEnd)}
     * is contained entirely within this single-day window.
     *
     * <p>The interval must lie on the day matching {@link #dayOfWeek}. As a
     * convenience, a segment that terminates exactly at midnight of the next
     * day is treated as ending at end-of-day on the start date.
     */
    public boolean covers(LocalDateTime segmentStart, LocalDateTime segmentEnd) {
        if (segmentStart.toLocalDate().getDayOfWeek() != dayOfWeek) {
            return false;
        }
        LocalTime effectiveEnd;
        if (segmentEnd.toLocalDate().equals(segmentStart.toLocalDate())) {
            effectiveEnd = segmentEnd.toLocalTime();
        } else if (segmentEnd.toLocalTime().equals(LocalTime.MIDNIGHT)
                && segmentEnd.toLocalDate().equals(segmentStart.toLocalDate().plusDays(1))) {
            effectiveEnd = LocalTime.MAX;
        } else {
            // Crosses more than one day boundary — caller should have split first.
            return false;
        }
        return !segmentStart.toLocalTime().isBefore(startTime)
                && !effectiveEnd.isAfter(endTime);
    }
}
