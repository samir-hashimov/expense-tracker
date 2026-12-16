package com.expensetracker.dto.response;

import com.expensetracker.util.Category;
import com.expensetracker.util.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        TransactionType type,
        Category category,
        BigDecimal amount,
        String description,
        LocalDate date,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}