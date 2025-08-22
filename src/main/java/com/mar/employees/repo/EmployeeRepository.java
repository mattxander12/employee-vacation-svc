package com.mar.employees.repo;

import com.mar.employees.domain.Employee;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class EmployeeRepository {
    private final Map<UUID, Employee> store = new ConcurrentHashMap<>();

    public List<Employee> findAll() {
        return new ArrayList<>(store.values());
    }

    public Optional<Employee> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    public void save(Employee e) {
        store.put(e.getId(), e);
    }

    public void saveAll(Collection<Employee> employees) {
        for (Employee e : employees) save(e);
    }

    public void deleteAll() {
        store.clear();
    }
}
