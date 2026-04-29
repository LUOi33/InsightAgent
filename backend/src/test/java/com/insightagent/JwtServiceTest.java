package com.insightagent;

import com.insightagent.config.InsightProperties;
import com.insightagent.security.JwtService;
import com.insightagent.security.Role;
import com.insightagent.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    @Test
    void roundTripsPrincipalClaims() {
        JwtService service = jwtService();
        UserPrincipal principal = new UserPrincipal(UUID.randomUUID(), "alice", Role.ADMIN);
        assertThat(service.parse(service.createToken(principal))).isEqualTo(principal);
    }

    @Test
    void tokenContainsUserRole() {
        JwtService service = jwtService();
        UserPrincipal parsed = service.parse(service.createToken(new UserPrincipal(UUID.randomUUID(), "bob", Role.USER)));
        assertThat(parsed.role()).isEqualTo(Role.USER);
    }

    private JwtService jwtService() {
        return new JwtService(new InsightProperties(
                new InsightProperties.Security("test-secret-that-is-long-enough-for-hmac-signing-123456", 60),
                new InsightProperties.Rag(5, 8, 384),
                new InsightProperties.Ai(false)
        ));
    }
}

