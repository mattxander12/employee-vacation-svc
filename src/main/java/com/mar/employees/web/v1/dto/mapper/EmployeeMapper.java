package com.mar.employees.web.v1.dto.mapper;

import com.mar.employees.domain.Employee;
import com.mar.employees.web.v1.dto.EmployeeView;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public EmployeeView toView(Employee e) {
        return new EmployeeView(
                e.getId(),
                e.getName(),
                e.getType().name(),
                e.getWorkedDays(),
                e.getVacationAccrued(),
                e.getVacationAvailable()
        );
    }
}