package com.finsight.dto.response;

import com.finsight.enums.TransactionCategory;

import java.math.BigDecimal;

public record BudgetProgressResponse(
        Long id,
        TransactionCategory category,
        int year,
        int month,
        String currency,
        BigDecimal amountLimit,
        BigDecimal spentAmount,
        BigDecimal remainingAmount,
        BigDecimal percentUsed,
        boolean overLimit
) {}