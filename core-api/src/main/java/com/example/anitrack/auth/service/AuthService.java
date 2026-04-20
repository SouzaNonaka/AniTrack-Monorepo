package com.example.anitrack.auth.service;

import com.example.anitrack.auth.dto.AuthResponse;
import com.example.anitrack.auth.dto.LoginRequest;
import com.example.anitrack.auth.dto.RegisterRequest;
import com.example.anitrack.common.error.BusinessException;
import com.example.anitrack.common.model.ErrorCode;
import com.example.anitrack.infrastructure.security.JwtTokenProvider;
import com.example.anitrack.user.entity.User;
import com.example.anitrack.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Email já cadastrado");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Username já cadastrado");
        }

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(request.email().trim().toLowerCase());
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles("ROLE_USER");

        userRepository.save(user);

        String token = tokenProvider.generateToken(user.getId(), user.getEmail(), user.getRoles());
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getUsername());
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Credenciais inválidas"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Credenciais inválidas");
        }

        String token = tokenProvider.generateToken(user.getId(), user.getEmail(), user.getRoles());
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getUsername());
    }
}
