package com.finsight.controller;

import com.finsight.dto.request.CreateBudgetRequest;
import com.finsight.dto.request.UpdateBudgetRequest;
import com.finsight.dto.response.BudgetResponse;
import com.finsight.service.BudgetService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import com.finsight.dto.response.BudgetProgressResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
@Validated
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> createBudget(
            @Valid @RequestBody CreateBudgetRequest request
    ) {
        BudgetResponse response = budgetService.createBudget(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getBudgets(
            @RequestParam
            @Min(value = 1900, message = "Year must be 1900 or later")
            @Max(value = 9999, message = "Year must be 9999 or earlier")
            int year,

            @RequestParam
            @Min(value = 1, message = "Month must be between 1 and 12")
            @Max(value = 12, message = "Month must be between 1 and 12")
            int month
    ) {
        return ResponseEntity.ok(budgetService.getBudgets(year, month));
    }

    @GetMapping("/progress")
    public ResponseEntity<List<BudgetProgressResponse>> getBudgetProgress(
            @RequestParam
            @Min(value = 1900, message = "Year must be 1900 or later")
            @Max(value = 9999, message = "Year must be 9999 or earlier")
            int year,

            @RequestParam
            @Min(value = 1, message = "Month must be between 1 and 12")
            @Max(value = 12, message = "Month must be between 1 and 12")
            int month
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetProgress(year, month)
        );
    }

    @PutMapping("/{budgetId}")
    public ResponseEntity<BudgetResponse> updateBudget(
            @PathVariable @Positive Long budgetId,
            @Valid @RequestBody UpdateBudgetRequest request
    ) {
        return ResponseEntity.ok(
                budgetService.updateBudget(budgetId, request)
        );
    }

    @DeleteMapping("/{budgetId}")
    public ResponseEntity<Void> deleteBudget(
            @PathVariable @Positive Long budgetId
    ) {
        budgetService.deleteBudget(budgetId);
        return ResponseEntity.noContent().build();
    }
}