package com.flightcentre.scheduling.domain;

/**
 * Severity of a rule violation.
 *
 * <p>ERROR — a hard rule that must be resolved (OVERLAP, REST_VIOLATION,
 * WEEKLY_HOURS_EXCEEDED, SKILL_MISMATCH, AVAILABILITY_VIOLATION).
 *
 * <p>WARNING — a coverage concern that should be reviewed (UNDERSTAFFED).
 */
public enum Severity {
    ERROR,
    WARNING
}
