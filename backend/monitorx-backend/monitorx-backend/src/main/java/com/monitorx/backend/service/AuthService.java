package com.monitorx.backend.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.dto.AuthResponse;
import com.monitorx.backend.dto.LoginRequest;
import com.monitorx.backend.dto.RegisterRequest;
import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.exception.DuplicateEmailException;
import com.monitorx.backend.exception.InvalidCredentialsException;
import com.monitorx.backend.repository.AppUserRepository;

@Service
public class AuthService {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        validatePasswordLength(request.getPassword());

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(
                    "An account with this email already exists.");
        }

        AppUser user = new AppUser();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));

        user.setRole("USER");
        user.setEnabled(true);

        try {

            AppUser savedUser = userRepository.saveAndFlush(user);

            String token = jwtService.generateToken(savedUser);

            return new AuthResponse(
                    savedUser.getId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getRole(),
                    "Registration successful!",
                    token
            );

        } catch (DataIntegrityViolationException exception) {

            throw new DuplicateEmailException(
                    "An account with this email already exists.");
        }
    }

    public AuthResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length
                > MAX_PASSWORD_BYTES) {

            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Invalid email or password."));

        if (!user.isEnabled()
                || !passwordEncoder.matches(
                        request.getPassword(),
                        user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password.");
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "Login successful!",
                token
        );
    }

    private void validatePasswordLength(String password) {

        if (password == null
                || password.getBytes(StandardCharsets.UTF_8).length
                > MAX_PASSWORD_BYTES) {

            throw new IllegalArgumentException(
                    "Password cannot exceed 72 bytes.");
        }
    }
}