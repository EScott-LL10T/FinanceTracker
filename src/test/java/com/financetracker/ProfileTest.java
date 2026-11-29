package com.financetracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.*;

class ProfileTest {

    private static final String CREATED_AT = "2026-11-08T19:10:00";

    private Profile employedProfile(String salary) {
        return new Profile("Elliot", "Employed", Money.ZERO, Money.of(salary), CREATED_AT, 1);
    }

    private Profile studentProfile(String salary) {
        return new Profile("Elliot", "Student", Money.ZERO, Money.of(salary), CREATED_AT, 2);
    }

    @Test
    void gettersReturnExpectedValuesForStudent() {
        Profile profile = new Profile("Elliot", "Student", Money.of("0"), Money.of("4000"), CREATED_AT, 1);

        assertEquals(1, profile.getId());
        assertEquals("Elliot", profile.getName());
        assertEquals("Student", profile.getRole());
        assertTrue(profile.isStudent());
        assertEquals(Money.of("0.00"), profile.getDebt());
        assertEquals(Money.of("4000.00"), profile.getSalary());
        assertEquals(LocalDateTime.parse(CREATED_AT), profile.getTimeOfAccountCreation());
    }

    @Test
    void gettersReturnExpectedValuesForEmployed() {
        Profile profile = new Profile("Alex", "Employed", Money.of("1500.5"), Money.of("35000.75"), CREATED_AT, 7);

        assertEquals(7, profile.getId());
        assertEquals("Alex", profile.getName());
        assertEquals("Employed", profile.getRole());
        assertFalse(profile.isStudent());
        assertEquals(Money.of("1500.50"), profile.getDebt());
        assertEquals(Money.of("35000.75"), profile.getSalary());
    }

    @Test
    void debtAndSalaryAreNormalizedToTwoDecimalPlaces() {
        Profile profile = new Profile("Elliot", "Employed", new BigDecimal("123.456"), new BigDecimal("50000.004"), CREATED_AT, 1);

        assertEquals(new BigDecimal("123.46"), profile.getDebt());
        assertEquals(new BigDecimal("50000.00"), profile.getSalary());
    }

    @Test
    void nullDebtOrSalaryThrowsNullPointerException() {
        assertThrows(NullPointerException.class,
                () -> new Profile("Elliot", "Employed", null, Money.of("30000"), CREATED_AT, 1));
        assertThrows(NullPointerException.class,
                () -> new Profile("Elliot", "Employed", Money.ZERO, null, CREATED_AT, 1));
    }

    @Test
    void invalidAccountCreationTimestampThrowsOnParse() {
        Profile profile = new Profile("Elliot", "Student", Money.ZERO, Money.ZERO, "not-a-timestamp", 1);

        assertThrows(DateTimeParseException.class, profile::getTimeOfAccountCreation);
    }

    @ParameterizedTest(name = "role={0}, salary=£{1} -> annual tax=£{2}")
    @CsvSource({
            // Students pay no income tax regardless of amount
            "Student,  0.00,      0.00",
            "Student,  12570.00,  0.00",
            "Student,  60000.00,  0.00",
            "Student,  150000.00, 0.00",
            // Employed: at or below personal allowance (£12,570)
            "Employed, 0.00,      0.00",
            "Employed, 10000.00,  0.00",
            "Employed, 12570.00,  0.00",
            // Basic rate (20% up to £50,270)
            "Employed, 20000.00,  1486.00",
            "Employed, 50270.00,  7540.00",
            // Higher rate (40% up to £100,000 before allowance taper)
            "Employed, 60000.00,  11432.00",
            "Employed, 100000.00, 27432.00",
            // Personal allowance taper (£100,000 to £125,140)
            "Employed, 110000.00, 33432.00",
            "Employed, 125140.00, 42516.00",
            // Additional rate (45% over £125,140)
            "Employed, 125141.00, 42516.45",
            "Employed, 150000.00, 53703.00"
    })
    void calculateAnnualTaxAcrossAllBands(String role, String salary, String expectedTax) {
        Profile profile = new Profile("Elliot", role, Money.ZERO, Money.of(salary), CREATED_AT, 1);

        assertEquals(Money.of(expectedTax), profile.calculateAnnualTax());
    }

    @ParameterizedTest(name = "role={0}, salary=£{1} -> effective tax rate")
    @CsvSource({
            "Student,  50270.00,  0.0",
            "Employed, 0.00,      0.0",
            "Employed, 12570.00,  0.0",
            "Employed, 50270.00,  0.1499900537099662",
            "Employed, 125140.00, 0.3397474828192424",
            "Employed, 150000.00, 0.35802"
    })
    void calculateTaxReturnsEffectiveRate(String role, String salary, double expectedRate) {
        Profile profile = new Profile("Elliot", role, Money.ZERO, Money.of(salary), CREATED_AT, 1);

        assertEquals(expectedRate, profile.calculateTax(), 1e-9);
    }

    @ParameterizedTest(name = "role={0}, salary=£{1} -> annual NI=£{2}")
    @CsvSource({
            // Students pay no NI
            "Student,  0.00,      0.00",
            "Student,  50270.00,  0.00",
            // Employed: at or below primary threshold (£12,570)
            "Employed, 0.00,      0.00",
            "Employed, 12570.00,  0.00",
            // Main rate (8% from £12,570 to £50,270)
            "Employed, 30000.00,  1394.40",
            "Employed, 50270.00,  3016.00",
            // Upper rate (2% above £50,270)
            "Employed, 60270.00,  3216.00",
            "Employed, 125140.00, 4513.40"
    })
    void calculateAnnualNationalInsuranceAcrossAllBands(String role, String salary, String expectedNi) {
        Profile profile = new Profile("Elliot", role, Money.ZERO, Money.of(salary), CREATED_AT, 1);

        assertEquals(Money.of(expectedNi), profile.calculateAnnualNationalInsurance());
    }

    @ParameterizedTest(name = "role={0}, salary=£{1} -> effective NI rate")
    @CsvSource({
            "Student,  50270.00,  0.0",
            "Employed, 0.00,      0.0",
            "Employed, 12570.00,  0.0",
            "Employed, 50270.00,  0.05999602148398647",
            "Employed, 125140.00, 0.036066805178200415"
    })
    void calculateNationalInsuranceReturnsEffectiveRate(String role, String salary, double expectedRate) {
        Profile profile = new Profile("Elliot", role, Money.ZERO, Money.of(salary), CREATED_AT, 1);

        assertEquals(expectedRate, profile.calculateNationalInsurance(), 1e-9);
    }

    @Test
    void zeroSalaryDoesNotCauseDivisionByZero() {
        Profile zeroEmployed = employedProfile("0");
        Profile zeroStudent = studentProfile("0");

        assertEquals(0.0, zeroEmployed.calculateTax());
        assertEquals(0.0, zeroEmployed.calculateNationalInsurance());
        assertEquals(0.0, zeroStudent.calculateTax());
        assertEquals(0.0, zeroStudent.calculateNationalInsurance());
    }
}
