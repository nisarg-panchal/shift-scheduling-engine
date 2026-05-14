package com.flightcentre.scheduling.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAccessor;

/**
 * Parses an ISO week designator (e.g. {@code 2026-W14}) into a [Monday, Sunday]
 * date range.
 */
public final class WeekParser {

    private static final DateTimeFormatter ISO_WEEK_DATE = DateTimeFormatter.ISO_WEEK_DATE;

    private WeekParser() {}

    public record WeekRange(LocalDate monday, LocalDate sunday) {
        public boolean contains(LocalDate date) {
            return !date.isBefore(monday) && !date.isAfter(sunday);
        }
    }

    public static WeekRange parse(String weekString) {
        if (weekString == null || weekString.isBlank()) {
            throw new IllegalArgumentException("week must not be empty");
        }
        try {
            // ISO week date format is "YYYY-Www-d" where d is the day-of-week (1..7).
            TemporalAccessor monday = ISO_WEEK_DATE.parse(weekString + "-1");
            LocalDate mondayDate = LocalDate.of(
                    monday.get(IsoFields.WEEK_BASED_YEAR),
                    1, 1)
                    .with(IsoFields.WEEK_BASED_YEAR, monday.get(IsoFields.WEEK_BASED_YEAR))
                    .with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
                    .with(DayOfWeek.MONDAY);
            return new WeekRange(mondayDate, mondayDate.plusDays(6));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid ISO week '%s' (expected format YYYY-Www, e.g. 2026-W14)"
                            .formatted(weekString), ex);
        }
    }
}
