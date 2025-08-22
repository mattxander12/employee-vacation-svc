
package com.mar.employees.domain;

import java.math.BigDecimal;

public class Manager extends SalariedEmployee {
    public Manager(String name) {
        super(name);
    }

    @Override
    protected BigDecimal annualVacationAllowance() {
        return BigDecimal.valueOf(30.0);
    }
}
