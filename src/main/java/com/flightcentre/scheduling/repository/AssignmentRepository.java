package com.flightcentre.scheduling.repository;

import com.flightcentre.scheduling.domain.Assignment;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Stores assignments keyed by their composite key
 * {@code scheduleId:shiftId:employeeId}. Linear scans for query methods are
 * acceptable at the scale of this assessment; for a real system we would add
 * secondary indices (see SOLUTION.md).
 */
@Repository
public class AssignmentRepository {

    private final ConcurrentMap<String, Assignment> store = new ConcurrentHashMap<>();

    public Assignment save(Assignment assignment) {
        store.put(assignment.compositeKey(), assignment);
        return assignment;
    }

    public boolean exists(Assignment assignment) {
        return store.containsKey(assignment.compositeKey());
    }

    public boolean delete(String scheduleId, String shiftId, String employeeId) {
        return store.remove(new Assignment(scheduleId, shiftId, employeeId).compositeKey()) != null;
    }

    public List<Assignment> findByScheduleId(String scheduleId) {
        return store.values().stream()
                .filter(a -> a.scheduleId().equals(scheduleId))
                .toList();
    }

    public List<Assignment> findByShiftId(String shiftId) {
        return store.values().stream()
                .filter(a -> a.shiftId().equals(shiftId))
                .toList();
    }

    public List<Assignment> findByEmployeeId(String employeeId) {
        return store.values().stream()
                .filter(a -> a.employeeId().equals(employeeId))
                .toList();
    }

    public List<Assignment> findByEmployeeIdAndScheduleId(String employeeId, String scheduleId) {
        return store.values().stream()
                .filter(a -> a.employeeId().equals(employeeId) && a.scheduleId().equals(scheduleId))
                .toList();
    }

    public Collection<Assignment> findAll() {
        return List.copyOf(store.values());
    }
}
