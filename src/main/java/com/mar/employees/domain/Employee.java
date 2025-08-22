package com.mar.employees.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

@Getter
@ToString
public abstract class Employee {
    public static final int WORK_DAYS_PER_YEAR = 260;

    private final UUID id;

    private final String name;

    private final EmployeeType type;

    private int workedDays;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal vacationAccrued;

    private BigDecimal vacationUsed;

    protected Employee(String name, EmployeeType type) {
        this.id = UUID.randomUUID();
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.workedDays = 0;
        this.vacationAccrued = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.vacationUsed = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Annual allowance in vacation days for this employee type.
     */
    protected abstract BigDecimal annualVacationAllowance();

    /**
     * Records the number of days worked by the employee and accrues vacation proportionally.
     *
     * @param days the number of days worked; must be >= 0
     * @throws IllegalArgumentException if days is negative
     * @throws IllegalStateException if working the given days would exceed the maximum allowed work days per year
     */
    public synchronized void work(int days) {
        if (days < 0) throw new IllegalArgumentException("days must be >= 0");
        if (workedDays + days > WORK_DAYS_PER_YEAR) {
            throw new IllegalStateException("Cannot work more than " + WORK_DAYS_PER_YEAR + " days in a work year.");
        }
        // accrue proportionally
        BigDecimal daysBD = new BigDecimal(days).setScale(2, RoundingMode.HALF_UP);
        BigDecimal accrued = annualVacationAllowance()
                .multiply(daysBD)
                .divide(new BigDecimal(WORK_DAYS_PER_YEAR), 4, RoundingMode.HALF_UP);
        this.vacationAccrued = this.vacationAccrued.add(accrued).setScale(2, RoundingMode.HALF_UP);
        this.workedDays += days;
    }

    /**
     * Uses the specified number of vacation days for the employee.
     *
     * @param days the number of vacation days to take; must be non-null and >= 0
     * @throws IllegalArgumentException if days is null or negative
     * @throws IllegalStateException if the requested vacation exceeds the available vacation balance
     */
    public synchronized void takeVacation(BigDecimal days) {
        if (days == null) throw new IllegalArgumentException("days is required");
        if (days.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Vacation days must be >= 0");
        }
        BigDecimal requested = days.setScale(2, RoundingMode.HALF_UP);
        if (requested.compareTo(getVacationAvailable()) > 0) {
            throw new IllegalStateException("Not enough vacation available");
        }
        this.vacationUsed = this.vacationUsed.add(requested).setScale(2, RoundingMode.HALF_UP);
    }

    public synchronized BigDecimal getVacationAvailable() {
        return vacationAccrued.subtract(vacationUsed).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
