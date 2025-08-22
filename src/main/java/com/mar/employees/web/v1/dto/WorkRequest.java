
package com.mar.employees.web.v1.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;


/**
 * Request DTO used to record the number of work days an employee has completed.
 * <p>
 * It enforces business rules that an employee may only work
 * between 0 and 260 days in a given work year (260 being the maximum number of workdays).
 */
public record WorkRequest(
        @NotNull @Min(0) @Max(260) Integer days
) { }
