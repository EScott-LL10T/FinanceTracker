package com.financetracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    private static final String TIMESTAMP = "2026-11-08T19:10:00";

    @Test
    void gettersReturnExpectedValuesForExpense() {
        Transaction t = new Transaction(1, Money.of("10"), "Entertainment", "cinema ticket", TIMESTAMP, TransactionType.EXPENSE);

        assertEquals(1, t.getId());
        assertEquals(Money.of("10.00"), t.getAmount());
        assertEquals("Entertainment", t.getCategory());
        assertEquals("cinema ticket", t.getDescription());
        assertEquals(LocalDateTime.parse(TIMESTAMP), t.getTimeOfTransaction());
        assertEquals(TransactionType.EXPENSE, t.getTransactionType());
    }

    @Test
    void gettersReturnExpectedValuesForIncome() {
        Transaction t = new Transaction(42, Money.of("2500.50"), "Student Loan Payment", "", TIMESTAMP, TransactionType.INCOME);

        assertEquals(42, t.getId());
        assertEquals(Money.of("2500.50"), t.getAmount());
        assertEquals("Student Loan Payment", t.getCategory());
        assertEquals("", t.getDescription());
        assertEquals(TransactionType.INCOME, t.getTransactionType());
    }

    @ParameterizedTest(name = "input={0} -> normalized={1}")
    @CsvSource({
            "0,          0.00",
            "10,         10.00",
            "12.5,       12.50",
            "12.344,     12.34",
            "12.345,     12.35",
            "9999999.99, 9999999.99"
    })
    void amountIsNormalizedToPoundsAndPence(String rawAmount, String expectedAmount) {
        Transaction t = new Transaction(1, new BigDecimal(rawAmount), "Food", "groceries", TIMESTAMP, TransactionType.EXPENSE);

        assertEquals(new BigDecimal(expectedAmount), t.getAmount());
    }

    @Test
    void nullAmountThrowsNullPointerException() {
        assertThrows(NullPointerException.class,
                () -> new Transaction(1, null, "Food", "groceries", TIMESTAMP, TransactionType.EXPENSE));
    }

    @ParameterizedTest(name = "timestamp={0}")
    @CsvSource({
            "2026-01-01T00:00:00",
            "2026-12-31T23:59:59",
            "2026-06-15T14:30:45.123"
    })
    void getTimeOfTransactionParsesValidIsoTimestamps(String isoTimestamp) {
        Transaction t = new Transaction(1, Money.of("5.00"), "Transport", "bus fare", isoTimestamp, TransactionType.EXPENSE);

        assertEquals(LocalDateTime.parse(isoTimestamp), t.getTimeOfTransaction());
    }

    @Test
    void invalidTimestampThrowsDateTimeParseException() {
        Transaction t = new Transaction(1, Money.of("5.00"), "Transport", "bus fare", "29/11/2026", TransactionType.EXPENSE);

        assertThrows(DateTimeParseException.class, t::getTimeOfTransaction);
    }
}
