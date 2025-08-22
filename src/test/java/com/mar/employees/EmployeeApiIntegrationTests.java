package com.mar.employees;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mar.employees.domain.Manager;
import com.mar.employees.domain.SalariedEmployee;
import com.mar.employees.init.DataInitializer;
import com.mar.employees.repo.EmployeeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EmployeeVacationApplication.class)
@AutoConfigureMockMvc
public class EmployeeApiIntegrationTests {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper om;
    @Autowired
    EmployeeRepository employeeRepository;
    @Autowired
    DataInitializer dataInitializer;

    @AfterEach
    void resetData() {
        employeeRepository.deleteAll();
        dataInitializer.seed();
    }

    @Test
    void listAndOperateOnEmployee() throws Exception {
        // given: data is seeded 10 per type

        // when: list employees
        var listJson = mvc.perform(get("/api/v1/employees").param("type", "HOURLY"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: response has expected shape/size
        var root = om.readTree(listJson);
        var items = root.get("items");
        assertThat(items.isArray()).isTrue();
        assertThat(items.size()).isEqualTo(10);

        // given: pick first employee id
        var firstId = items.get(0).get("id").asText();

        // when: work 26 days
        var workPayload = "{\"days\":26}";
        var afterWork = mvc.perform(post("/api/v1/employees/" + firstId + "/work")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workedDays").value(26))
                .andReturn().getResponse().getContentAsString();

        // then: vacation accrued updated accordingly
        var node = om.readTree(afterWork);
        assertThat(new BigDecimal(node.get("vacationAccrued").asText())).isEqualByComparingTo("1.00");

        // when: take 0.50 days
        var vacPayload = "{\"days\":0.5}";
        mvc.perform(post("/api/v1/employees/" + firstId + "/vacation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vacPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vacationAvailable").value(0.50));
    }

    @Test
    void zeroDayWorkAndVacationAreAcceptedByApi() throws Exception {
        // given: data is seeded and salaried employees exist
        var listJson = mvc.perform(get("/api/v1/employees").param("type", "SALARIED"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // given: get first salaried employee id
        var root = om.readTree(listJson);
        var id = root.get("items").get(0).get("id").asText();

        // when: post zero day work
        mvc.perform(post("/api/v1/employees/" + id + "/work")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"days\":0}"))
                .andExpect(status().isOk());

        // when: post zero day vacation
        mvc.perform(post("/api/v1/employees/" + id + "/vacation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"days\":0}"))
                .andExpect(status().isOk());
    }

    @Test
    void seededDataIncludes10OfEachType() throws Exception {
        // given: data is seeded

        // when: list hourly employees
        var hourlyJson = mvc.perform(get("/api/v1/employees").param("type", "HOURLY"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: 10 hourly employees are returned
        var hourlyItems = om.readTree(hourlyJson).get("items");
        assertThat(hourlyItems.size()).isEqualTo(10);

        // when: list salaried employees
        var salariedJson = mvc.perform(get("/api/v1/employees").param("type", "SALARIED"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: 20 salaried employees are returned
        var salariedItems = om.readTree(salariedJson).get("items");
        assertThat(salariedItems.size()).isEqualTo(20);
    }

    @Test
    void hourlyVacationAccrualRoundingEdgeCase() throws Exception {
        // given: data is seeded and hourly employees exist
        var listJson = mvc.perform(get("/api/v1/employees").param("type", "HOURLY"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // given: get first hourly employee id
        var root = om.readTree(listJson);
        var id = root.get("items").get(0).get("id").asText();

        // when: hourly employee works 259 days
        var payload = "{\"days\":259}";
        var res = mvc.perform(post("/api/v1/employees/" + id + "/work")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: vacation accrued is correctly calculated and rounded
        var node = om.readTree(res);
        var accrued = new BigDecimal(node.get("vacationAccrued").asText());
        assertThat(accrued).isEqualByComparingTo("9.96");
    }

    @Test
    void salariedVacationAccrualRoundingEdgeCase() throws Exception {
        // given: explicit salaried employee created and saved
        var salaried = new SalariedEmployee("Test Salaried");
        employeeRepository.save(salaried);

        // when: salaried employee works 259 days
        var payload = "{\"days\":259}";
        var res = mvc.perform(post("/api/v1/employees/" + salaried.getId() + "/work")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: vacation accrued is correctly calculated
        var node = om.readTree(res);
        var accrued = new BigDecimal(node.get("vacationAccrued").asText());

        // 259 * 15/260 = 14.94
        assertThat(accrued).isEqualByComparingTo("14.94");
    }

    @Test
    void managerVacationAccrualRoundingEdgeCase() throws Exception {
        // given: explicit manager employee created and saved
        var manager = new Manager("Test Manager");
        employeeRepository.save(manager);

        // when: manager works 259 days
        var payload = "{\"days\":259}";
        var res = mvc.perform(post("/api/v1/employees/" + manager.getId() + "/work")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // then: vacation accrued is correctly calculated
        var node = om.readTree(res);
        var accrued = new BigDecimal(node.get("vacationAccrued").asText());

        // 259 * 30/260 = 29.88
        assertThat(accrued).isEqualByComparingTo("29.88");
    }
}
