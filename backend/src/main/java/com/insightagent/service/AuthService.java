package com.insightagent.service;

import com.insightagent.common.AppException;
import com.insightagent.domain.UserAccount;
import com.insightagent.dto.AuthDtos;
import com.insightagent.repository.UserRepository;
import com.insightagent.security.JwtService;
import com.insightagent.security.Role;
import com.insightagent.security.UserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        userRepository.findByUsername(request.username()).ifPresent(user -> {
            throw AppException.badRequest("Username already exists");
        });
        Role role = userRepository.count() == 0 ? Role.ADMIN : Role.USER;
        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                request.username().trim(),
                passwordEncoder.encode(request.password()),
                role,
                Instant.now()
        );
        userRepository.save(user);
        return toAuthResponse(user);
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        UserAccount user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> AppException.unauthorized("Invalid username or password"));
        if (!passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw AppException.unauthorized("Invalid username or password");
        }
        return toAuthResponse(user);
    }

    private AuthDtos.AuthResponse toAuthResponse(UserAccount user) {
        UserPrincipal principal = new UserPrincipal(user.id(), user.username(), user.role());
        return new AuthDtos.AuthResponse(
                jwtService.createToken(principal),
                new AuthDtos.UserView(user.id(), user.username(), user.role())
        );
    }
}

