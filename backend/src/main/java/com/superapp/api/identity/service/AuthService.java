package com.superapp.api.identity.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.domain.User;
import com.superapp.api.identity.dto.RegisterRequest;
import com.superapp.api.identity.dto.UserResponse;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.shared.exception.DuplicateResourceException;

import lombok.RequiredArgsConstructor;

/** Registro e inicio de sesión (FR-01, FR-02). */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request.roles().contains(Role.ADMIN)) {
            throw new IllegalArgumentException("El rol ADMIN no se puede elegir al registrarse");
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Ya existe una cuenta con ese correo");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.getRoles().addAll(request.roles());
        return UserResponse.from(userRepository.save(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
