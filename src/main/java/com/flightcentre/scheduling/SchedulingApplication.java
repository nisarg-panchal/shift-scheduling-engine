package com.flightcentre.scheduling;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Shift Scheduling REST API.
 *
 * <p>All persistence is in-memory; no external storage is required.
 * On startup, the {@code SeedDataLoader} populates the seed employees,
 * schedule and shifts described in {@code TECH_TEST.md}.
 */
@SpringBootApplication
@OpenAPIDefinition(info = @Info(
        title = "Shift Scheduling Engine",
        version = "1.0.0",
        description = "Workforce shift scheduling API with rule-driven conflict detection and auto-assign."))
public class SchedulingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SchedulingApplication.class, args);
    }
}
