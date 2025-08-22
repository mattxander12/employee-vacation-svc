
package com.mar.employees.domain;

import java.math.BigDecimal;

public class SalariedEmployee extends Employee {
    public SalariedEmployee(String name) {
        super(name, EmployeeType.SALARIED);
    }

    @Override
    protected BigDecimal annualVacationAllowance() {
        return BigDecimal.valueOf(15.0);
    }
}
