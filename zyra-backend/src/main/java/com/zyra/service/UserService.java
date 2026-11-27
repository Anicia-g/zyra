package com.zyra.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.LoginRequest;
import com.zyra.dto.LoginResponse;
import com.zyra.dto.RegisterRequest;
import com.zyra.dto.UserSearchResponse;
import com.zyra.entity.User;
import com.zyra.exception.ConflictException;
import com.zyra.exception.UnauthorizedException;
import com.zyra.repository.UserRepository;
import com.zyra.security.JwtService;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // =========================
    // REGISTER USER
    // =========================
    @Transactional
    public User registerUser(RegisterRequest request) {

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        String displayName = request.getDisplayName().trim();

        // Check duplicate username
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already exists");
        }

        // Check duplicate email
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }

        // Create user
        User user = User.builder()
                .username(username)
                .email(email)
                .displayName(displayName)
                .passwordHash(
                        passwordEncoder.encode(request.getPassword())
                )
                .build();

        return userRepository.save(user);
    }

    // =========================
    // LOGIN USER
    // =========================
    public LoginResponse loginUser(LoginRequest request) {

        String username = request.getUsername().trim();

        User user = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid username or password"
                        ));

        // Verify password
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {

            throw new UnauthorizedException(
                    "Invalid username or password"
            );
        }

        // Generate JWT
        String token =
                jwtService.generateToken(user.getUsername());

        return new LoginResponse(
                "Login successful",
                user.getUsername(),
                token
        );
    }

    // =========================
    // SEARCH USERS
    // =========================
    public List<UserSearchResponse> searchUsers(String username) {

        if (username == null || username.trim().isEmpty()) {
            return List.of();
        }

        return userRepository
                .findByUsernameContainingIgnoreCase(username.trim())
                .stream()
                .map(user -> UserSearchResponse.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .displayName(user.getDisplayName())
                        .profilePictureUrl(
                                user.getProfilePictureUrl()
                        )
                        .build())
                .toList();
    }
}