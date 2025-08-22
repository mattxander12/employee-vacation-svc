package com.mar.employees.web.v1.controller;

import com.mar.employees.domain.EmployeeType;
import com.mar.employees.service.EmployeeService;
import com.mar.employees.web.v1.dto.EmployeeView;
import com.mar.employees.web.v1.dto.SliceResponse;
import com.mar.employees.web.v1.dto.VacationRequest;
import com.mar.employees.web.v1.dto.WorkRequest;
import com.mar.employees.web.v1.dto.mapper.EmployeeMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.stream.Collectors;

@Tag(name = "Employees", description = "Employee operations (v1)")
@RestController
@RequestMapping("/api/v1/employees")
@Validated
public class EmployeeController {
    private final EmployeeService service;
    private final EmployeeMapper mapper;

    public EmployeeController(EmployeeService service, EmployeeMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(
            summary = "List employees (cursor-based)",
            description = "Use 'after' as the last seen id to fetch the next page. 'type' must be one of: HOURLY, SALARIED. Default limit is 50, max 200.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Slice returned"),
                    @ApiResponse(responseCode = "400", description = "Invalid query parameter")
            }
    )
    @GetMapping
    public SliceResponse<EmployeeView> list(
            @Parameter(description = "Max items per page (1–200)")
            @RequestParam(name = "limit", defaultValue = "50") @Min(1) @Max(200) int limit,
            @Parameter(description = "Return items strictly after this employee id")
            @RequestParam(name = "after", required = false) UUID after,
            @Parameter(description = "Filter by type", schema = @Schema(implementation = EmployeeType.class))
            @RequestParam(name = "type", required = false) EmployeeType type
    ) {
        var slice = service.listAfter(after, limit, type);
        var views = slice.stream().map(mapper::toView).collect(Collectors.toList());
        UUID next = views.isEmpty() ? null : views.getLast().id();
        return new SliceResponse<>(views, next, limit);
    }

    @Operation(summary = "Get employee by id")
    @GetMapping("/{id}")
    public EmployeeView get(@PathVariable UUID id) {
        return mapper.toView(service.get(id));
    }

    @Operation(summary = "Record worked days", description = "Accrues vacation proportionally out of 260 workdays")
    @PostMapping("/{id}/work")
    public EmployeeView work(@PathVariable UUID id, @RequestBody @Valid WorkRequest req) {
        return mapper.toView(service.work(id, req.days()));
    }

    @Operation(summary = "Take vacation days", description = "Fails if requested days exceed available balance")
    @PostMapping("/{id}/vacation")
    public EmployeeView vacation(@PathVariable UUID id, @RequestBody @Valid VacationRequest req) {
        return mapper.toView(service.takeVacation(id, req.days()));
    }
}
