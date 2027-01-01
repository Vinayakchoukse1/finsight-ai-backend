package com.finsight.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateStatementUploadRequest(

        @NotNull
        @Positive
        Long accountId,

        @NotBlank
        @Size(max = 255)
        String originalFilename,

        @NotBlank
        @Size(max = 100)
        String contentType,

        @NotNull
        @Positive
        Long fileSizeBytes
) {
}