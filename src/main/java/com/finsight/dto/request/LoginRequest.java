package com.finsight.dto.request;

public record LoginRequest(
        String email,
        String password
) {
}