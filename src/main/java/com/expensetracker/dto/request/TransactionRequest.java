package com.expensetracker.dto.request;

import com.expensetracker.util.Category;
import com.expensetracker.util.TransactionType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Schema(description = "Request to create/update an income or expense transaction")
public class TransactionRequest {

    @NotNull(message = "Transaction type is required")
    @Schema(example = "EXPENSE")
    private TransactionType type;

    @NotNull(message = "Category is required")
    @Schema(example = "FOOD")
    private Category category;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
    @Digits(integer = 10, fraction = 2, message = "Amount must have up to 10 integer and 2 fraction digits")
    @Schema(example = "25.50")
    private BigDecimal amount;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    @Schema(example = "Lunch at restaurant")
    private String description;

    @NotNull(message = "Date is required")
    @PastOrPresent(message = "Date cannot be in the future")
    @Schema(example = "2026-12-07")
    private LocalDate date;

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "Category does not match the transaction type")
    public boolean isCategoryValidForType() {
        if (type == null || category == null) {
            return true;
        }
        return category.getType() == type;
    }
}