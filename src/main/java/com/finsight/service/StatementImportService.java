package com.finsight.service;

import com.finsight.dto.response.StatementImportResponse;
import com.finsight.entity.FinancialAccount;
import com.finsight.entity.FinancialTransaction;
import com.finsight.entity.Statement;
import com.finsight.entity.User;
import com.finsight.enums.StatementStatus;
import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;
import com.finsight.repository.FinancialTransactionRepository;
import com.finsight.repository.StatementRepository;
import com.finsight.repository.UserRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class StatementImportService {

    private static final Set<String> REQUIRED_HEADERS = Set.of(
            "transaction_date",
            "transaction_type",
            "category",
            "amount",
            "description"
    );

    private final StatementRepository statementRepository;
    private final FinancialTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final S3StorageService s3StorageService;

    public StatementImportService(
            StatementRepository statementRepository,
            FinancialTransactionRepository transactionRepository,
            UserRepository userRepository,
            S3StorageService s3StorageService
    ) {
        this.statementRepository = statementRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.s3StorageService = s3StorageService;
    }

    @Transactional
    public StatementImportResponse processStatement(Long statementId) {
        User user = getAuthenticatedUser();

        Statement statement = statementRepository
                .findByIdAndUserIdForUpdate(statementId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Statement not found"
                ));

        if (statement.getStatus() != StatementStatus.UPLOADED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only uploaded statements can be processed"
            );
        }

        if (!"text/csv".equalsIgnoreCase(statement.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only CSV statements can currently be processed"
            );
        }

        if (statement.getAccount() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Statement is not linked to a financial account"
            );
        }

        byte[] csvBytes = s3StorageService.downloadObject(
                statement.getObjectKey()
        );

        List<FinancialTransaction> transactions = parseCsv(
                csvBytes,
                user,
                statement.getAccount()
        );

        transactionRepository.saveAll(transactions);

        LocalDateTime processedAt = LocalDateTime.now();
        statement.setStatus(StatementStatus.PROCESSED);
        statement.setProcessedAt(processedAt);
        statement.setFailureReason(null);

        statementRepository.save(statement);

        return new StatementImportResponse(
                statement.getId(),
                statement.getStatus(),
                transactions.size(),
                processedAt
        );
    }

    private List<FinancialTransaction> parseCsv(
            byte[] csvBytes,
            User user,
            FinancialAccount account
    ) {
        List<FinancialTransaction> transactions = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .get();

        try (
                Reader reader = new InputStreamReader(
                        new ByteArrayInputStream(csvBytes),
                        StandardCharsets.UTF_8
                );
                CSVParser parser = format.parse(reader)
        ) {
            Map<String, Integer> headers = parser.getHeaderMap();

            if (headers == null || !headers.keySet().containsAll(REQUIRED_HEADERS)) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "CSV must contain headers: transaction_date, transaction_type, category, amount, description"
                );
            }

            for (CSVRecord row : parser) {
                transactions.add(parseRow(row, user, account));
            }

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Could not read the CSV file"
            );
        }

        if (transactions.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "CSV does not contain any transaction rows"
            );
        }

        return transactions;
    }

    private FinancialTransaction parseRow(
            CSVRecord row,
            User user,
            FinancialAccount account
    ) {
        long rowNumber = row.getRecordNumber();

        LocalDate transactionDate;
        try {
            transactionDate = LocalDate.parse(
                    row.get("transaction_date").trim()
            );
        } catch (DateTimeParseException exception) {
            throw invalidRow(rowNumber, "transaction_date must use YYYY-MM-DD");
        }

        TransactionType transactionType;
        try {
            transactionType = TransactionType.valueOf(
                    row.get("transaction_type")
                            .trim()
                            .toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw invalidRow(rowNumber, "transaction_type must be INCOME or EXPENSE");
        }

        TransactionCategory category;
        try {
            category = TransactionCategory.valueOf(
                    row.get("category")
                            .trim()
                            .toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw invalidRow(rowNumber, "category is not supported by FinSight");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(row.get("amount").trim());
        } catch (NumberFormatException exception) {
            throw invalidRow(rowNumber, "amount must be a valid number");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw invalidRow(rowNumber, "amount must be greater than zero");
        }

        if (amount.scale() > 2 || amount.precision() > 19) {
            throw invalidRow(
                    rowNumber,
                    "amount can have at most 2 decimal places and 17 integer digits"
            );
        }

        String description = row.get("description").trim();

        if (description.length() > 500) {
            throw invalidRow(rowNumber, "description cannot exceed 500 characters");
        }

        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setUser(user);
        transaction.setAccount(account);
        transaction.setTransactionDate(transactionDate);
        transaction.setTransactionType(transactionType);
        transaction.setCategory(category);
        transaction.setAmount(amount);
        transaction.setDescription(
                description.isBlank() ? null : description
        );

        return transaction;
    }

    private ResponseStatusException invalidRow(
            long rowNumber,
            String reason
    ) {
        return new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Invalid CSV row " + rowNumber + ": " + reason
        );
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
}