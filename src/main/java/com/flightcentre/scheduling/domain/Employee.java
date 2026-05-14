package com.flightcentre.scheduling.domain;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable employee aggregate root.
 *
 * <p>Skills and availability windows are defensively copied to immutable
 * collections in the canonical constructor; tests and services can therefore
 * pass mutable collections without risking aliasing bugs.
 */
public record Employee(String id,
                       String name,
                       String email,
                       ContractType contractType,
                       int maxWeeklyHours,
                       Set<String> skills,
                       List<AvailabilityWindow> availabilityWindows) {

    public Employee {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(contractType, "contractType");
        if (maxWeeklyHours < 0) {
            throw new IllegalArgumentException("maxWeeklyHours must be >= 0");
        }
        skills = skills == null ? Set.of() : Set.copyOf(skills);
        availabilityWindows = availabilityWindows == null
                ? List.of()
                : List.copyOf(availabilityWindows);
    }

    public boolean hasAllSkills(Set<String> required) {
        return required == null || required.isEmpty() || skills.containsAll(required);
    }
}
