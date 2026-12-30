package com.expensetracker.repository;

import com.expensetracker.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // Find all expenses by category
    List<Expense> findByCategory(String category);

    // Find expenses in a date range
    List<Expense> findByDateBetween(LocalDate startDate, LocalDate endDate);

    // Find expenses by category and date range
    List<Expense> findByCategoryAndDateBetween(String category, LocalDate startDate, LocalDate endDate);

    // Sum of all expenses
    @Query("SELECT SUM(e.amount) FROM Expense e")
    Double getTotalExpenses();

    // Sum by category
    @Query("SELECT e.category, SUM(e.amount) FROM Expense e GROUP BY e.category")
    List<Object[]> getTotalByCategory();
}
