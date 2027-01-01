package com.finsight.dto.response;

import com.finsight.enums.TransactionCategory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BudgetResponse(
        Long id,
        TransactionCategory category,
        BigDecimal amountLimit,
        int year,
        int month,
        String currency,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}