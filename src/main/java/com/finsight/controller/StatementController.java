package com.finsight.controller;

import com.finsight.dto.response.StatementResponse;
import com.finsight.service.StatementImportService;
import com.finsight.service.StatementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import com.finsight.dto.request.CreateStatementUploadRequest;
import com.finsight.dto.response.StatementUploadResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.finsight.dto.response.StatementImportResponse;



@RestController
@RequestMapping("/api/statements")
public class StatementController {

    private final StatementService statementService;

    private final StatementImportService statementImportService;

    public StatementController(
            StatementService statementService,
            StatementImportService statementImportService
    ) {
        this.statementService = statementService;
        this.statementImportService = statementImportService;
    }

    @GetMapping
    public Page<StatementResponse> getMyStatements(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {
        return statementService.getMyStatements(pageable);
    }

    @GetMapping("/{statementId}")
    public StatementResponse getMyStatement(
            @PathVariable Long statementId
    ) {
        return statementService.getMyStatement(statementId);
    }

    @PostMapping("/upload-intents")
    public ResponseEntity<StatementUploadResponse> createUploadIntent(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateStatementUploadRequest request
    ) {
        StatementUploadResponse response =
                statementService.createUploadIntent(request, idempotencyKey);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{statementId}/complete-upload")
    public StatementResponse completeUpload(
            @PathVariable Long statementId
    ) {
        return statementService.completeUpload(statementId);
    }

    @PostMapping("/{statementId}/process")
    public StatementImportResponse processStatement(
            @PathVariable Long statementId
    ) {
        return statementImportService.processStatement(statementId);
    }
}