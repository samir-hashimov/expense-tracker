package com.expensetracker;


import com.expensetracker.dto.request.TransactionRequest;
import com.expensetracker.util.Category;
import com.expensetracker.util.TransactionType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private TransactionRequest validRequest() {
        TransactionRequest r = new TransactionRequest();
        r.setType(TransactionType.EXPENSE);
        r.setCategory(Category.FOOD);
        r.setAmount(new BigDecimal("25.50"));
        r.setDescription("Lunch");
        r.setDate(LocalDate.now());
        return r;
    }

    private Set<String> messages(TransactionRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    @Test
    void validRequest_hasNoViolations() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void emptyRequest_reportsAllRequiredFields() {
        Set<String> messages = messages(new TransactionRequest());

        assertTrue(messages.contains("Transaction type is required"));
        assertTrue(messages.contains("Category is required"));
        assertTrue(messages.contains("Amount is required"));
        assertTrue(messages.contains("Date is required"));
    }

    @Test
    void incomeCategoryWithExpenseType_isRejected() {
        TransactionRequest r = validRequest();
        r.setCategory(Category.SALARY);

        assertTrue(messages(r).contains("Category does not match the transaction type"));
    }

    @Test
    void zeroAmount_isRejected() {
        TransactionRequest r = validRequest();
        r.setAmount(BigDecimal.ZERO);

        assertTrue(messages(r).contains("Amount must be at least 0.01"));
    }

    @Test
    void negativeAmount_isRejected() {
        TransactionRequest r = validRequest();
        r.setAmount(new BigDecimal("-5"));

        assertTrue(messages(r).contains("Amount must be at least 0.01"));
    }

    @Test
    void futureDate_isRejected() {
        TransactionRequest r = validRequest();
        r.setDate(LocalDate.now().plusDays(1));

        assertTrue(messages(r).contains("Date cannot be in the future"));
    }

    @Test
    void tooLongDescription_isRejected() {
        TransactionRequest r = validRequest();
        r.setDescription("x".repeat(256));

        assertTrue(messages(r).contains("Description must not exceed 255 characters"));
    }
}