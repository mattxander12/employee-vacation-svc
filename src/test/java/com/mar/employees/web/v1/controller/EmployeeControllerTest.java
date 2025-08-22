package com.mar.employees.web.v1.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mar.employees.domain.Employee;
import com.mar.employees.domain.EmployeeType;
import com.mar.employees.domain.HourlyEmployee;
import com.mar.employees.service.EmployeeService;
import com.mar.employees.service.exception.NotFoundException;
import com.mar.employees.web.v1.dto.mapper.EmployeeMapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EmployeeController.class)
@Import(EmployeeMapper.class)
@ExtendWith(SpringExtension.class)
class EmployeeControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;

    @MockitoBean private EmployeeService service;

    @Nested
    class ListEndpointTests {

        @Test
        void listReturnsSliceEnvelopeAndHonorsEnumParam() throws Exception {
            // given: an hourly employee exists and service.listAfter returns it
            Employee e = new HourlyEmployee("H");
            when(service.listAfter(null, 5, EmployeeType.HOURLY)).thenReturn(List.of(e));

            // when: a GET request is made with limit=5 and type=HOURLY
            var res = mvc.perform(get("/api/v1/employees")
                            .param("limit", "5")
                            .param("type", "HOURLY"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].name").value("H"))
                    .andExpect(jsonPath("$.limit").value(5))
                    .andReturn().getResponse().getContentAsString();

            // then: the response contains an items array with the employee
            var node = om.readTree(res);
            assertThat(node.get("items").isArray()).isTrue();
        }

        @Test
        void listWithInvalidTypeGives400() throws Exception {
            // given: an invalid employee type parameter "hour"

            // when: a GET request is made with type=hour
            // then: the response status is 400 Bad Request
            mvc.perform(get("/api/v1/employees").param("type", "hour"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class WorkEndpointTests {

        @Test
        void workAndVacationRoutesReturnViews() throws Exception {
            // given: an hourly employee exists and service returns it for work and vacation calls
            Employee e = new HourlyEmployee("H");
            UUID id = e.getId();
            when(service.work(eq(id), eq(3))).thenReturn(e);
            when(service.takeVacation(eq(id), eq(new BigDecimal("1")))).thenReturn(e);

            // when: POST /work with days=3
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 3))))
                    // then: response is OK and contains employee name
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("H"));

            // when: POST /vacation with days=1
            mvc.perform(post("/api/v1/employees/" + id + "/vacation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 1))))
                    // then: response is OK and contains employee name
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("H"));
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, -5})
        void negativeWorkDaysAreRejected(int days) throws Exception {
            // given: a random employee id and negative work days

            UUID id = UUID.randomUUID();

            // when: POST /work with negative days
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/{id}/work", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", days))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void workBeyondYearReturns400() throws Exception {
            // given: a random employee id and too many work days (261)

            var id = UUID.randomUUID();

            // when: POST /work with days=261
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 261))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void zeroWorkDaysDoesNothingAndReturnsOk() throws Exception {
            // given: a random employee id and zero work days, service returns employee

            var id = UUID.randomUUID();
            when(service.work(eq(id), eq(0))).thenReturn(new HourlyEmployee("H"));

            // when: POST /work with days=0
            // then: response is OK
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 0))))
                    .andExpect(status().isOk());
        }

        @Test
        void invalidJsonBodyReturns400() throws Exception {
            // given: a random employee id and invalid JSON body with wrong field name

            var id = UUID.randomUUID();
            when(service.work(eq(id), anyInt())).thenReturn(new HourlyEmployee("H"));

            // when: POST /work with invalid JSON body
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("wrongField", 5))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class VacationEndpointTests {

        @Test
        void negativeVacationDaysIsRejected() throws Exception {
            // given: a random employee id and negative vacation days (-0.5)

            var id = UUID.randomUUID();

            // when: POST /vacation with negative days
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/" + id + "/vacation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", -0.5))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void zeroVacationDaysDoesNothingAndReturnsOk() throws Exception {
            // given: a random employee id and zero vacation days, service returns employee

            var id = UUID.randomUUID();
            when(service.takeVacation(eq(id), any(BigDecimal.class))).thenReturn(new HourlyEmployee("H"));

            // when: POST /vacation with days=0.0
            // then: response is OK
            mvc.perform(post("/api/v1/employees/" + id + "/vacation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 0.0))))
                    .andExpect(status().isOk());
        }

        @Test
        void takeVacationBeyondBalanceReturns400() throws Exception {
            // given: a random employee id and service throws IllegalArgumentException for insufficient vacation

            UUID id = UUID.randomUUID();
            when(service.takeVacation(eq(id), any(BigDecimal.class)))
                    .thenThrow(new IllegalArgumentException("Not enough vacation"));

            // when: POST /vacation with days=5.0
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/{id}/vacation", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(om.writeValueAsString(Map.of("days", 5.0))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class ErrorHandlingTests {

        @Test
        void getNonexistentEmployeeReturns404() throws Exception {
            // given: a missing employee id and service throws NotFoundException

            UUID missingId = UUID.randomUUID();
            when(service.get(missingId)).thenThrow(new NotFoundException("Employee not found"));

            // when: GET /employees/{id} for missing id
            // then: response is 404 Not Found
            mvc.perform(get("/api/v1/employees/{id}", missingId))
                    .andExpect(status().isNotFound());
        }

        @Test
        void invalidContentTypeReturnsUnsupportedMediaType() throws Exception {
            // given: a random employee id and invalid content type (text/plain)

            var id = UUID.randomUUID();

            // when: POST /work with content type text/plain
            // then: response is 415 Unsupported Media Type
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content(om.writeValueAsString(Map.of("days", 3))))
                    .andExpect(status().isUnsupportedMediaType());
        }

        @Test
        void missingBodyReturnsBadRequest() throws Exception {
            // given: a random employee id and missing request body

            var id = UUID.randomUUID();

            // when: POST /work without body
            // then: response is 400 Bad Request
            mvc.perform(post("/api/v1/employees/" + id + "/work")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest());
        }
    }
}