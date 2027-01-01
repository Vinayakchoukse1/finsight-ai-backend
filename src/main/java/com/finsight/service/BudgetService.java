package com.finsight.service;

import com.finsight.dto.request.CreateBudgetRequest;
import com.finsight.dto.response.BudgetResponse;
import com.finsight.entity.Budget;
import com.finsight.entity.User;
import com.finsight.repository.BudgetRepository;
import com.finsight.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.finsight.dto.request.UpdateBudgetRequest;

import java.util.List;
import java.util.Locale;

import com.finsight.dto.response.BudgetProgressResponse;
import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;
import com.finsight.repository.BudgetSpendingProjection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final UserRepository userRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            UserRepository userRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BudgetResponse createBudget(CreateBudgetRequest request) {
        User user = getAuthenticatedUser();
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);

        boolean alreadyExists =
                budgetRepository.existsByUserIdAndCategoryAndYearAndMonthAndCurrencyIgnoreCase(
                        user.getId(),
                        request.category(),
                        request.year(),
                        request.month(),
                        currency
                );

        if (alreadyExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A budget already exists for this category and month"
            );
        }

        Budget budget = new Budget();
        budget.setUser(user);
        budget.setCategory(request.category());
        budget.setAmountLimit(request.amountLimit());
        budget.setYear(request.year());
        budget.setMonth(request.month());
        budget.setCurrency(currency);

        return toResponse(budgetRepository.save(budget));
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(int year, int month) {
        User user = getAuthenticatedUser();

        return budgetRepository
                .findAllByUserIdAndYearAndMonthOrderByCategoryAsc(
                        user.getId(),
                        year,
                        month
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BudgetProgressResponse> getBudgetProgress(int year, int month) {
        User user = getAuthenticatedUser();

        List<Budget> budgets =
                budgetRepository.findAllByUserIdAndYearAndMonthOrderByCategoryAsc(
                        user.getId(),
                        year,
                        month
                );

        LocalDate startDate = YearMonth.of(year, month).atDay(1);
        LocalDate endDateExclusive = startDate.plusMonths(1);

        Map<BudgetKey, BigDecimal> spentByCategoryAndCurrency =
                budgetRepository.calculateSpendingByCategoryAndCurrency(
                                user.getId(),
                                TransactionType.EXPENSE,
                                startDate,
                                endDateExclusive
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                projection -> new BudgetKey(
                                        projection.getCategory(),
                                        projection.getCurrency()
                                ),
                                BudgetSpendingProjection::getSpentAmount,
                                BigDecimal::add
                        ));

        return budgets.stream()
                .map(budget -> {
                    BigDecimal spentAmount = spentByCategoryAndCurrency.getOrDefault(
                            new BudgetKey(budget.getCategory(), budget.getCurrency()),
                            BigDecimal.ZERO
                    );

                    BigDecimal remainingAmount =
                            budget.getAmountLimit().subtract(spentAmount);

                    BigDecimal percentUsed = spentAmount
                            .multiply(BigDecimal.valueOf(100))
                            .divide(budget.getAmountLimit(), 2, RoundingMode.HALF_UP);

                    return new BudgetProgressResponse(
                            budget.getId(),
                            budget.getCategory(),
                            budget.getYear(),
                            budget.getMonth(),
                            budget.getCurrency(),
                            budget.getAmountLimit(),
                            spentAmount,
                            remainingAmount,
                            percentUsed,
                            spentAmount.compareTo(budget.getAmountLimit()) > 0
                    );
                })
                .toList();
    }

    @Transactional
    public BudgetResponse updateBudget(
            Long budgetId,
            UpdateBudgetRequest request
    ) {
        User user = getAuthenticatedUser();
        Budget budget = findOwnedBudget(budgetId, user.getId());
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);

        boolean duplicateExists =
                budgetRepository
                        .existsByUserIdAndCategoryAndYearAndMonthAndCurrencyIgnoreCaseAndIdNot(
                                user.getId(),
                                request.category(),
                                request.year(),
                                request.month(),
                                currency,
                                budgetId
                        );

        if (duplicateExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A budget already exists for this category and month"
            );
        }

        budget.setCategory(request.category());
        budget.setAmountLimit(request.amountLimit());
        budget.setYear(request.year());
        budget.setMonth(request.month());
        budget.setCurrency(currency);

        return toResponse(budgetRepository.save(budget));
    }

    @Transactional
    public void deleteBudget(Long budgetId) {
        User user = getAuthenticatedUser();
        Budget budget = findOwnedBudget(budgetId, user.getId());

        budgetRepository.delete(budget);
    }

    private Budget findOwnedBudget(Long budgetId, Long userId) {
        return budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Budget not found"
                ));
    }

    private User getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User is not authenticated"
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));
    }

    private BudgetResponse toResponse(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategory(),
                budget.getAmountLimit(),
                budget.getYear(),
                budget.getMonth(),
                budget.getCurrency(),
                budget.getCreatedAt(),
                budget.getUpdatedAt()
        );
    }

    private record BudgetKey(
            TransactionCategory category,
            String currency
    ) {}
}