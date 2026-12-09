package com.ecommerce.user.web;

import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;

import java.util.Set;
import java.util.UUID;

public record UserResponse(UUID id, String email, String fullName, Set<Role> roles) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), Set.copyOf(u.getRoles()));
    }
}
