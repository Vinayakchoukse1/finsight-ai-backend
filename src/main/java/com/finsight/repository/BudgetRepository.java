package com.finsight.repository;

import com.finsight.entity.Budget;
import com.finsight.enums.TransactionCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.finsight.enums.TransactionType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findAllByUserIdAndYearAndMonthOrderByCategoryAsc(
            Long userId,
            int year,
            int month
    );

    Optional<Budget> findByIdAndUserId(Long budgetId, Long userId);

    boolean existsByUserIdAndCategoryAndYearAndMonthAndCurrencyIgnoreCase(
            Long userId,
            TransactionCategory category,
            int year,
            int month,
            String currency
    );

    boolean existsByUserIdAndCategoryAndYearAndMonthAndCurrencyIgnoreCaseAndIdNot(
            Long userId,
            TransactionCategory category,
            int year,
            int month,
            String currency,
            Long budgetId
    );

    @Query("""
        SELECT
            t.category AS category,
            t.account.currency AS currency,
            SUM(t.amount) AS spentAmount
        FROM FinancialTransaction t
        WHERE t.user.id = :userId
          AND t.transactionType = :type
          AND t.transactionDate >= :startDate
          AND t.transactionDate < :endDateExclusive
        GROUP BY t.category, t.account.currency
        """)
    List<BudgetSpendingProjection> calculateSpendingByCategoryAndCurrency(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDateExclusive") LocalDate endDateExclusive
    );
}