package com.example.todolistapi.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.todolistapi.dto.LoginRequest;
import com.example.todolistapi.dto.RefreshTokenRequest;
import com.example.todolistapi.dto.RegisterRequest;
import com.example.todolistapi.dto.TokenResponse;
import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.exception.DuplicateResourceException;
import com.example.todolistapi.exception.InvalidCredentialsException;
import com.example.todolistapi.repository.UserRepository;
import com.example.todolistapi.security.JwtService;
import com.example.todolistapi.security.LoginRateLimiter;
import com.example.todolistapi.security.UserPrincipal;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        LoginRateLimiter loginRateLimiter
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        AppUser user = new AppUser();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        AppUser savedUser = userRepository.save(user);

        return issueTokens(savedUser);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        loginRateLimiter.checkLimit(request.getEmail().toLowerCase());
        AppUser user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        if (!jwtService.isRefreshToken(refreshToken)) {
            throw new InvalidCredentialsException("Invalid refresh token");
        }
        String email = jwtService.extractUsername(refreshToken);
        AppUser user = userRepository.findByEmail(email)
            .orElseThrow(() -> new InvalidCredentialsException("Invalid refresh token"));
        UserPrincipal principal = UserPrincipal.fromUser(user);
        if (!jwtService.isTokenValid(refreshToken, principal)) {
            throw new InvalidCredentialsException("Invalid refresh token");
        }
        return issueTokens(user);
    }

    private TokenResponse issueTokens(AppUser user) {
        UserPrincipal principal = UserPrincipal.fromUser(user);
        return new TokenResponse(
            jwtService.generateAccessToken(principal),
            jwtService.generateRefreshToken(principal)
        );
    }
}
