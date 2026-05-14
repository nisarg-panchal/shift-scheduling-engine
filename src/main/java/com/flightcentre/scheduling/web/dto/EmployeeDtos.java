package com.flightcentre.scheduling.web.dto;

import com.flightcentre.scheduling.domain.ContractType;
import com.flightcentre.scheduling.domain.Employee;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;

public final class EmployeeDtos {

    private EmployeeDtos() {}

    public record CreateRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotNull ContractType contractType,
            @Min(0) int maxWeeklyHours,
            Set<String> skills,
            @Valid List<AvailabilityWindowDto> availabilityWindows) {

        public Employee toDomain(String id) {
            return new Employee(
                    id,
                    name,
                    email,
                    contractType,
                    maxWeeklyHours,
                    skills == null ? Set.of() : skills,
                    availabilityWindows == null
                            ? List.of()
                            : availabilityWindows.stream().map(AvailabilityWindowDto::toDomain).toList());
        }
    }

    public record Response(
            String id,
            String name,
            String email,
            ContractType contractType,
            int maxWeeklyHours,
            Set<String> skills,
            List<AvailabilityWindowDto> availabilityWindows) {

        public static Response from(Employee e) {
            return new Response(
                    e.id(),
                    e.name(),
                    e.email(),
                    e.contractType(),
                    e.maxWeeklyHours(),
                    e.skills(),
                    e.availabilityWindows().stream().map(AvailabilityWindowDto::from).toList());
        }
    }
}
