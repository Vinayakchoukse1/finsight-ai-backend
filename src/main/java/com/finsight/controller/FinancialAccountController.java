
package com.finsight.controller;

import com.finsight.dto.request.CreateAccountRequest;
import com.finsight.dto.request.UpdateAccountRequest;
import com.finsight.dto.response.FinancialAccountResponse;
import com.finsight.service.FinancialAccountService;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class FinancialAccountController {

    private final FinancialAccountService financialAccountService;

    public FinancialAccountController(
            FinancialAccountService financialAccountService) {

        this.financialAccountService = financialAccountService;
    }

    @PostMapping
    public ResponseEntity<FinancialAccountResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        FinancialAccountResponse response =
                financialAccountService.createAccount(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    @GetMapping
    public ResponseEntity<List<FinancialAccountResponse>> getAllAccounts() {

        List<FinancialAccountResponse> accounts =
                financialAccountService.getAllAccounts();

        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<FinancialAccountResponse> getAccountById(
            @PathVariable Long accountId) {

        FinancialAccountResponse response =
                financialAccountService.getAccountById(accountId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{accountId}")
    public ResponseEntity<FinancialAccountResponse> updateAccount(
            @PathVariable Long accountId,
            @Valid @RequestBody UpdateAccountRequest request) {

        FinancialAccountResponse response =
                financialAccountService.updateAccount(accountId, request);

        return ResponseEntity.ok(response);
    }
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> deleteAccount(
            @PathVariable Long accountId) {

        financialAccountService.deleteAccount(accountId);

        return ResponseEntity.noContent().build();
    }
}
