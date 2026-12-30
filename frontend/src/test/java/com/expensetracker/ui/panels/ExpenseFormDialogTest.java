package com.expensetracker.ui.panels;

import com.expensetracker.ui.models.Expense;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseFormDialogTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"12|12", "12.5|12.5", "12.50|12.50", "12,50|12.50", "0.01|0.01"})
    void acceptsDotOrCommaDecimals(String text, BigDecimal expected) {
        assertEquals(expected, ExpenseFormDialog.parseAmount(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "0.00", "-5", "abc", "NaN", "Infinity", "1.005", "1,250", "1,250.00", "12345678901"})
    void refusesInvalidOrAmbiguousAmounts(String text) {
        assertNull(ExpenseFormDialog.parseAmount(text));
    }

    @Test
    void keepsACategoryThatIsNotInTheStandardList() {
        Expense gift = new Expense("Gift", new BigDecimal("20.00"), "Travel", "2026-12-02", "");
        assertTrue(ExpenseFormDialog.categoriesFor(gift).contains("Travel"));
    }

    @Test
    void doesNotDuplicateStandardCategories() {
        List<String> standard = ExpenseFormDialog.categoriesFor(null);
        Expense food = new Expense("Lunch", new BigDecimal("5.00"), "Food", "2026-12-02", "");
        assertEquals(standard, ExpenseFormDialog.categoriesFor(food));
    }
}
