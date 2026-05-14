package com.flightcentre.scheduling.repository;

import com.flightcentre.scheduling.domain.Employee;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class EmployeeRepository {

    private final ConcurrentMap<String, Employee> store = new ConcurrentHashMap<>();
    private final IdGenerator ids = new IdGenerator("emp");

    public Employee save(Employee employee) {
        store.put(employee.id(), employee);
        return employee;
    }

    /** Inserts an entity that already carries an ID (used by the seed loader). */
    public Employee seed(Employee employee) {
        store.put(employee.id(), employee);
        long numeric = parseSuffix(employee.id());
        if (numeric > 0) ids.advanceTo(numeric);
        return employee;
    }

    public String nextId() {
        return ids.next();
    }

    public Optional<Employee> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public boolean existsById(String id) {
        return store.containsKey(id);
    }

    public Collection<Employee> findAll() {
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
