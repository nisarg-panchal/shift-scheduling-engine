package com.flightcentre.scheduling.service;

/** Thrown when an entity referenced by ID does not exist. Mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String entity, String id) {
        return new NotFoundException("%s '%s' not found".formatted(entity, id));
    }
}
