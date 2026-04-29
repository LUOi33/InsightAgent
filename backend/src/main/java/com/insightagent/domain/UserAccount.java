package com.insightagent.domain;

import com.insightagent.security.Role;

import java.time.Instant;
import java.util.UUID;

public record UserAccount(
        UUID id,
        String username,
        String passwordHash,
        Role role,
        Instant createdAt
) {
}

