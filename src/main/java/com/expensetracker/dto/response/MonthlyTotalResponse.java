package com.expensetracker.dto.response;

import java.math.BigDecimal;

public record MonthlyTotalResponse(
        int month,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance
) {
}