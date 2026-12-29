package com.finsight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AnalyticsSummaryResponse(
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal netCashFlow,
        Long transactionCount
) {
}