package com.finsight.dto.response;

import com.finsight.enums.StatementStatus;

import java.time.LocalDateTime;

public record StatementImportResponse(
        Long statementId,
        StatementStatus status,
        int importedTransactionCount,
        LocalDateTime processedAt
) {
}