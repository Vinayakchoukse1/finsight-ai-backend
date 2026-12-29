package com.finsight.dto;

import java.math.BigDecimal;
import java.util.List;

public record MonthlyAnalyticsResponse(
        Integer year,
        List<MonthlyData> months
) {

    public record MonthlyData(
            Integer month,
            String monthName,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal netCashFlow
    ) {
    }
}