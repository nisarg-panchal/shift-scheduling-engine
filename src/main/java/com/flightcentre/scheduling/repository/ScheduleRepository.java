package com.flightcentre.scheduling.repository;

import com.flightcentre.scheduling.domain.Schedule;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class ScheduleRepository {

    private final ConcurrentMap<String, Schedule> store = new ConcurrentHashMap<>();
    private final IdGenerator ids = new IdGenerator("sch");

    public Schedule save(Schedule schedule) {
        store.put(schedule.id(), schedule);
        return schedule;
    }

    public Schedule seed(Schedule schedule) {
        store.put(schedule.id(), schedule);
        long numeric = parseSuffix(schedule.id());
        if (numeric > 0) ids.advanceTo(numeric);
        return schedule;
    }

    public String nextId() {
        return ids.next();
    }

    public Optional<Schedule> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public boolean existsById(String id) {
        return store.containsKey(id);
    }

    public Collection<Schedule> findAll() {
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
