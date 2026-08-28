package com.simats.scvbt.network;

import com.simats.scvbt.models.UserRole;

public final class AuthSession {
    public final String accessToken;
    public final String refreshToken;
    public final long expiresAtEpochSeconds;
    public final String userId;
    public final String fullName;
    public final String email;
    public final UserRole role;

    public AuthSession(String accessToken, String refreshToken, long expiresAtEpochSeconds,
                       String userId, String fullName, String email, UserRole role) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAtEpochSeconds = expiresAtEpochSeconds;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }
}
