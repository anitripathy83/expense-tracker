package com.expensetracker.service;

import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.exception.ExpenseNotFoundException;
import com.expensetracker.model.Expense;
import com.expensetracker.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    // Get all expenses
    public List<Expense> getAllExpenses() {
        return expenseRepository.findAll();
    }

    // Get expense by ID
    public Expense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    // Get expenses by category
    public List<Expense> getExpensesByCategory(String category) {
        return expenseRepository.findByCategory(category);
    }

    // Get expenses by date range
    public List<Expense> getExpensesByDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
        return expenseRepository.findByDateBetween(startDate, endDate);
    }

    // Get expenses by category and date range
    public List<Expense> getExpensesByCategoryAndDateRange(String category, LocalDate startDate, LocalDate endDate) {
        return expenseRepository.findByCategoryAndDateBetween(category, startDate, endDate);
    }

    // Create new expense
    public Expense createExpense(ExpenseRequest request) {
        Expense expense = new Expense();
        apply(request, expense);
        return expenseRepository.save(expense);
    }

    // Update expense
    public Expense updateExpense(Long id, ExpenseRequest request) {
        Expense existing = getExpenseById(id);
        apply(request, existing);
        return expenseRepository.save(existing);
    }

    // Delete expense
    public void deleteExpense(Long id) {
        expenseRepository.delete(getExpenseById(id));
    }

    // Get total expenses
    public BigDecimal getTotalExpenses() {
        BigDecimal total = expenseRepository.getTotalExpenses();
        return total != null ? total : BigDecimal.ZERO;
    }

    // Get total by category (for summary/chart), biggest first
    public Map<String, BigDecimal> getTotalByCategory() {
        Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();
        for (Object[] row : expenseRepository.getTotalByCategory()) {
            categoryTotals.put((String) row[0], (BigDecimal) row[1]);
        }
        return categoryTotals;
    }

    private void apply(ExpenseRequest request, Expense expense) {
        expense.setTitle(request.title().strip());
        // Validation allows at most 2 decimals, so this only pads (5 -> 5.00)
        expense.setAmount(request.amount().setScale(2, RoundingMode.UNNECESSARY));
        expense.setCategory(request.category().strip());
        expense.setDate(request.date());
        expense.setDescription(request.description());
    }
}
