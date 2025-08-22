package com.mar.employees.service;

import com.mar.employees.domain.Employee;
import com.mar.employees.domain.EmployeeType;
import com.mar.employees.repo.EmployeeRepository;
import com.mar.employees.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Service class responsible for managing employees, handling persistence operations,
 * and implementing business logic related to employees.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeService {
    private final EmployeeRepository repo;

    /**
     * Retrieves a list of all employees.
     *
     * @return a list containing all employees
     */
    public List<Employee> list() {
        return repo.findAll();
    }

    /**
     * Retrieves a paginated and optionally filtered list of employees.
     * Employees are sorted by their ID, and the list starts after the specified employee ID.
     * If an employee type is provided, only employees of that type are included.
     *
     * @param after the UUID of the employee after which the list should start; may be null to start from the beginning
     * @param limit the maximum number of employees to return
     * @param type  the type of employees to filter by; may be null to include all types
     * @return a list of employees after the specified ID, filtered by type if provided, limited by the specified count
     */
    public List<Employee> listAfter(UUID after, int limit, EmployeeType type) {
        var all = repo.findAll();
        all.sort(Comparator.comparing(Employee::getId));
        List<Employee> filtered;
        if (type != null) {
            filtered = all.stream().filter(e -> e.getType() == type).toList();
        } else {
            filtered = all;
        }

        int start = 0;
        if (after != null) {
            for (int i = 0; i < filtered.size(); i++) {
                if (filtered.get(i).getId().compareTo(after) > 0) {
                    start = i;
                    break;
                }
                if (i == filtered.size() - 1) {
                    start = filtered.size();
                }
            }
        }
        int end = Math.min(start + limit, filtered.size());
        return filtered.subList(start, end);
    }

    /**
     * Retrieves an employee by their unique identifier.
     *
     * @param id the UUID of the employee to retrieve
     * @return the employee with the specified ID
     * @throws NotFoundException if no employee with the given ID exists
     */
    public Employee get(UUID id) {
        return repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Employee not found: id=" + id));
    }

    /**
     * Records work done by an employee for a specified number of days,
     * updating their worked days and vacation accrual accordingly.
     *
     * @param id   the UUID of the employee who worked
     * @param days the number of days worked; if zero, no changes are made
     * @return the updated employee after recording the work
     * @throws NotFoundException if no employee with the given ID exists
     */
    public Employee work(UUID id, int days) {
        Employee e = get(id);
        if (days == 0) {
            log.debug("Employee work no-op: id={} days=0", id);
            return e;
        }
        int beforeWorkedDays = e.getWorkedDays();
        BigDecimal beforeVacationAccrued = e.getVacationAccrued();
        log.info("Employee work start: id={}, beforeWorkedDays={}, beforeVacationAccrued={}, days={}", id, beforeWorkedDays, beforeVacationAccrued, days);
        e.work(days);
        log.info("Employee work end: id={}, afterWorkedDays={}, afterVacationAccrued={}", id, e.getWorkedDays(), e.getVacationAccrued());
        return e;
    }

    /**
     * Allows an employee to take vacation days, reducing their available vacation balance.
     *
     * @param id   the UUID of the employee taking vacation
     * @param days the number of vacation days to take
     * @return the updated employee after taking vacation
     * @throws NotFoundException if no employee with the given ID exists
     */
    public Employee takeVacation(UUID id, BigDecimal days) {
        Employee e = get(id);
        BigDecimal beforeAvailableVacation = e.getVacationAvailable();
        log.info("Employee takeVacation start: id={}, beforeAvailableVacation={}, days={}", id, beforeAvailableVacation, days);
        e.takeVacation(days);
        log.info("Employee takeVacation end: id={}, afterAvailableVacation={}", id, e.getVacationAvailable());
        return e;
    }
}
