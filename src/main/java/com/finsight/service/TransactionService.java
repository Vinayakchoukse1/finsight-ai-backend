package com.finsight.service;

import com.finsight.dto.request.CreateTransactionRequest;
import com.finsight.dto.request.UpdateTransactionRequest;
import com.finsight.dto.response.TransactionResponse;

import com.finsight.entity.FinancialAccount;
import com.finsight.entity.FinancialTransaction;
import com.finsight.entity.User;

import com.finsight.enums.TransactionType;

import com.finsight.repository.FinancialAccountRepository;
import com.finsight.repository.FinancialTransactionRepository;
import com.finsight.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class TransactionService {

    private final FinancialTransactionRepository transactionRepository;
    private final FinancialAccountRepository accountRepository;
    private final UserRepository userRepository;

    public TransactionService(
            FinancialTransactionRepository transactionRepository,
            FinancialAccountRepository accountRepository,
            UserRepository userRepository) {

        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // 1. CREATE TRANSACTION
    // --------------------------------------------------

    @Transactional
    public TransactionResponse createTransaction(
            CreateTransactionRequest request) {

        User user = getAuthenticatedUser();

        // Lock the account before changing its balance.
        FinancialAccount account = accountRepository
                .findByIdForUpdate(request.accountId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Financial account not found"
                ));

        // Verify that the account belongs to this user.
        verifyAccountOwnership(account, user);

        // Apply income or expense to the account balance.
        updateBalance(
                account,
                request.transactionType(),
                request.amount()
        );

        // Create the transaction entity.
        FinancialTransaction transaction = new FinancialTransaction();

        transaction.setUser(user);
        transaction.setAccount(account);
        transaction.setTransactionType(request.transactionType());
        transaction.setCategory(request.category());
        transaction.setAmount(request.amount());
        transaction.setTransactionDate(request.transactionDate());
        transaction.setDescription(normalizeDescription(request.description()));

        FinancialTransaction savedTransaction =
                transactionRepository.save(transaction);

        return mapToResponse(savedTransaction);
    }

    // --------------------------------------------------
    // 2. GET ALL TRANSACTIONS WITH OPTIONAL FILTERS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(
            TransactionType type,
            com.finsight.enums.TransactionCategory category,
            Long accountId,
            LocalDate startDate,
            LocalDate endDate) {

        User user = getAuthenticatedUser();

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date"
            );
        }

        // If accountId is supplied, verify its ownership.
        if (accountId != null) {
            FinancialAccount account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Financial account not found"
                    ));

            verifyAccountOwnership(account, user);
        }

        List<FinancialTransaction> transactions =
                transactionRepository.findTransactions(
                        user.getId(),
                        type,
                        category,
                        accountId,
                        startDate,
                        endDate
                );

        return transactions.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // --------------------------------------------------
    // 3. GET TRANSACTION BY ID
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long transactionId) {

        User user = getAuthenticatedUser();

        FinancialTransaction transaction =
                transactionRepository.findByIdAndUserId(
                        transactionId,
                        user.getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        return mapToResponse(transaction);
    }

    // --------------------------------------------------
    // 4. UPDATE TRANSACTION
    // --------------------------------------------------

    @Transactional
    public TransactionResponse updateTransaction(
            Long transactionId,
            UpdateTransactionRequest request) {

        User user = getAuthenticatedUser();

        FinancialTransaction transaction =
                transactionRepository.findByIdAndUserId(
                        transactionId,
                        user.getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        // Lock the linked account before changing its balance.
        FinancialAccount account = accountRepository
                .findByIdForUpdate(transaction.getAccount().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Financial account not found"
                ));

        verifyAccountOwnership(account, user);

        // Reverse the original transaction's balance impact.
        reverseBalance(
                account,
                transaction.getTransactionType(),
                transaction.getAmount()
        );

        // Apply the new transaction's balance impact.
        updateBalance(
                account,
                request.transactionType(),
                request.amount()
        );

        // Update transaction details.
        transaction.setTransactionType(request.transactionType());
        transaction.setCategory(request.category());
        transaction.setAmount(request.amount());
        transaction.setTransactionDate(request.transactionDate());
        transaction.setDescription(normalizeDescription(request.description()));

        FinancialTransaction updatedTransaction =
                transactionRepository.save(transaction);

        return mapToResponse(updatedTransaction);
    }

    // --------------------------------------------------
    // 5. DELETE TRANSACTION
    // --------------------------------------------------

    @Transactional
    public void deleteTransaction(Long transactionId) {

        User user = getAuthenticatedUser();

        FinancialTransaction transaction =
                transactionRepository.findByIdAndUserId(
                        transactionId,
                        user.getId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        FinancialAccount account = accountRepository
                .findByIdForUpdate(transaction.getAccount().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Financial account not found"
                ));

        verifyAccountOwnership(account, user);

        // Reverse the original transaction's effect.
        reverseBalance(
                account,
                transaction.getTransactionType(),
                transaction.getAmount()
        );

        transactionRepository.delete(transaction);
    }

    // --------------------------------------------------
    // HELPER METHODS
    // --------------------------------------------------

    private User getAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User is not authenticated"
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));
    }

    private void verifyAccountOwnership(
            FinancialAccount account,
            User user) {

        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Financial account not found"
            );
        }
    }

    private void updateBalance(
            FinancialAccount account,
            TransactionType type,
            BigDecimal amount) {

        if (type == TransactionType.INCOME) {

            account.setCurrentBalance(
                    account.getCurrentBalance().add(amount)
            );

        } else if (type == TransactionType.EXPENSE) {

            if (account.getCurrentBalance().compareTo(amount) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient account balance"
                );
            }

            account.setCurrentBalance(
                    account.getCurrentBalance().subtract(amount)
            );
        }
    }

    private void reverseBalance(
            FinancialAccount account,
            TransactionType type,
            BigDecimal amount) {

        if (type == TransactionType.INCOME) {

            if (account.getCurrentBalance().compareTo(amount) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot reverse this income because the current balance is insufficient"
                );
            }

            account.setCurrentBalance(
                    account.getCurrentBalance().subtract(amount)
            );

        } else if (type == TransactionType.EXPENSE) {

            account.setCurrentBalance(
                    account.getCurrentBalance().add(amount)
            );
        }
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private TransactionResponse mapToResponse(
            FinancialTransaction transaction) {

        return new TransactionResponse(
                transaction.getId(),
                transaction.getAccount().getId(),
                transaction.getAccount().getAccountName(),
                transaction.getTransactionType(),
                transaction.getCategory(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }
}
