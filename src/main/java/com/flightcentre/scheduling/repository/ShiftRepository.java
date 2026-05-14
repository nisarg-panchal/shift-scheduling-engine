package com.flightcentre.scheduling.repository;

import com.flightcentre.scheduling.domain.Shift;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class ShiftRepository {

    private final ConcurrentMap<String, Shift> store = new ConcurrentHashMap<>();
    private final IdGenerator ids = new IdGenerator("shf");

    public Shift save(Shift shift) {
        store.put(shift.id(), shift);
        return shift;
    }

    public Shift seed(Shift shift) {
        store.put(shift.id(), shift);
        long numeric = parseSuffix(shift.id());
        if (numeric > 0) ids.advanceTo(numeric);
        return shift;
    }

    public String nextId() {
        return ids.next();
    }

    public Optional<Shift> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public boolean existsById(String id) {
        return store.containsKey(id);
    }

    public List<Shift> findByScheduleId(String scheduleId) {
        return store.values().stream()
                .filter(s -> s.scheduleId().equals(scheduleId))
                .sorted(Comparator.comparing(Shift::startDatetime))
                .toList();
    }

    public Collection<Shift> findAll() {
        return List.copyOf(store.values());
    }

    private static long parseSuffix(String id) {
        int dash = id.lastIndexOf('-');
        if (dash < 0 || dash == id.length() - 1) return 0;
        try {
            return Long.parseLong(id.substring(dash + 1));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
