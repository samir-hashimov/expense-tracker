package com.expensetracker.util;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Category {

    FOOD(TransactionType.EXPENSE),
    TRANSPORT(TransactionType.EXPENSE),
    RENT(TransactionType.EXPENSE),
    UTILITIES(TransactionType.EXPENSE),
    HEALTH(TransactionType.EXPENSE),
    EDUCATION(TransactionType.EXPENSE),
    ENTERTAINMENT(TransactionType.EXPENSE),
    SHOPPING(TransactionType.EXPENSE),
    OTHER_EXPENSE(TransactionType.EXPENSE),

    SALARY(TransactionType.INCOME),
    FREELANCE(TransactionType.INCOME),
    GIFT(TransactionType.INCOME),
    OTHER_INCOME(TransactionType.INCOME);

    private final TransactionType type;
}