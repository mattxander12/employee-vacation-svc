package com.mar.employees.init;

import com.mar.employees.domain.Employee;
import com.mar.employees.domain.HourlyEmployee;
import com.mar.employees.domain.Manager;
import com.mar.employees.domain.SalariedEmployee;
import com.mar.employees.repo.EmployeeRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class DataInitializer {

    private final EmployeeRepository repo;

    public DataInitializer(EmployeeRepository repo) {
        this.repo = repo;
    }

    @Bean
    ApplicationRunner seedRunner() {
        return args -> seed();
    }

    public void seed() {
        List<Employee> emps = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            emps.add(new HourlyEmployee("Hourly " + i));
            emps.add(new SalariedEmployee("Salaried " + i));
            emps.add(new Manager("Manager " + i));
        }
        repo.saveAll(emps);
    }
}