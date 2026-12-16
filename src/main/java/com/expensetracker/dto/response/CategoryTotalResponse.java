package com.expensetracker.dto.response;


import com.expensetracker.util.Category;

import java.math.BigDecimal;

public record CategoryTotalResponse(
        Category category,
        BigDecimal total
) {
}