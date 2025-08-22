package com.mar.employees.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class EmployeeTest {

    @Test
    void initialStateIsZero() {
        // given: a new hourly employee
        Employee e = new HourlyEmployee("H");

        // then: verify initial worked days and vacation are zero
        assertThat(e.getWorkedDays()).isEqualTo(0);
        assertThat(e.getVacationAccrued()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(e.getVacationAvailable()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void hourlyAccrualIsProportional() {
        // given: a new hourly employee
        HourlyEmployee e = new HourlyEmployee("H");

        // when: employee works 26 days
        e.work(26);

        // then: verify vacation accrued and available is 1.00
        assertThat(e.getVacationAccrued()).isEqualByComparingTo("1.00");
        assertThat(e.getVacationAvailable()).isEqualByComparingTo("1.00");
    }

    @Test
    void salariedAccrualIsProportional() {
        // given: a new salaried employee
        SalariedEmployee e = new SalariedEmployee("S");

        // when: employee works 130 days
        e.work(130);

        // then: verify vacation accrued is 7.50
        assertThat(e.getVacationAccrued()).isEqualByComparingTo("7.50");
    }

    @Test
    void managerAccruesMoreVacation() {
        // given: a new manager employee
        Manager m = new Manager("M");

        // when: manager works 260 days
        m.work(260);

        // then: verify vacation accrued and available is 30.00
        assertThat(m.getVacationAccrued()).isEqualByComparingTo("30.00");
        assertThat(m.getVacationAvailable()).isEqualByComparingTo("30.00");
    }

    @ParameterizedTest
    @CsvSource({
        "261",
        "200 then 100"
    })
    void workThrowsWhenExceedingMaxDays(String input) {
        // given: new hourly and salaried employees
        HourlyEmployee hourly = new HourlyEmployee("H");
        SalariedEmployee salaried = new SalariedEmployee("S");

        // when / then: test exceeding max allowed work days throws exception
        if ("261".equals(input)) {
            assertThatThrownBy(() -> hourly.work(261))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot work more than 260");
            assertThatThrownBy(() -> salaried.work(261))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot work more than 260");
        } else if ("200 then 100".equals(input)) {
            // when: work 200 days
            hourly.work(200);
            salaried.work(200);

            // then: subsequent work of 100 days throws exception
            assertThatThrownBy(() -> hourly.work(100))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot work more than 260");
            assertThatThrownBy(() -> salaried.work(100))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot work more than 260");
        }
    }

    @Test
    void cannotTakeMoreVacationThanAvailable() {
        // given: hourly and salaried employees who worked full year
        HourlyEmployee hourly = new HourlyEmployee("H");
        SalariedEmployee salaried = new SalariedEmployee("S");
        hourly.work(260);
        salaried.work(260);

        // when / then: trying to take more vacation than available throws exception
        assertThatThrownBy(() -> hourly.takeVacation(new BigDecimal("11.00")))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> salaried.takeVacation(new BigDecimal("20.00")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void concurrentWorkAndVacationKeepsStateConsistent() throws Exception {
        // given: hourly employee who worked 100 days and a thread pool for concurrency
        HourlyEmployee e = new HourlyEmployee("H");
        e.work(100);
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(2);

        // when: concurrently work 50 days and take 2 days vacation
        pool.submit(() -> { try { e.work(50); } finally { latch.countDown(); } });
        pool.submit(() -> { try { e.takeVacation(new BigDecimal("2.00")); } finally { latch.countDown(); } });
        //noinspection ResultOfMethodCallIgnored
        latch.await(2, java.util.concurrent.TimeUnit.SECONDS);
        pool.shutdown();

        // then: verify worked days do not exceed max and vacation available is non-negative
        assertThat(e.getWorkedDays()).isLessThanOrEqualTo(260);
        assertThat(e.getVacationAvailable()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }

    @Test
    void zeroDayWorkAndVacationAreNoOps() {
        // given: hourly employee who worked 100 days and took 2 days vacation
        HourlyEmployee e = new HourlyEmployee("H");
        e.work(100);
        e.takeVacation(new BigDecimal("2.00"));
        BigDecimal beforeVacation = e.getVacationAvailable();
        int beforeWorked = e.getWorkedDays();

        // when: attempt to work 0 days and take 0 vacation
        e.work(0);
        e.takeVacation(BigDecimal.ZERO);

        // then: verify worked days and vacation available unchanged
        assertThat(e.getWorkedDays()).isEqualTo(beforeWorked);
        assertThat(e.getVacationAvailable()).isEqualByComparingTo(beforeVacation);
    }

    @Test
    void accrualPrecisionAtEdgeOfWorkYearHourly() {
        // given: a new hourly employee
        HourlyEmployee e = new HourlyEmployee("H");

        // when: employee works 259 days
        e.work(259);

        // then: verify vacation accrued is 9.96
        assertThat(e.getVacationAccrued()).isEqualByComparingTo("9.96");

        // when: employee works 1 more day (total 260)
        e.work(1);

        // then: verify vacation accrued is exactly 10.00
        assertThat(e.getVacationAccrued()).isEqualByComparingTo("10.00");
    }

    @Test
    void accrualPrecisionAtEdgeOfWorkYearSalariedAndManager() {
        // given: new salaried employee and manager
        SalariedEmployee salaried = new SalariedEmployee("S");
        Manager manager = new Manager("M");

        // when: salaried employee works 259 days
        salaried.work(259);

        // then: vacation available close to 14.94 within 0.01 tolerance
        assertThat(salaried.getVacationAvailable())
            .isCloseTo(new BigDecimal("14.94"), within(new BigDecimal("0.01")));

        // when: salaried employee works 1 more day (total 260)
        salaried.work(1);

        // then: vacation accrued exactly 15.00
        assertThat(salaried.getVacationAccrued()).isEqualByComparingTo("15.00");

        // when: manager works 259 days
        manager.work(259);

        // then: vacation available close to 29.90 within 0.05 tolerance
        assertThat(manager.getVacationAvailable())
            .isCloseTo(new BigDecimal("29.90"), within(new BigDecimal("0.05")));

        // when: manager works 1 more day (total 260)
        manager.work(1);

        // then: vacation accrued exactly 30.00
        assertThat(manager.getVacationAccrued()).isEqualByComparingTo("30.00");
    }

    @ParameterizedTest
    @CsvSource({
        "HOURLY,10",
        "SALARIED,15",
        "MANAGER,30"
    })
    void allEmployeeTypesAccrueProportionally(String type, int fullYearAccrual) {
        // given: an employee of specified type
        Employee e = switch (type) {
            case "HOURLY" -> new HourlyEmployee("H");
            case "SALARIED" -> new SalariedEmployee("S");
            case "MANAGER" -> new Manager("M");
            default -> throw new IllegalArgumentException("Unknown type");
        };

        // when: employee works 130 days
        e.work(130);

        BigDecimal expected = BigDecimal.valueOf(fullYearAccrual)
                .multiply(BigDecimal.valueOf(130))
                .divide(BigDecimal.valueOf(260), 2, RoundingMode.HALF_UP);

        // then: vacation accrued matches expected proportional value
        assertThat(e.getVacationAccrued()).isEqualByComparingTo(expected);
    }

    @Test
    void stressTestConcurrentWorkAndVacation() throws Exception {
        // given: hourly employee and thread pool with latch for concurrency
        HourlyEmployee e = new HourlyEmployee("H");
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(10);
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(10);

        // when: concurrently submit 5 work and 5 vacation tasks
        for (int i = 0; i < 5; i++) {
            pool.submit(() -> { try { e.work(10); } finally { latch.countDown(); } });
            pool.submit(() -> { try { e.takeVacation(BigDecimal.ONE); } catch (Exception ignored) {} finally { latch.countDown(); } });
        }

        // wait for tasks to finish
        //noinspection ResultOfMethodCallIgnored
        latch.await(3, java.util.concurrent.TimeUnit.SECONDS);
        pool.shutdown();

        // then: verify worked days do not exceed max and vacation available is non-negative
        assertThat(e.getWorkedDays()).isLessThanOrEqualTo(260);
        assertThat(e.getVacationAvailable()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -5})
    void workThrowsWhenNegativeDaysProvided(int days) {
        // given: a new salaried employee
        SalariedEmployee salaried = new SalariedEmployee("S");

        // when / then: attempting to work negative days throws exception
        assertThatThrownBy(() -> salaried.work(days))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("days must be >= 0");
    }

    @ParameterizedTest
    @ValueSource(ints = {261})
    void workThrowsWhenTooManyDaysProvided(int days) {
        // given: a new salaried employee
        SalariedEmployee salaried = new SalariedEmployee("S");

        // when / then: attempting to work more than max days throws exception
        assertThatThrownBy(() -> salaried.work(days))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot work more than 260");
    }

    @Test
    void vacationThrowsWhenNegativeAmount() {
        // given: a manager who worked 100 days
        Manager m = new Manager("M");
        m.work(100);

        // when / then: attempting to take negative vacation throws exception
        assertThatThrownBy(() -> m.takeVacation(new BigDecimal("-1.0")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fullYearWorkAccrualIsExactHourly() {
        // given: a new hourly employee
        HourlyEmployee e = new HourlyEmployee("H");

        // when: employee works full 260 days
        e.work(260);

        // then: verify vacation accrued and available is exactly 10.00
        assertThat(e.getVacationAccrued()).isEqualByComparingTo("10.00");
        assertThat(e.getVacationAvailable()).isEqualByComparingTo("10.00");
    }

    @ParameterizedTest
    @CsvSource({
        "HOURLY, 10.0",
        "SALARIED, 15.0",
        "MANAGER, 30.0"
    })
    void fullYearAccrualMatchesExpected(String type, double expectedVacation) {
        // given: an employee of specified type
        Employee e = switch (type) {
            case "HOURLY" -> new HourlyEmployee("H");
            case "SALARIED" -> new SalariedEmployee("S");
            case "MANAGER" -> new Manager("M");
            default -> throw new IllegalArgumentException();
        };

        // when: employee works full 260 days
        e.work(260);

        // then: vacation accrued matches expected full year accrual
        assertThat(e.getVacationAccrued()).isEqualByComparingTo(BigDecimal.valueOf(expectedVacation));
    }

    @ParameterizedTest
    @CsvSource({
        "HOURLY,0.5",
        "SALARIED,1.25"
    })
    void fractionalVacationIsAllowed(String type, double fractionalVacation) {
        // given: an employee of specified type who worked full year
        Employee e = switch (type) {
            case "HOURLY" -> new HourlyEmployee("H");
            case "SALARIED" -> new SalariedEmployee("S");
            default -> throw new IllegalArgumentException();
        };

        e.work(260);

        // when: employee takes fractional vacation amount
        e.takeVacation(BigDecimal.valueOf(fractionalVacation));

        // then: vacation available reduced by fractional amount
        BigDecimal expectedAvailable = e.getVacationAccrued().subtract(BigDecimal.valueOf(fractionalVacation));
        assertThat(e.getVacationAvailable()).isEqualByComparingTo(expectedAvailable);
    }

    @Test
    void workZeroDaysAccruesNothing() {
        // given: a new hourly employee
        Employee e = new HourlyEmployee("Zero");

        // when: employee works 0 days
        e.work(0);

        // then: verify worked days and vacation accrued remain zero
        assertThat(e.getWorkedDays()).isEqualTo(0);
        assertThat(e.getVacationAccrued()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void workExactly260DaysAccruesMax() {
        // given: a new manager employee
        Employee e = new Manager("Max");

        // when: employee works exactly 260 days
        e.work(260);

        // then: verify worked days is 260 and vacation accrued is 30.0
        assertThat(e.getWorkedDays()).isEqualTo(260);
        assertThat(e.getVacationAccrued()).isEqualByComparingTo(BigDecimal.valueOf(30.0));
    }

    @Test
    void vacationBalanceCannotGoNegative() {
        // given: an hourly employee who worked full year
        HourlyEmployee hourly = new HourlyEmployee("Tester");
        hourly.work(260);

        // when / then: taking more vacation than available throws exception with specific message
        assertThatThrownBy(() -> hourly.takeVacation(new BigDecimal("11.00")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Not enough vacation");
    }

    @Test
    void fractionalVacationUsageIsAllowed() {
        // given: a salaried employee who worked full year
        Employee e = new SalariedEmployee("Tester");
        e.work(260);

        // when: employee takes fractional vacation of 14.75 days
        e.takeVacation(BigDecimal.valueOf(14.75));

        // then: vacation available is 0.25 days
        BigDecimal expectedAvailable = BigDecimal.valueOf(0.25);
        assertThat(e.getVacationAvailable()).isEqualByComparingTo(expectedAvailable);
    }
}