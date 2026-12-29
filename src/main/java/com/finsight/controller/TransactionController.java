package com.finsight.controller;

import com.finsight.dto.request.CreateTransactionRequest;
import com.finsight.dto.request.UpdateTransactionRequest;
import com.finsight.dto.response.TransactionResponse;

import com.finsight.enums.TransactionCategory;
import com.finsight.enums.TransactionType;

import com.finsight.service.TransactionService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            @Valid @RequestBody CreateTransactionRequest request) {

        TransactionResponse response =
                transactionService.createTransaction(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ALL WITH FILTERS
    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getTransactions(

            @RequestParam(required = false)
            TransactionType type,

            @RequestParam(required = false)
            TransactionCategory category,

            @RequestParam(required = false)
            Long accountId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        List<TransactionResponse> transactions =
                transactionService.getTransactions(
                        type,
                        category,
                        accountId,
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(transactions);
    }

    // GET BY ID
    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransactionById(
            @PathVariable Long transactionId) {

        TransactionResponse response =
                transactionService.getTransactionById(transactionId);

        return ResponseEntity.ok(response);
    }

    // UPDATE
    @PutMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> updateTransaction(
            @PathVariable Long transactionId,
            @Valid @RequestBody UpdateTransactionRequest request) {

        TransactionResponse response =
                transactionService.updateTransaction(
                        transactionId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // DELETE
    @DeleteMapping("/{transactionId}")
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable Long transactionId) {

        transactionService.deleteTransaction(transactionId);

        return ResponseEntity.noContent().build();
    }
}