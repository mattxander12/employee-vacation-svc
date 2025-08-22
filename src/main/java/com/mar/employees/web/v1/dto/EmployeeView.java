
package com.mar.employees.web.v1.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record EmployeeView(
        UUID id,
        String name,
        String type,
        int workedDays,
        BigDecimal vacationAccrued,
        BigDecimal vacationAvailable
) { }
