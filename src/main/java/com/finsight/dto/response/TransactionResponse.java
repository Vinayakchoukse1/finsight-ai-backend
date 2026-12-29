package com.finsight.dto.response;

import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        Long accountId,
        String accountName,
        TransactionType transactionType,
        TransactionCategory category,
        BigDecimal amount,
        String currency,
        String description,
        LocalDate transactionDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
