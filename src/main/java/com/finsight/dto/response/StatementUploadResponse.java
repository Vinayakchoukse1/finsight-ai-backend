package com.finsight.dto.response;

import com.finsight.enums.StatementStatus;

import java.time.Instant;

public record StatementUploadResponse(
        Long statementId,
        String uploadUrl,
        Instant uploadUrlExpiresAt,
        StatementStatus status
) {
}