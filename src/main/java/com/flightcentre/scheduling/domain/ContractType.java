package com.flightcentre.scheduling.domain;

/**
 * Contract type for an employee. Currently informational only — the rule
 * engine treats FULL_TIME and PART_TIME identically and relies on
 * {@code maxWeeklyHours} for capacity decisions.
 */
public enum ContractType {
    FULL_TIME,
    PART_TIME
}
