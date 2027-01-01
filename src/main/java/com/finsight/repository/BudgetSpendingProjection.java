package com.finsight.repository;

import com.finsight.enums.TransactionCategory;

import java.math.BigDecimal;

public interface BudgetSpendingProjection {

    TransactionCategory getCategory();

    String getCurrency();

    BigDecimal getSpentAmount();
}