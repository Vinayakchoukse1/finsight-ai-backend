package com.finsight.repository;

import java.math.BigDecimal;

public interface MonthlyAnalyticsProjection {

    Integer getMonthNumber();

    BigDecimal getTotalIncome();

    BigDecimal getTotalExpense();
}