package com.expensetracker.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record MonthlySummaryResponse(
        int year,
        int month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        List<CategoryTotalResponse> expensesByCategory,
        List<CategoryTotalResponse> incomesByCategory
) {
}