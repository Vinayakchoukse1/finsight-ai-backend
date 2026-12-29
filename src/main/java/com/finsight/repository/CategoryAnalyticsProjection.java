package com.finsight.repository;

import com.finsight.enums.TransactionCategory;

import java.math.BigDecimal;

public interface CategoryAnalyticsProjection {

    TransactionCategory getCategory();

    BigDecimal getTotalAmount();

    Long getTransactionCount();
}