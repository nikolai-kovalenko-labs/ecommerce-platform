package com.ecommerce.user.service;

import com.ecommerce.common.security.JwtService;
import com.ecommerce.common.web.ApiException;
import com.ecommerce.common.web.PageResponse;
import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.repository.UserRepository;
import com.ecommerce.user.web.AuthResponse;
import com.ecommerce.user.web.LoginRequest;
import com.ecommerce.user.web.RegisterRequest;
import com.ecommerce.user.web.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("Email is already registered");
        }
        User user = User.register(email, passwordEncoder.encode(request.password()), request.fullName(),
                Set.of(Role.CUSTOMER));
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Same error for "unknown email" and "wrong password" to avoid user enumeration
        User user = users.findByEmail(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));
        String token = jwtService.generate(user.getId(), user.getEmail(),
                user.getRoles().stream().map(Enum::name).toList());
        return new AuthResponse(token, "Bearer", jwtService.ttlSeconds(), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return users.findById(id).map(UserResponse::from)
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("createdAt").descending());
        return PageResponse.of(users.findAll(pageable).map(UserResponse::from));
    }

    @Transactional
    public UserResponse updateRoles(UUID id, Set<Role> roles) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        user.replaceRoles(roles);
        return UserResponse.from(user);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
