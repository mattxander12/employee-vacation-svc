
package com.mar.employees.web.v1.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request payload for taking vacation days from an employee.
 * <p>
 * Contains a single property `days`, representing the number of vacation
 * days the employee wishes to take. This value must be non-null and cannot be negative.
 */
public record VacationRequest(
        @NotNull @DecimalMin("0.0") BigDecimal days
) { }
