package com.insightagent.security;

import java.util.UUID;

public record UserPrincipal(UUID id, String username, Role role) {
}

