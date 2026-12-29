package com.finsight.dto.response;

public record LoginResponse(
        String accessToken,
        String tokenType
) {
}