package com.financetracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {

    @Test
    void constantsHaveExpectedValues() {
        assertEquals(2, Money.SCALE);
        assertEquals(RoundingMode.HALF_UP, Money.ROUNDING);
        assertEquals(new BigDecimal("0.00"), Money.ZERO);
        assertEquals(2, Money.ZERO.scale());
    }

    @ParameterizedTest(name = "of(BigDecimal {0}) -> {1}")
    @CsvSource({
            "0,       0.00",
            "10,      10.00",
            "12.5,    12.50",
            "1.004,   1.00",
            "1.005,   1.01",
            "-1.004, -1.00",
            "-1.005, -1.01"
    })
    void ofBigDecimalNormalizesAndRoundsHalfUp(String input, String expected) {
        BigDecimal result = Money.of(new BigDecimal(input));

        assertEquals(new BigDecimal(expected), result);
        assertEquals(2, result.scale());
    }

    @Test
    void ofBigDecimalRejectsNull() {
        assertThrows(NullPointerException.class, () -> Money.of((BigDecimal) null));
    }

    @ParameterizedTest(name = "of(String \"{0}\") -> {1}")
    @CsvSource({
            "0,          0.00",
            "42,         42.00",
            "19.9,       19.90",
            "19.99,      19.99",
            "19.995,     20.00",
            "-7.5,      -7.50",
            "9999999.99, 9999999.99"
    })
    void ofStringParsesAndNormalizes(String input, String expected) {
        assertEquals(new BigDecimal(expected), Money.of(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "abc", "£10.00", "12.3.4"})
    void ofStringRejectsInvalidNumbers(String invalid) {
        assertThrows(NumberFormatException.class, () -> Money.of(invalid));
    }

    @Test
    void ofStringRejectsNull() {
        assertThrows(NullPointerException.class, () -> Money.of((String) null));
    }

    @ParameterizedTest(name = "of(double {0}) -> {1}")
    @CsvSource({
            "0.0,     0.00",
            "-0.0,    0.00",
            "0.1,     0.10",
            "0.2,     0.20",
            "0.29,    0.29",
            "19.99,   19.99",
            "-3.2,   -3.20",
            "12.345,  12.35"
    })
    void ofDoubleConvertsCleanlyWithoutBinaryFloatArtifacts(double input, String expected) {
        assertEquals(new BigDecimal(expected), Money.of(input));
    }

    @Test
    void decimalAdditionIsExact() {
        assertEquals(Money.of("0.30"), Money.of(0.1).add(Money.of(0.2)));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void ofDoubleRejectsNonFiniteValues(double nonFinite) {
        assertThrows(NumberFormatException.class, () -> Money.of(nonFinite));
    }

    @ParameterizedTest(name = "toPence({0}) -> {1}")
    @CsvSource({
            "0.00,        0",
            "0.01,        1",
            "0.29,        29",
            "12.50,       1250",
            "-3.20,      -320",
            "12.344,      1234",
            "12.345,      1235",
            "30000000.00, 3000000000"
    })
    void toPenceConvertsToExactWholePence(String amount, long expectedPence) {
        assertEquals(expectedPence, Money.toPence(new BigDecimal(amount)));
    }

    @Test
    void toPenceRejectsNullAndOverflow() {
        assertThrows(NullPointerException.class, () -> Money.toPence(null));
        assertThrows(ArithmeticException.class, () -> Money.toPence(new BigDecimal("1000000000000000000")));
    }

    @ParameterizedTest(name = "fromPence({0}) -> {1}")
    @CsvSource({
            "0,           0.00",
            "1,           0.01",
            "29,          0.29",
            "1250,        12.50",
            "-320,       -3.20",
            "3000000000,  30000000.00"
    })
    void fromPenceConvertsBackToPoundsAndPence(long pence, String expected) {
        BigDecimal result = Money.fromPence(pence);

        assertEquals(new BigDecimal(expected), result);
        assertEquals(2, result.scale());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "0.01", "19.99", "-123.45", "10000000.00"})
    void penceRoundTripPreservesExactValue(String amount) {
        BigDecimal original = Money.of(amount);

        assertEquals(original, Money.fromPence(Money.toPence(original)));
    }

    @ParameterizedTest(name = "format({0}) -> \"{1}\"")
    @CsvSource({
            "0,          £0.00",
            "-0.001,     £0.00",
            "0.05,       £0.05",
            "12.5,       £12.50",
            "12.345,     £12.35",
            "-3.2,      -£3.20",
            "1000000.00, £1000000.00"
    })
    void formatProducesPoundStringWithSign(String amount, String expected) {
        assertEquals(expected, Money.format(new BigDecimal(amount)));
    }

    @Test
    void formatRejectsNull() {
        assertThrows(NullPointerException.class, () -> Money.format(null));
    }
}
