package com.finsight.dto.request;

import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateTransactionRequest(

        @NotNull(message = "Account ID is required")
        @Positive(message = "Account ID must be positive")
        Long accountId,

        @NotNull(message = "Transaction type is required")
        TransactionType transactionType,

        @NotNull(message = "Category is required")
        TransactionCategory category,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 17, fraction = 2,
                message = "Amount must have at most 17 integer digits and 2 decimal places")
        BigDecimal amount,

        @NotNull(message = "Transaction date is required")
        @PastOrPresent(message = "Transaction date cannot be in the future")
        LocalDate transactionDate,

        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description

) {}