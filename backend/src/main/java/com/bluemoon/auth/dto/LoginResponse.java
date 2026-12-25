package com.bluemoon.auth.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        CurrentUserResponse user
) {
}
