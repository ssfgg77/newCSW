package com.example.schwab.oauth;

public record TokenResponse(
        String access_token,
        String refresh_token,
        Integer expires_in,
        String token_type,
        String scope) {}
