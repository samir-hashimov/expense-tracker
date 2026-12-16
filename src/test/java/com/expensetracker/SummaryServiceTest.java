package com.expensetracker;

import com.expensetracker.dao.repository.TransactionRepository;
import com.expensetracker.dto.response.CategoryTotalResponse;
import com.expensetracker.dto.response.DashboardResponse;
import com.expensetracker.dto.response.MonthlySummaryResponse;
import com.expensetracker.dto.response.MonthlyTotalResponse;

import com.expensetracker.mapper.TransactionMapper;

import com.expensetracker.service.SummaryService;
import com.expensetracker.util.Category;
import com.expensetracker.util.TransactionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    private static final long USER_ID = 1L;

    @Mock
    private TransactionRepository repository;
    @Mock
    private TransactionMapper mapper;

    @InjectMocks
    private SummaryService service;

    @BeforeEach
    void setUp() {
        TestAuth.loginAs(USER_ID);
    }

    @AfterEach
    void tearDown() {
        TestAuth.clear();
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    @Test
    void dashboard_balanceIsIncomeMinusExpense() {
        when(repository.sumByType(USER_ID, TransactionType.INCOME)).thenReturn(new BigDecimal("1500.00"));
        when(repository.sumByType(USER_ID, TransactionType.EXPENSE)).thenReturn(new BigDecimal("400.50"));
        when(repository.findTop5ByUserIdOrderByDateDescIdDesc(USER_ID)).thenReturn(List.of());

        DashboardResponse dashboard = service.getDashboard();

        assertMoney("1500.00", dashboard.totalIncome());
        assertMoney("400.50", dashboard.totalExpense());
        assertMoney("1099.50", dashboard.balance());
        assertTrue(dashboard.recentTransactions().isEmpty());
    }

    @Test
    void dashboard_balanceCanBeNegative() {
        when(repository.sumByType(USER_ID, TransactionType.INCOME)).thenReturn(BigDecimal.ZERO);
        when(repository.sumByType(USER_ID, TransactionType.EXPENSE)).thenReturn(new BigDecimal("30.00"));
        when(repository.findTop5ByUserIdOrderByDateDescIdDesc(USER_ID)).thenReturn(List.of());

        assertMoney("-30.00", service.getDashboard().balance());
    }

    @Test
    void monthly_usesFirstAndLastDayOfTheMonth() {
        LocalDate start = LocalDate.of(2026, 2, 1);
        LocalDate end = LocalDate.of(2026, 2, 28);
        List<CategoryTotalResponse> expenses = List.of(
                new CategoryTotalResponse(Category.FOOD, new BigDecimal("120.00")));

        when(repository.sumByTypeAndDateBetween(USER_ID, TransactionType.INCOME, start, end))
                .thenReturn(new BigDecimal("1000.00"));
        when(repository.sumByTypeAndDateBetween(USER_ID, TransactionType.EXPENSE, start, end))
                .thenReturn(new BigDecimal("120.00"));
        when(repository.sumGroupedByCategory(USER_ID, TransactionType.EXPENSE, start, end))
                .thenReturn(expenses);
        when(repository.sumGroupedByCategory(USER_ID, TransactionType.INCOME, start, end))
                .thenReturn(List.of());

        MonthlySummaryResponse summary = service.getMonthly(2026, 2);

        assertEquals(2026, summary.year());
        assertEquals(2, summary.month());
        assertMoney("880.00", summary.balance());
        assertEquals(expenses, summary.expensesByCategory());
    }

    @Test
    void yearly_alwaysReturnsTwelveMonths_withZerosForEmptyOnes() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{3, TransactionType.EXPENSE, new BigDecimal("50.00")});
        rows.add(new Object[]{3, TransactionType.INCOME, new BigDecimal("200.00")});

        when(repository.sumGroupedByMonthAndType(USER_ID,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))).thenReturn(rows);

        List<MonthlyTotalResponse> result = service.getYearly(2026);

        assertEquals(12, result.size());

        MonthlyTotalResponse march = result.get(2);
        assertEquals(3, march.month());
        assertMoney("200.00", march.totalIncome());
        assertMoney("50.00", march.totalExpense());
        assertMoney("150.00", march.balance());

        MonthlyTotalResponse january = result.get(0);
        assertMoney("0", january.totalIncome());
        assertMoney("0", january.totalExpense());
    }
}