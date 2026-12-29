
package com.finsight.dto.request;

import com.finsight.enums.AccountType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateAccountRequest(

        @NotBlank(message = "Account name is required")
        @Size(max = 100, message = "Account name cannot exceed 100 characters")
        String accountName,

        @NotNull(message = "Account type is required")
        AccountType accountType,

        @Size(max = 100, message = "Institution name cannot exceed 100 characters")
        String institutionName,

        @NotNull(message = "Current balance is required")
        @DecimalMin(value = "0.00", message = "Balance cannot be negative")
        @Digits(integer = 17, fraction = 2,
                message = "Balance must have at most 17 integer digits and 2 decimal places")
        BigDecimal currentBalance,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "[A-Z]{3}",
                message = "Currency must be a 3-letter uppercase code")
        String currency

) {}
