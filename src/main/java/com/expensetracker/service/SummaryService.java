package com.expensetracker.service;

import com.expensetracker.dao.repository.TransactionRepository;
import com.expensetracker.dto.response.CategoryTotalResponse;
import com.expensetracker.dto.response.DashboardResponse;
import com.expensetracker.dto.response.MonthlySummaryResponse;
import com.expensetracker.dto.response.MonthlyTotalResponse;
import com.expensetracker.dto.response.TransactionResponse;

import com.expensetracker.mapper.TransactionMapper;
import com.expensetracker.util.SecurityUtils;
import com.expensetracker.util.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SummaryService {

    private final TransactionRepository repository;
    private final TransactionMapper mapper;

    public DashboardResponse getDashboard() {
        Long userId = SecurityUtils.getCurrentUserId();

        BigDecimal income = repository.sumByType(userId, TransactionType.INCOME);
        BigDecimal expense = repository.sumByType(userId, TransactionType.EXPENSE);

        List<TransactionResponse> recent = repository.findTop5ByUserIdOrderByDateDescIdDesc(userId)
                .stream()
                .map(mapper::toResponse)
                .toList();

        return new DashboardResponse(income, expense, income.subtract(expense), recent);
    }

    public MonthlySummaryResponse getMonthly(int year, int month) {
        Long userId = SecurityUtils.getCurrentUserId();

        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        BigDecimal income = repository.sumByTypeAndDateBetween(userId, TransactionType.INCOME, start, end);
        BigDecimal expense = repository.sumByTypeAndDateBetween(userId, TransactionType.EXPENSE, start, end);

        List<CategoryTotalResponse> expensesByCategory =
                repository.sumGroupedByCategory(userId, TransactionType.EXPENSE, start, end);
        List<CategoryTotalResponse> incomesByCategory =
                repository.sumGroupedByCategory(userId, TransactionType.INCOME, start, end);

        return new MonthlySummaryResponse(
                year, month, income, expense, income.subtract(expense),
                expensesByCategory, incomesByCategory);
    }

    public List<MonthlyTotalResponse> getYearly(int year) {
        Long userId = SecurityUtils.getCurrentUserId();

        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);

        Map<Integer, Map<TransactionType, BigDecimal>> data = new HashMap<>();
        for (Object[] row : repository.sumGroupedByMonthAndType(userId, start, end)) {
            int month = ((Number) row[0]).intValue();
            TransactionType type = (TransactionType) row[1];
            BigDecimal sum = (BigDecimal) row[2];
            data.computeIfAbsent(month, m -> new EnumMap<>(TransactionType.class)).put(type, sum);
        }

        return IntStream.rangeClosed(1, 12)
                .mapToObj(month -> {
                    Map<TransactionType, BigDecimal> m = data.getOrDefault(month, Map.of());
                    BigDecimal income = m.getOrDefault(TransactionType.INCOME, BigDecimal.ZERO);
                    BigDecimal expense = m.getOrDefault(TransactionType.EXPENSE, BigDecimal.ZERO);
                    return new MonthlyTotalResponse(month, income, expense, income.subtract(expense));
                })
                .toList();
    }
}