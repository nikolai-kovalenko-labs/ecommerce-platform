package com.ecommerce.common.security;

import java.util.Set;
import java.util.UUID;

/** The authenticated principal, rebuilt from JWT claims on every request (stateless). */
public record AuthenticatedUser(UUID id, String email, Set<String> roles) {
    public boolean isAdmin() {
        return roles.contains("ADMIN");
    }
}
