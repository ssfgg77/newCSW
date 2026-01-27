package com.example.schwab.oauth;

public class TokenRefreshException extends RuntimeException {

    private final boolean invalidGrant;

    public TokenRefreshException(String message, boolean invalidGrant, Throwable cause) {
        super(message, cause);
        this.invalidGrant = invalidGrant;
    }

    public boolean isInvalidGrant() {
        return invalidGrant;
    }
}
