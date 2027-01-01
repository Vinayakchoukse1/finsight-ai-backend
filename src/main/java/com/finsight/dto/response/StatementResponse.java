package com.finsight.dto.response;

import com.finsight.enums.StatementStatus;

import java.time.LocalDateTime;

public record StatementResponse(
        Long id,
        Long accountId,
        String originalFilename,
        String contentType,
        Long fileSizeBytes,
        StatementStatus status,
        LocalDateTime createdAt,
        LocalDateTime uploadedAt,
        LocalDateTime processedAt,
        String failureReason
) {}