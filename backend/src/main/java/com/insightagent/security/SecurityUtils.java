package com.insightagent.security;

import com.insightagent.common.AppException;
import org.springframework.security.core.Authentication;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static UserPrincipal principal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw AppException.unauthorized("Authentication required");
        }
        return principal;
    }
}

