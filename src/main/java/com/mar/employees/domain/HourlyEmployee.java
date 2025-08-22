
package com.mar.employees.domain;

import java.math.BigDecimal;

public class HourlyEmployee extends Employee {
    public HourlyEmployee(String name) {
        super(name, EmployeeType.HOURLY);
    }

    @Override
    protected BigDecimal annualVacationAllowance() {
        return BigDecimal.valueOf(10.0);
    }
}
