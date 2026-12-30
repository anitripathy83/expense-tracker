package com.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * What a client may send when creating or updating an expense.
 * Has no id on purpose: the id comes from the database or the URL, so a
 * create request can never overwrite an existing expense.
 */
public record ExpenseRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 255, message = "Title must be at most 255 characters")
        String title,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 10, fraction = 2,
                message = "Amount must have at most 10 digits and 2 decimal places")
        BigDecimal amount,

        @NotBlank(message = "Category is required")
        @Size(max = 255, message = "Category must be at most 255 characters")
        String category,

        @NotNull(message = "Date is required")
        LocalDate date,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description
) {}
