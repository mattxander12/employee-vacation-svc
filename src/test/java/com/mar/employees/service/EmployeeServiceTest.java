package com.mar.employees.service;

import com.mar.employees.domain.Employee;
import com.mar.employees.domain.HourlyEmployee;
import com.mar.employees.domain.Manager;
import com.mar.employees.domain.SalariedEmployee;
import com.mar.employees.repo.EmployeeRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class EmployeeServiceTest {

    private final EmployeeRepository repo = org.mockito.Mockito.mock(EmployeeRepository.class);
    private final EmployeeService service = new EmployeeService(repo);

    @Test
    void hourlyEmployeeAccruesCorrectVacation() {
        // given: an hourly employee
        Employee hourly = new HourlyEmployee("H");
        when(repo.findById(hourly.getId())).thenReturn(java.util.Optional.of(hourly));

        // when: the employee works a full year (260 days)
        service.work(hourly.getId(), 260);

        // then: hourly should accrue 10 days after full year
        assertThat(hourly.getVacationAccrued())
                .as("Hourly should accrue 10 days after full year")
                .isEqualByComparingTo("10.00");
    }

    @Test
    void salariedEmployeeAccruesCorrectVacation() {
        // given: a salaried employee
        Employee salaried = new SalariedEmployee("S");
        when(repo.findById(salaried.getId())).thenReturn(java.util.Optional.of(salaried));

        // when: the employee works a full year (260 days)
        service.work(salaried.getId(), 260);

        // then: salaried should accrue 15 days after full year
        assertThat(salaried.getVacationAccrued())
                .as("Salaried should accrue 15 days after full year")
                .isEqualByComparingTo("15.00");
    }

    @Test
    void managerAccruesCorrectVacation() {
        // given: a manager employee
        Employee manager = new Manager("M");
        when(repo.findById(manager.getId())).thenReturn(java.util.Optional.of(manager));

        // when: the manager works a full year (260 days)
        service.work(manager.getId(), 260);

        // then: manager should accrue 30 days after full year
        assertThat(manager.getVacationAccrued())
                .as("Manager should accrue 30 days after full year")
                .isEqualByComparingTo("30.00");
    }

    @Test
    void cannotWorkMoreThanYear() {
        // given: an hourly employee
        Employee hourly = new HourlyEmployee("H");
        when(repo.findById(hourly.getId())).thenReturn(java.util.Optional.of(hourly));

        // when / then: attempting to work more than 260 days throws IllegalStateException
        assertThatThrownBy(() -> service.work(hourly.getId(), 261))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot work more than 260");
    }

    @Test
    void cannotWorkNegativeDays() {
        // given: an hourly employee
        Employee hourly = new HourlyEmployee("H");
        when(repo.findById(hourly.getId())).thenReturn(java.util.Optional.of(hourly));

        // when / then: attempting to work negative days throws IllegalArgumentException
        assertThatThrownBy(() -> service.work(hourly.getId(), -5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("days must be >= 0");
    }

    @Test
    void cannotTakeMoreVacationThanAvailable() {
        // given: a salaried employee who has accrued 15 days vacation
        Employee salaried = new SalariedEmployee("S");
        when(repo.findById(salaried.getId())).thenReturn(java.util.Optional.of(salaried));
        salaried.work(260); // accrue 15 days

        // when / then: attempting to take more vacation than available throws IllegalStateException
        assertThatThrownBy(() -> service.takeVacation(salaried.getId(), new BigDecimal("20")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough vacation");
    }

    @Test
    void takingVacationReducesAvailable() {
        // given: a manager who has accrued 30 days vacation
        Employee manager = new Manager("M");
        when(repo.findById(manager.getId())).thenReturn(java.util.Optional.of(manager));
        manager.work(260); // accrue 30 days

        // when: the manager takes 5 days vacation
        service.takeVacation(manager.getId(), new BigDecimal("5"));

        // then: available vacation should reduce to 25 days
        assertThat(manager.getVacationAvailable())
                .as("Available vacation should reduce after taking")
                .isEqualByComparingTo("25.00");
    }

    @Test
    void takingAllVacationLeavesZero() {
        // given: a manager who has accrued 30 days vacation
        Employee manager = new Manager("M");
        when(repo.findById(manager.getId())).thenReturn(java.util.Optional.of(manager));
        manager.work(260); // accrue 30 days

        // when: the manager takes all available vacation days
        service.takeVacation(manager.getId(), manager.getVacationAvailable());

        // then: available vacation should be zero
        assertThat(manager.getVacationAvailable())
                .as("Vacation should be zero after taking all available days")
                .isEqualByComparingTo("0.00");
    }

    @Test
    void cannotTakeNegativeVacation() {
        // given: an hourly employee
        Employee hourly = new HourlyEmployee("H");
        when(repo.findById(hourly.getId())).thenReturn(java.util.Optional.of(hourly));

        // when / then: attempting to take negative vacation days throws IllegalArgumentException
        assertThatThrownBy(() -> service.takeVacation(hourly.getId(), new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vacation days must be >= 0");
    }

    @Test
    void partialYearAccrualIsProRated() {
        // given: a salaried employee
        Employee salaried = new SalariedEmployee("S");
        when(repo.findById(salaried.getId())).thenReturn(java.util.Optional.of(salaried));

        // when: the employee works half a year (130 days)
        service.work(salaried.getId(), 130); // half the year

        // then: salaried should accrue half of 15 days in half a year
        assertThat(salaried.getVacationAccrued())
                .as("Salaried should accrue half of 15 days in half a year")
                .isEqualByComparingTo("7.50");
    }
}