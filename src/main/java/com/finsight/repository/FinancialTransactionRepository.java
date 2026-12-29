package com.finsight.repository;

import com.finsight.entity.FinancialTransaction;
import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


import com.finsight.enums.TransactionType;

public interface FinancialTransactionRepository
        extends JpaRepository<FinancialTransaction, Long> {

    Optional<FinancialTransaction> findByIdAndUserId(
            Long id,
            Long userId
    );

    @Query("""
        SELECT t
        FROM FinancialTransaction t
        WHERE t.user.id = :userId
          AND (:type IS NULL OR t.transactionType = :type)
          AND (:category IS NULL OR t.category = :category)
          AND (:accountId IS NULL OR t.account.id = :accountId)
          AND t.transactionDate >= COALESCE(:startDate, t.transactionDate)
          AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
        ORDER BY t.transactionDate DESC, t.id DESC
        """)
    List<FinancialTransaction> findTransactions(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("category") TransactionCategory category,
            @Param("accountId") Long accountId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // 1. Calculate income or expense total
    @Query("""
    SELECT COALESCE(SUM(t.amount), 0)
    FROM FinancialTransaction t
    WHERE t.user.id = :userId
      AND t.transactionType = :type
      AND t.transactionDate >= COALESCE(:startDate, t.transactionDate)
      AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
    """)
    BigDecimal calculateTotal(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // 2. Count transactions within a date range
    @Query("""
    SELECT COUNT(t.id)
    FROM FinancialTransaction t
    WHERE t.user.id = :userId
      AND t.transactionDate >= COALESCE(:startDate, t.transactionDate)
      AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
    """)
    Long countTransactions(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );


    // 3. Group transactions by category
    @Query("""
    SELECT
        t.category AS category,
        SUM(t.amount) AS totalAmount,
        COUNT(t.id) AS transactionCount
    FROM FinancialTransaction t
    WHERE t.user.id = :userId
      AND t.transactionType = :type
      AND t.transactionDate >= COALESCE(:startDate, t.transactionDate)
      AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
    GROUP BY t.category
    ORDER BY SUM(t.amount) DESC
    """)
    List<CategoryAnalyticsProjection> calculateCategoryBreakdown(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = """
    SELECT
        CAST(EXTRACT(MONTH FROM transaction_date) AS INTEGER)
            AS "monthNumber",

        COALESCE(
            SUM(CASE
                WHEN transaction_type = 'INCOME'
                THEN amount ELSE 0
            END), 0
        ) AS "totalIncome",

        COALESCE(
            SUM(CASE
                WHEN transaction_type = 'EXPENSE'
                THEN amount ELSE 0
            END), 0
        ) AS "totalExpense"

    FROM financial_transactions
    WHERE user_id = :userId
      AND EXTRACT(YEAR FROM transaction_date) = :year

    GROUP BY EXTRACT(MONTH FROM transaction_date)
    ORDER BY EXTRACT(MONTH FROM transaction_date)
    """, nativeQuery = true)
    List<MonthlyAnalyticsProjection> calculateMonthlyAnalytics(
            @Param("userId") Long userId,
            @Param("year") Integer year
    );
}