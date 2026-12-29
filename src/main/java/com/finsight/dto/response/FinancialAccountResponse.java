
package com.finsight.dto.response;

import com.finsight.enums.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FinancialAccountResponse(

        Long id,
        String accountName,
        AccountType accountType,
        String institutionName,
        BigDecimal currentBalance,
        String currency,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

}
