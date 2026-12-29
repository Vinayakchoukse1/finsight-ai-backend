package com.finsight.service;

import com.finsight.dto.AnalyticsSummaryResponse;
import com.finsight.dto.response.CategoryAnalyticsResponse;
import com.finsight.dto.MonthlyAnalyticsResponse;
import com.finsight.enums.TransactionType;
import com.finsight.entity.User;
import com.finsight.repository.CategoryAnalyticsProjection;
import com.finsight.repository.FinancialTransactionRepository;
import com.finsight.repository.MonthlyAnalyticsProjection;
import com.finsight.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final FinancialTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            FinancialTransactionRepository transactionRepository,
            UserRepository userRepository) {

        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // Get authenticated user
    private User getAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("User is not authenticated");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }


    // 1. Financial summary
    public AnalyticsSummaryResponse getSummary(
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        User user = getAuthenticatedUser();

        BigDecimal totalIncome =
                transactionRepository.calculateTotal(
                        user.getId(),
                        TransactionType.INCOME,
                        startDate,
                        endDate
                );

        BigDecimal totalExpense =
                transactionRepository.calculateTotal(
                        user.getId(),
                        TransactionType.EXPENSE,
                        startDate,
                        endDate
                );

        Long transactionCount =
                transactionRepository.countTransactions(
                        user.getId(),
                        startDate,
                        endDate
                );

        BigDecimal netCashFlow =
                totalIncome.subtract(totalExpense);

        return new AnalyticsSummaryResponse(
                startDate,
                endDate,
                totalIncome,
                totalExpense,
                netCashFlow,
                transactionCount
        );
    }


    // 2. Monthly analytics
    public MonthlyAnalyticsResponse getMonthlyAnalytics(Integer year) {

        if (year == null || year < 1900 || year > 9999) {
            throw new IllegalArgumentException("Invalid year");
        }

        User user = getAuthenticatedUser();

        List<MonthlyAnalyticsProjection> results =
                transactionRepository.calculateMonthlyAnalytics(
                        user.getId(),
                        year
                );

        Map<Integer, MonthlyAnalyticsProjection> monthlyMap =
                new HashMap<>();

        for (MonthlyAnalyticsProjection result : results) {
            monthlyMap.put(result.getMonthNumber(), result);
        }

        List<MonthlyAnalyticsResponse.MonthlyData> months =
                new ArrayList<>();

        for (int month = 1; month <= 12; month++) {

            MonthlyAnalyticsProjection result = monthlyMap.get(month);

            BigDecimal income = BigDecimal.ZERO;
            BigDecimal expense = BigDecimal.ZERO;

            if (result != null) {
                income = result.getTotalIncome();
                expense = result.getTotalExpense();
            }

            BigDecimal netCashFlow = income.subtract(expense);

            months.add(
                    new MonthlyAnalyticsResponse.MonthlyData(
                            month,
                            Month.of(month).name(),
                            income,
                            expense,
                            netCashFlow
                    )
            );
        }

        return new MonthlyAnalyticsResponse(year, months);
    }


    // 3. Category breakdown
    public CategoryAnalyticsResponse getCategoryBreakdown(
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        if (type == null) {
            throw new IllegalArgumentException(
                    "Transaction type is required");
        }

        User user = getAuthenticatedUser();

        List<CategoryAnalyticsProjection> results =
                transactionRepository.calculateCategoryBreakdown(
                        user.getId(),
                        type,
                        startDate,
                        endDate
                );

        BigDecimal totalAmount = results.stream()
                .map(CategoryAnalyticsProjection::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CategoryAnalyticsResponse.CategoryData> categories =
                results.stream()
                        .map(result -> {

                            BigDecimal percentage = BigDecimal.ZERO;

                            if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {

                                percentage = result.getTotalAmount()
                                        .multiply(BigDecimal.valueOf(100))
                                        .divide(
                                                totalAmount,
                                                2,
                                                RoundingMode.HALF_UP
                                        );
                            }

                            return new CategoryAnalyticsResponse.CategoryData(
                                    result.getCategory(),
                                    result.getTotalAmount(),
                                    result.getTransactionCount(),
                                    percentage
                            );
                        })
                        .toList();

        return new CategoryAnalyticsResponse(
                totalAmount,
                categories
        );
    }


    // Common date validation
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate != null
                && endDate != null
                && startDate.isAfter(endDate)) {

            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }
    }
}