package com.expensetracker.controller;

import com.expensetracker.dto.response.ApiResult;
import com.expensetracker.dto.response.DashboardResponse;
import com.expensetracker.dto.response.MonthlySummaryResponse;
import com.expensetracker.dto.response.MonthlyTotalResponse;
import com.expensetracker.service.SummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/summary")
@RequiredArgsConstructor
@Validated
@Tag(name = "Summary", description = "Dashboard and monthly summaries")
public class SummaryController {

    private final SummaryService service;

    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard data",
            description = "Total income, expense, balance, and last 5 transactions")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Success")
    })
    public ResponseEntity<ApiResult<DashboardResponse>> getDashboard() {
        return ResponseEntity.ok(
                ApiResult.success("Dashboard fetched successfully", service.getDashboard()));
    }

    @GetMapping("/monthly")
    @Operation(summary = "Monthly summary",
            description = "Income, expense, balance, and category totals for the selected month. "
                    + "Defaults to the current month if no parameters are provided.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Success"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid year or month")
    })
    public ResponseEntity<ApiResult<MonthlySummaryResponse>> getMonthly(
            @Parameter(description = "Year, e.g., 2026")
            @RequestParam(required = false)
            @Min(value = 2000, message = "Year must be at least 2000")
            @Max(value = 2100, message = "Year must not exceed 2100") Integer year,
            @Parameter(description = "Month (1-12)")
            @RequestParam(required = false)
            @Min(value = 1, message = "Month must be between 1 and 12")
            @Max(value = 12, message = "Month must be between 1 and 12") Integer month) {

        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();

        return ResponseEntity.ok(
                ApiResult.success("Monthly summary fetched successfully", service.getMonthly(y, m)));
    }

    @GetMapping("/yearly")
    @Operation(summary = "Yearly monthly comparison",
            description = "Income and expense across all 12 months of the selected year (for bar chart)")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Success"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid year")
    })
    public ResponseEntity<ApiResult<List<MonthlyTotalResponse>>> getYearly(
            @Parameter(description = "Year, e.g., 2026")
            @RequestParam(required = false)
            @Min(value = 2000, message = "Year must be at least 2000")
            @Max(value = 2100, message = "Year must not exceed 2100") Integer year) {

        int y = year != null ? year : LocalDate.now().getYear();
        return ResponseEntity.ok(
                ApiResult.success("Yearly summary fetched successfully", service.getYearly(y)));
    }
}