
package com.finsight.dto.response;

import com.finsight.enums.TransactionCategory;

import java.math.BigDecimal;
import java.util.List;

public record CategoryAnalyticsResponse(

        BigDecimal totalAmount,

        List<CategoryData> categories

) {

    public record CategoryData(

            TransactionCategory category,

            BigDecimal amount,

            Long transactionCount,

            BigDecimal percentage

    ) {
    }
}
