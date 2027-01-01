package com.finsight.dto.request;

import com.finsight.enums.TransactionCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CreateBudgetRequest(

        @NotNull(message = "Category is required")
        TransactionCategory category,

        @NotNull(message = "Budget limit is required")
        @DecimalMin(value = "0.01", message = "Budget limit must be greater than zero")
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Budget limit must have at most 17 integer digits and 2 decimal places"
        )
        BigDecimal amountLimit,

        @Min(value = 1900, message = "Year must be 1900 or later")
        @Max(value = 9999, message = "Year must be 9999 or earlier")
        int year,

        @Min(value = 1, message = "Month must be between 1 and 12")
        @Max(value = 12, message = "Month must be between 1 and 12")
        int month,

        @NotBlank(message = "Currency is required")
        @Pattern(
                regexp = "[A-Z]{3}",
                message = "Currency must be a 3-letter uppercase code"
        )
        String currency

) {}